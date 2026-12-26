package com.balgram.pure.network;

import android.os.SystemClock;

import com.balgram.pure.config.BalgramConfig;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

/**
 * Local SOCKS5-to-WebSocket proxy engine for balGram Pure.
 * Routing convention & framing ported from regram-ref / Flowseal/tg-ws-proxy.
 * Uses strict platform TLS trust/hostname verification (never NoVerify/fronting).
 */
public final class TgWsProxyEngine {
    public enum State {
        STOPPED,
        STARTING,
        RUNNING,
        ERROR
    }

    public static final class Snapshot {
        public final State state;
        public final String boundIp;
        public final int boundPort;
        public final int activeSessions;
        public final int poolIdle;
        public final int poolPending;
        public final String lastError;
        public final long lastLatencyMs;
        public final String lastConnectedHost;
        public final long lastSuccessAtMs;
        public final int failedAttempts;

        Snapshot(State state, String boundIp, int boundPort, int activeSessions,
                 int poolIdle, int poolPending, String lastError,
                 long lastLatencyMs, String lastConnectedHost, long lastSuccessAtMs,
                 int failedAttempts) {
            this.state = state;
            this.boundIp = boundIp;
            this.boundPort = boundPort;
            this.activeSessions = activeSessions;
            this.poolIdle = poolIdle;
            this.poolPending = poolPending;
            this.lastError = lastError;
            this.lastLatencyMs = lastLatencyMs;
            this.lastConnectedHost = lastConnectedHost;
            this.lastSuccessAtMs = lastSuccessAtMs;
            this.failedAttempts = failedAttempts;
        }
    }

    private static final String TAG = "ProxyEngine";
    private static final int MAX_SESSIONS = 64;
    private static final long MAX_QUEUE = 16L * 1024 * 1024;
    private static final long COOLDOWN_RATE_LIMIT_MS = 60_000L;
    private static final long COOLDOWN_ERROR_MS = 30_000L;
    private static final long COOLDOWN_TIMEOUT_MS = 20_000L;
    private static final long HANDSHAKE_AWAIT_MS = 7_000L;

    private static final Object lifecycleLock = new Object();
    private static final Object poolTimerLock = new Object();

    private static final Semaphore slots = new Semaphore(MAX_SESSIONS);
    private static final Set<Session> sessions = ConcurrentHashMap.newKeySet();
    private static final Set<WsChannel> channels = ConcurrentHashMap.newKeySet();
    private static final ConcurrentHashMap<String, Long> cooldowns = new ConcurrentHashMap<>();

    private static final ThreadPoolExecutor warmWorkers = new ThreadPoolExecutor(
            2, 2, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(16),
            r -> {
                Thread t = new Thread(r, "balgram-ws-warmup");
                t.setDaemon(true);
                return t;
            });

    static {
        warmWorkers.allowCoreThreadTimeOut(true);
    }

    private static final WebSocketWarmPool<RouteKey, WsChannel> warmPool = new WebSocketWarmPool<>(
            16, warmWorkers, SystemClock::elapsedRealtime);

    private static final ScheduledExecutorService poolTimer = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "balgram-ws-pool");
        t.setDaemon(true);
        return t;
    });

    private static ScheduledFuture<?> poolTick;

    private static final ExecutorService ioExecutor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "balgram-ws-io");
        t.setDaemon(true);
        return t;
    });

    private static final class ClientHolder {
        static final OkHttpClient INSTANCE = new OkHttpClient.Builder()
                .proxy(Proxy.NO_PROXY)
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .pingInterval(25, TimeUnit.SECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(true)
                .build();
    }

    private static volatile State state = State.STOPPED;
    private static volatile String boundIp = "";
    private static volatile int boundPort = 0;
    private static volatile String lastError = "";
    private static volatile long lastLatencyMs = -1L;
    private static volatile String lastConnectedHost = "";
    private static volatile long lastSuccessAtMs = 0L;
    private static final java.util.concurrent.atomic.AtomicInteger failedAttempts =
            new java.util.concurrent.atomic.AtomicInteger(0);
    private static volatile ServerSocket serverSocket;
    private static volatile Thread acceptThread;

    private TgWsProxyEngine() {
    }

    public static Snapshot getSnapshot() {
        return new Snapshot(
                state,
                boundIp,
                boundPort,
                sessions.size(),
                warmPool.idleCount(),
                warmPool.pendingCount(),
                lastError,
                lastLatencyMs,
                lastConnectedHost,
                lastSuccessAtMs,
                failedAttempts.get()
        );
    }

    public static boolean isRunning() {
        ServerSocket ss = serverSocket;
        return state == State.RUNNING && ss != null && !ss.isClosed();
    }

    public static int getBoundPort() {
        return isRunning() ? boundPort : 0;
    }

    public static String getBoundIp() {
        return isRunning() ? boundIp : "";
    }

    public static boolean start(String ip, int port) {
        synchronized (lifecycleLock) {
            if (isRunning() && boundIp.equals(ip) && (boundPort == port || port == 0)) {
                return true;
            }
            stopLocked();
            state = State.STARTING;
            lastError = "";
            failedAttempts.set(0);
            try {
                InetAddress bindAddr;
                try {
                    bindAddr = (ip != null && !ip.trim().isEmpty())
                            ? InetAddress.getByName(ip.trim())
                            : InetAddress.getLoopbackAddress();
                } catch (Exception e) {
                    bindAddr = InetAddress.getLoopbackAddress();
                }
                ServerSocket ss = new ServerSocket();
                // Must be set BEFORE bind() so rapid restarts reuse TIME_WAIT ports cleanly.
                ss.setReuseAddress(true);
                boolean fellBackToEphemeral = false;
                try {
                    ss.bind(new InetSocketAddress(bindAddr, port), MAX_SESSIONS);
                } catch (java.net.BindException bindEx) {
                    if (port == 0) throw bindEx;
                    TgWsProxyLogger.w(TAG, "Port " + port + " busy, retrying ephemeral port");
                    try {
                        ss.close();
                    } catch (IOException ignored) {
                    }
                    ss = new ServerSocket();
                    ss.setReuseAddress(true);
                    ss.bind(new InetSocketAddress(bindAddr, 0), MAX_SESSIONS);
                    fellBackToEphemeral = true;
                }
                serverSocket = ss;
                boundIp = bindAddr.getHostAddress() != null ? bindAddr.getHostAddress() : "127.0.0.1";
                boundPort = ss.getLocalPort();
                if (fellBackToEphemeral) {
                    lastError = com.balgram.pure.i18n.BalgramLocale.tr(
                            "Порт " + port + " занят, используется " + boundPort,
                            "Port " + port + " is busy, using " + boundPort
                    );
                }
                state = State.RUNNING;
                ServerSocket finalSs = ss;
                Thread t = new Thread(() -> acceptLoop(finalSs), "balgram-ws-accept");
                t.setDaemon(true);
                acceptThread = t;
                t.start();
                TgWsProxyLogger.i(TAG, "Started SOCKS5/WS listener on " + boundIp + ":" + boundPort);
                return true;
            } catch (Exception e) {
                state = State.ERROR;
                lastError = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                boundIp = "";
                boundPort = 0;
                TgWsProxyLogger.e(TAG, "Failed to start listener on " + ip + ":" + port, e);
                return false;
            }
        }
    }

    public static void onNetworkChanged() {
        stopPool();
        cooldowns.clear();
        try {
            ClientHolder.INSTANCE.connectionPool().evictAll();
        } catch (Throwable ignored) {
        }
        TgWsProxyLogger.i(TAG, "Cleared WS warm pool, cooldowns, and HTTP pool after network switch");
    }

    public static void stop() {
        synchronized (lifecycleLock) {
            stopLocked();
        }
    }

    private static void stopLocked() {
        stopPool();
        ServerSocket ss = serverSocket;
        serverSocket = null;
        if (ss != null) {
            try {
                ss.close();
            } catch (IOException ignored) {
            }
        }
        Thread t = acceptThread;
        acceptThread = null;
        if (t != null) {
            t.interrupt();
        }
        for (Session session : sessions) {
            session.close();
        }
        for (WsChannel channel : channels) {
            channel.close();
        }
        cooldowns.clear();
        boundIp = "";
        boundPort = 0;
        if (state != State.STOPPED) {
            state = State.STOPPED;
            TgWsProxyLogger.i(TAG, "Stopped SOCKS5/WS listener");
        }
    }

    public static void stopPool() {
        synchronized (poolTimerLock) {
            if (poolTick != null) {
                poolTick.cancel(false);
                poolTick = null;
            }
            warmPool.reset();
            for (WsChannel channel : channels) {
                channel.closeIfIdle();
            }
        }
    }

    private static void acceptLoop(ServerSocket ss) {
        while (!ss.isClosed()) {
            try {
                Socket client = ss.accept();
                if (!slots.tryAcquire()) {
                    TgWsProxyLogger.w(TAG, "Connection limit reached (" + MAX_SESSIONS + ")");
                    closeQuietly(client);
                    continue;
                }
                client.setTcpNoDelay(true);
                client.setSoTimeout(10_000);
                Session session = new Session(client);
                sessions.add(session);
                ioExecutor.execute(session::run);
            } catch (IOException e) {
                if (!ss.isClosed()) {
                    TgWsProxyLogger.e(TAG, "Accept error", e);
                }
                break;
            }
        }
    }

    private static boolean mayWarm() {
        return isRunning()
                && BalgramConfig.isTgWsEnabled()
                && BalgramConfig.getTgWsPoolSize() > 0
                && TgWsProxyNetworkMonitor.getSnapshot().isOnline();
    }

    private static void preparePool(RouteKey route) {
        synchronized (poolTimerLock) {
            if (!mayWarm()) {
                return;
            }
            int target = BalgramConfig.getTgWsPoolSize();
            warmPool.prepare(route, target, cancelled ->
                    dial(route, () -> cancelled.getAsBoolean() || !mayWarm(), true));
            if (poolTick == null) {
                poolTick = poolTimer.scheduleWithFixedDelay(() -> {
                    synchronized (poolTimerLock) {
                        if (!mayWarm()) {
                            stopPool();
                            return;
                        }
                        warmPool.maintain();
                        if (warmPool.isEmpty()) {
                            stopPool();
                        }
                    }
                }, 5, 5, TimeUnit.SECONDS);
            }
        }
    }

    private static final class RouteKey {
        final int dc;
        final boolean media;
        final boolean test;
        final TgWsProxyRoutes.RouteMode primary;
        final TgWsProxyRoutes.RouteMode fallback;
        final boolean cloudflareEnabled;
        final String domains;
        final String workerUrl;
        final String workerPath;
        final String workerSecret;

        RouteKey(int dc, boolean media, boolean test,
                 TgWsProxyRoutes.RouteMode primary, TgWsProxyRoutes.RouteMode fallback,
                 boolean cloudflareEnabled, String domains,
                 String workerUrl, String workerPath, String workerSecret) {
            this.dc = dc;
            this.media = media;
            this.test = test;
            this.primary = primary;
            this.fallback = fallback;
            this.cloudflareEnabled = cloudflareEnabled;
            this.domains = domains;
            this.workerUrl = workerUrl;
            this.workerPath = workerPath;
            this.workerSecret = workerSecret;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof RouteKey)) {
                return false;
            }
            RouteKey r = (RouteKey) other;
            return dc == r.dc
                    && media == r.media
                    && test == r.test
                    && primary == r.primary
                    && fallback == r.fallback
                    && cloudflareEnabled == r.cloudflareEnabled
                    && domains.equals(r.domains)
                    && workerUrl.equals(r.workerUrl)
                    && workerPath.equals(r.workerPath)
                    && workerSecret.equals(r.workerSecret);
        }

        @Override
        public int hashCode() {
            return Objects.hash(dc, media, test, primary, fallback, cloudflareEnabled,
                    domains, workerUrl, workerPath, workerSecret);
        }
    }

    private static WsChannel dial(RouteKey route, BooleanSupplier cancelled, boolean warming) {
        List<String> urls = TgWsProxyRoutes.buildCandidateUrls(
                route.primary,
                route.fallback,
                route.dc,
                route.media,
                route.test,
                route.cloudflareEnabled,
                route.domains,
                route.workerUrl,
                route.workerPath,
                route.workerSecret,
                host -> cooldowns.getOrDefault(host, 0L) > SystemClock.elapsedRealtime()
        );
        for (String url : urls) {
            if (cancelled.getAsBoolean()) {
                return null;
            }
            WsChannel channel = new WsChannel(warming);
            channels.add(channel);
            boolean ready = false;
            String host = safeHost(url);
            long startMs = SystemClock.elapsedRealtime();
            try {
                Request request = new Request.Builder()
                        .url(url)
                        .header("Sec-WebSocket-Protocol", "binary")
                        .build();
                channel.start(request);
                boolean finished = channel.done.await(HANDSHAKE_AWAIT_MS, TimeUnit.MILLISECONDS);
                long elapsedMs = SystemClock.elapsedRealtime() - startMs;
                ready = !cancelled.getAsBoolean() && channel.isOpen();
                if (ready) {
                    cooldowns.remove(host);
                    lastLatencyMs = elapsedMs;
                    lastConnectedHost = host;
                    lastSuccessAtMs = System.currentTimeMillis();
                    failedAttempts.set(0);
                    lastError = "";
                    if (!warming) {
                        TgWsProxyLogger.d(TAG, "DC" + route.dc + (route.media ? " media" : "")
                                + " WS open: " + host + " (" + elapsedMs + "ms)");
                    }
                    return channel;
                }
                if (channel.rateLimited) {
                    cooldowns.put(host, SystemClock.elapsedRealtime() + COOLDOWN_RATE_LIMIT_MS);
                    lastError = TgWsProxyRoutes.classifyFailure(null, 429);
                    TgWsProxyLogger.w(TAG, "DC" + route.dc + " HTTP 429 cooldown 60s on " + host
                            + " (" + elapsedMs + "ms) — " + channel.failureSummary(finished));
                } else if (!cancelled.getAsBoolean()) {
                    long cdMs = !finished ? COOLDOWN_TIMEOUT_MS : COOLDOWN_ERROR_MS;
                    cooldowns.put(host, SystemClock.elapsedRealtime() + cdMs);
                    if (!warming) {
                        failedAttempts.incrementAndGet();
                        lastError = !finished
                                ? com.balgram.pure.i18n.BalgramLocale.tr(
                                        "Тайм-аут WS (" + host + ")",
                                        "WS timeout (" + host + ")"
                                )
                                : (channel.classifiedError.isEmpty() ? channel.failureSummary(true) : channel.classifiedError);
                        TgWsProxyLogger.w(TAG, "DC" + route.dc + " WS handshake failed: " + host
                                + " (" + elapsedMs + "ms) — " + channel.failureSummary(finished));
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            } catch (Throwable t) {
                long elapsedMs = SystemClock.elapsedRealtime() - startMs;
                cooldowns.put(host, SystemClock.elapsedRealtime() + COOLDOWN_ERROR_MS);
                if (!warming) {
                    failedAttempts.incrementAndGet();
                    lastError = TgWsProxyRoutes.classifyFailure(t, null);
                }
                TgWsProxyLogger.w(TAG, "DC" + route.dc + " WS handshake exception: " + host
                        + " (" + elapsedMs + "ms) — " + formatThrowable(t));
            } finally {
                if (!ready) {
                    channel.close();
                }
            }
        }
        return null;
    }

    private static String safeHost(String url) {
        try {
            android.net.Uri u = android.net.Uri.parse(url);
            String host = u.getHost();
            return host != null ? host : "unknown";
        } catch (Exception ignored) {
            return "unknown";
        }
    }

    private static String formatThrowable(Throwable error) {
        if (error == null) {
            return "no throwable";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(error.getClass().getSimpleName());
        String msg = error.getMessage();
        if (msg != null && !msg.isEmpty()) {
            sb.append(": ").append(msg);
        }
        Throwable cause = error.getCause();
        if (cause != null && cause != error) {
            sb.append(" [cause: ").append(cause.getClass().getSimpleName());
            String cMsg = cause.getMessage();
            if (cMsg != null && !cMsg.isEmpty()) {
                sb.append(": ").append(cMsg);
            }
            sb.append(']');
        }
        return sb.toString();
    }

    private static final class WsChannel extends WebSocketListener implements WebSocketWarmPool.Connection {
        final CountDownLatch done = new CountDownLatch(1);
        volatile WebSocket socket;
        volatile boolean rateLimited;
        volatile String failureDetail = "";
        volatile String classifiedError = "";
        volatile String closeDetail = "";
        private boolean opened;
        private boolean terminated;
        private Session owner;
        private final boolean warming;

        WsChannel(boolean warming) {
            this.warming = warming;
        }

        String failureSummary(boolean latchFinished) {
            if (!latchFinished) {
                return "timeout waiting for 101";
            }
            if (!failureDetail.isEmpty()) {
                return failureDetail;
            }
            if (!closeDetail.isEmpty()) {
                return closeDetail;
            }
            return "closed without error details";
        }

        void start(Request request) {
            WebSocket candidate = ClientHolder.INSTANCE.newWebSocket(request, this);
            synchronized (this) {
                socket = candidate;
                if (terminated) {
                    candidate.cancel();
                }
            }
        }

        @Override
        public synchronized boolean isOpen() {
            return opened && !terminated;
        }

        synchronized boolean attach(Session session) {
            if (!isOpen() || owner != null || session.closed.get()) {
                return false;
            }
            owner = session;
            return true;
        }

        void closeIfIdle() {
            synchronized (this) {
                if (!warming || owner != null) {
                    return;
                }
                close();
            }
        }

        @Override
        public void close() {
            Session session;
            WebSocket ws;
            synchronized (this) {
                if (terminated) {
                    return;
                }
                terminated = true;
                session = owner;
                ws = socket;
                done.countDown();
            }
            if (ws != null) {
                ws.cancel();
            }
            channels.remove(this);
            if (session != null) {
                session.close();
            }
        }

        @Override
        public synchronized void onOpen(WebSocket ws, Response response) {
            if (terminated) {
                ws.cancel();
                return;
            }
            opened = true;
            done.countDown();
        }

        @Override
        public void onMessage(WebSocket ws, ByteString bytes) {
            Session session;
            synchronized (this) {
                session = owner;
            }
            if (session == null || bytes.size() > WebSocketPacketFramer.MAX_PACKET + 4) {
                close();
                return;
            }
            if (session.closed.get()) {
                return;
            }
            try {
                OutputStream out = session.output;
                bytes.write(out);
                out.flush();
            } catch (Exception error) {
                close();
            }
        }

        @Override
        public void onMessage(WebSocket ws, String text) {
            close();
        }

        @Override
        public void onFailure(WebSocket ws, Throwable error, Response response) {
            rateLimited = response != null && response.code() == 429;
            classifiedError = TgWsProxyRoutes.classifyFailure(error, response != null ? response.code() : null);
            StringBuilder sb = new StringBuilder();
            if (response != null) {
                sb.append("HTTP ").append(response.code());
                String msg = response.message();
                if (msg != null && !msg.isEmpty()) {
                    sb.append(' ').append(msg);
                }
                String server = response.header("Server");
                if (server != null && !server.isEmpty()) {
                    sb.append(" server=").append(server);
                }
                String cfRay = response.header("CF-RAY");
                if (cfRay != null && !cfRay.isEmpty()) {
                    sb.append(" cf-ray=").append(cfRay);
                }
                String wsProto = response.header("Sec-WebSocket-Protocol");
                if (wsProto != null && !wsProto.isEmpty()) {
                    sb.append(" ws-proto=").append(wsProto);
                }
                String location = response.header("Location");
                if (location != null && !location.isEmpty()) {
                    sb.append(" location=").append(location);
                }
                if (response.code() != 101) {
                    try {
                        String body = response.peekBody(200).string();
                        if (body != null) {
                            String compact = body.replace('\r', ' ').replace('\n', ' ').trim();
                            if (!compact.isEmpty()) {
                                sb.append(" body=\"").append(compact).append('"');
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (error != null) {
                if (sb.length() > 0) {
                    sb.append(" | ");
                }
                sb.append(formatThrowable(error));
            }
            failureDetail = sb.toString();
            close();
        }

        @Override
        public void onClosing(WebSocket ws, int code, String reason) {
            closeDetail = "closing " + code + (reason != null && !reason.isEmpty() ? ": " + reason : "");
            close();
        }

        @Override
        public void onClosed(WebSocket ws, int code, String reason) {
            closeDetail = "closed " + code + (reason != null && !reason.isEmpty() ? ": " + reason : "");
            close();
        }
    }

    private static final class Session {
        final Socket client;
        final AtomicBoolean closed = new AtomicBoolean();
        InputStream input;
        OutputStream output;
        volatile WsChannel channel;
        volatile Socket tcp;

        Session(Socket client) {
            this.client = client;
        }

        void run() {
            try {
                input = client.getInputStream();
                output = client.getOutputStream();

                // 1. SOCKS5 handshake
                Target target = negotiateSocks5(input, output);
                if (target == null || closed.get()) {
                    return;
                }
                // After handshake, allow idle read wait for MTProto traffic
                client.setSoTimeout(0);

                // 2. Read 64-byte MTProto obfuscated2 init header
                byte[] initHeader = WebSocketPacketFramer.readInitHeader(input);
                WebSocketPacketFramer.DcInfo info = WebSocketPacketFramer.inspectInitHeader(initHeader);
                int dc = info.dc != 0 ? info.dc : TgWsProxyRoutes.resolveDcFromAddress(target.host);

                TgWsProxyNetworkMonitor.NetworkSnapshot net = TgWsProxyNetworkMonitor.getSnapshot();
                TgWsProxyRoutes.RouteMode primary = TgWsProxyRoutes.activeRouteForNetwork(net);
                TgWsProxyRoutes.RouteMode fallback = TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsFallbackRoute());
                boolean allowTcpFallback = BalgramConfig.isTgWsTcpFallback()
                        || primary == TgWsProxyRoutes.RouteMode.TCP_FALLBACK
                        || fallback == TgWsProxyRoutes.RouteMode.TCP_FALLBACK;

                if (!info.abridged || dc == 0 || primary == TgWsProxyRoutes.RouteMode.TCP_FALLBACK) {
                    if (allowTcpFallback || !info.abridged || dc == 0) {
                        bridgeTcp(target, initHeader, dc);
                    } else {
                        TgWsProxyLogger.w(TAG, "Dropped non-WS or unknown DC connection");
                    }
                    return;
                }

                RouteKey route = new RouteKey(
                        dc,
                        info.media,
                        info.test,
                        primary,
                        fallback,
                        BalgramConfig.isTgWsCloudflareEnabled(),
                        BalgramConfig.getTgWsCloudflareDomains(),
                        BalgramConfig.getTgWsCfWorkerUrl(),
                        BalgramConfig.getTgWsCfWorkerPath(),
                        BalgramConfig.getTgWsCfWorkerSecret()
                );

                WsChannel ready = warmPool.take(route);
                boolean hit = ready != null;
                if (ready == null) {
                    ready = dial(route, closed::get, false);
                }
                if (ready != null) {
                    channel = ready;
                    if (!ready.attach(this)) {
                        ready.close();
                        return;
                    }
                    TgWsProxyLogger.d(TAG, "DC" + dc + (hit ? " pool hit" : " pool miss") + " (" + primary.getKey() + ")");
                    if (!closed.get()) {
                        preparePool(route);
                    }
                    WebSocketPacketFramer framer = new WebSocketPacketFramer(input);
                    send(framer.initFromHeader(initHeader));
                    while (!closed.get()) {
                        send(framer.packet());
                    }
                } else if (allowTcpFallback && !closed.get()) {
                    TgWsProxyLogger.i(TAG, "DC" + dc + " WS unavailable -> TCP fallback");
                    bridgeTcp(target, initHeader, dc);
                } else {
                    if (lastError.isEmpty()) {
                        lastError = com.balgram.pure.i18n.BalgramLocale.tr(
                                "Все WebSocket-маршруты недоступны (TCP fallback выключен)",
                                "All WebSocket routes are unavailable (TCP fallback disabled)"
                        );
                    }
                    TgWsProxyLogger.w(TAG, "DC" + dc + " WS unavailable and TCP fallback disabled");
                }
            } catch (EOFException ignored) {
            } catch (Exception e) {
                if (!closed.get()) {
                    TgWsProxyLogger.d(TAG, "Session ended: " + e.getClass().getSimpleName());
                }
            } finally {
                close();
            }
        }

        private void send(byte[] bytes) throws Exception {
            WsChannel wsCh = channel;
            if (wsCh == null) {
                throw new IOException("No WS channel");
            }
            WebSocket socket = wsCh.socket;
            if (socket == null) {
                throw new IOException("No WS socket");
            }
            while (!closed.get() && socket.queueSize() + bytes.length > MAX_QUEUE) {
                Thread.sleep(10);
            }
            if (closed.get() || !socket.send(ByteString.of(bytes))) {
                throw new IOException("WS closed");
            }
        }

        private void bridgeTcp(Target target, byte[] initHeader, int dc) throws Exception {
            Socket direct = new Socket(Proxy.NO_PROXY);
            tcp = direct;
            if (closed.get()) {
                return;
            }
            direct.connect(new InetSocketAddress(target.host, target.port), 4000);
            direct.setTcpNoDelay(true);
            OutputStream directOut = direct.getOutputStream();
            if (initHeader != null) {
                directOut.write(initHeader);
                directOut.flush();
            }
            if (dc > 0) {
                TgWsProxyLogger.d(TAG, "DC" + dc + " direct TCP connected");
            }
            ioExecutor.execute(() -> {
                try {
                    copyStream(direct.getInputStream(), output);
                } catch (Exception ignored) {
                } finally {
                    close();
                }
            });
            copyStream(input, directOut);
        }

        private void copyStream(InputStream source, OutputStream destination) throws IOException {
            byte[] buffer = new byte[64 * 1024];
            int n;
            while (!closed.get() && (n = source.read(buffer)) >= 0) {
                if (n > 0) {
                    destination.write(buffer, 0, n);
                    destination.flush();
                }
            }
        }

        void close() {
            if (!closed.compareAndSet(false, true)) {
                return;
            }
            WsChannel ws = channel;
            if (ws != null) {
                ws.close();
            }
            Socket direct = tcp;
            if (direct != null) {
                closeQuietly(direct);
            }
            closeQuietly(client);
            sessions.remove(this);
            slots.release();
        }
    }

    private static final class Target {
        final String host;
        final int port;

        Target(String host, int port) {
            this.host = host;
            this.port = port;
        }
    }

    private static Target negotiateSocks5(InputStream in, OutputStream out) throws IOException {
        int ver = in.read();
        if (ver != 0x05) {
            return null;
        }
        int nMethods = in.read();
        if (nMethods < 0) {
            return null;
        }
        byte[] methods = new byte[nMethods];
        readFully(in, methods);
        // Reply: SOCKS5, NO AUTHENTICATION REQUIRED
        out.write(new byte[]{0x05, 0x00});
        out.flush();

        int reqVer = in.read();
        int cmd = in.read();
        in.read(); // RSV
        int atyp = in.read();
        if (reqVer != 0x05 || cmd != 0x01) {
            out.write(new byte[]{0x05, 0x07, 0x00, 0x01, 0, 0, 0, 0, 0, 0});
            out.flush();
            return null;
        }
        String host;
        if (atyp == 0x01) { // IPv4
            byte[] addr = new byte[4];
            readFully(in, addr);
            host = (addr[0] & 0xff) + "." + (addr[1] & 0xff) + "." + (addr[2] & 0xff) + "." + (addr[3] & 0xff);
        } else if (atyp == 0x03) { // Domain
            int len = in.read();
            if (len <= 0) {
                return null;
            }
            byte[] domain = new byte[len];
            readFully(in, domain);
            host = new String(domain, StandardCharsets.US_ASCII);
        } else if (atyp == 0x04) { // IPv6
            byte[] addr = new byte[16];
            readFully(in, addr);
            host = InetAddress.getByAddress(addr).getHostAddress();
        } else {
            out.write(new byte[]{0x05, 0x08, 0x00, 0x01, 0, 0, 0, 0, 0, 0});
            out.flush();
            return null;
        }
        byte[] portBytes = new byte[2];
        readFully(in, portBytes);
        int port = ((portBytes[0] & 0xff) << 8) | (portBytes[1] & 0xff);

        // Reply success
        out.write(new byte[]{0x05, 0x00, 0x00, 0x01, 0, 0, 0, 0, 0, 0});
        out.flush();
        return new Target(host, port);
    }

    private static void readFully(InputStream in, byte[] buffer) throws IOException {
        int offset = 0;
        while (offset < buffer.length) {
            int n = in.read(buffer, offset, buffer.length - offset);
            if (n < 0) {
                throw new EOFException();
            }
            offset += n;
        }
    }

    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
