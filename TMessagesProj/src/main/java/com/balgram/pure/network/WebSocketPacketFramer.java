package com.balgram.pure.network;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.ShortBufferException;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Obfuscated abridged MTProto framer: one complete transport packet per WebSocket binary message.
 * Ported from regram-ref (org.telegram.tgnet.WebSocketPacketFramer) with DC extraction support
 * for local SOCKS5-to-WebSocket bridging.
 * The cipher is only a framing cursor; original ciphertext is forwarded unchanged.
 */
public final class WebSocketPacketFramer {
    public static final int MAX_PACKET = 16 * 1024 * 1024 - 4;
    private final InputStream input;
    private final byte[] scratch = new byte[8192];
    private Cipher cursor;

    public static final class DcInfo {
        public final int dc;
        public final boolean media;
        public final boolean test;
        public final boolean abridged;

        DcInfo(int dc, boolean media, boolean test, boolean abridged) {
            this.dc = dc;
            this.media = media;
            this.test = test;
            this.abridged = abridged;
        }
    }

    public WebSocketPacketFramer(InputStream input) {
        this.input = input;
    }

    public static byte[] readInitHeader(InputStream input) throws IOException {
        byte[] bytes = new byte[64];
        int offset = 0;
        while (offset < 64) {
            int n = input.read(bytes, offset, 64 - offset);
            if (n < 0) {
                throw new EOFException("EOF while reading MTProto init header");
            }
            if (n > 0) {
                offset += n;
            }
        }
        return bytes;
    }

    public static DcInfo inspectInitHeader(byte[] init) throws Exception {
        if (init == null || init.length != 64) {
            return new DcInfo(0, false, false, false);
        }
        Cipher probe = Cipher.getInstance("AES/CTR/NoPadding");
        probe.init(
                Cipher.DECRYPT_MODE,
                new SecretKeySpec(Arrays.copyOfRange(init, 8, 40), "AES"),
                new IvParameterSpec(Arrays.copyOfRange(init, 40, 56))
        );
        byte[] plain = probe.update(init);
        boolean abridged = true;
        for (int i = 56; i < 60; i++) {
            if ((plain[i] & 0xff) != 0xef) {
                abridged = false;
                break;
            }
        }
        // Signed 16-bit LE DC ID stored at offset 60..62 in obfuscated2 header.
        short rawDc = (short) ((plain[60] & 0xff) | ((plain[61] & 0xff) << 8));
        boolean media = rawDc < 0;
        int absDc = Math.abs(rawDc);
        boolean test = false;
        if (absDc >= 10000) {
            test = true;
            absDc -= 10000;
        }
        if (absDc == 203) {
            absDc = 2;
        }
        if (absDc < 1 || absDc > 5) {
            absDc = 0;
        }
        return new DcInfo(absDc, media, test, abridged);
    }

    public byte[] initFromHeader(byte[] init) throws Exception {
        if (init == null || init.length != 64) {
            throw new IOException("Invalid MTProto init header length");
        }
        cursor = Cipher.getInstance("AES/CTR/NoPadding");
        cursor.init(
                Cipher.DECRYPT_MODE,
                new SecretKeySpec(Arrays.copyOfRange(init, 8, 40), "AES"),
                new IvParameterSpec(Arrays.copyOfRange(init, 40, 56))
        );
        byte[] plain = cursor.update(init);
        for (int i = 56; i < 60; i++) {
            if ((plain[i] & 0xff) != 0xef) {
                throw new IOException("Unsupported MTProto transport");
            }
        }
        return init;
    }

    public byte[] packet() throws IOException {
        byte[] first = read(1);
        int words = cursor.update(first)[0] & 0x7f; // high bit requests a quick ACK
        byte[] tail = words == 0x7f ? read(3) : new byte[0];
        if (tail.length != 0) {
            byte[] plain = cursor.update(tail);
            words = (plain[0] & 0xff) | ((plain[1] & 0xff) << 8) | ((plain[2] & 0xff) << 16);
        }
        long length = words * 4L;
        if (length == 0 || length > MAX_PACKET) {
            throw new IOException("Invalid MTProto packet size: " + length);
        }
        byte[] body = read((int) length);
        try {
            for (int offset = 0; offset < body.length; offset += scratch.length) {
                cursor.update(body, offset, Math.min(scratch.length, body.length - offset), scratch, 0);
            }
        } catch (ShortBufferException error) {
            throw new IOException(error);
        }
        byte[] message = new byte[1 + tail.length + body.length];
        message[0] = first[0];
        System.arraycopy(tail, 0, message, 1, tail.length);
        System.arraycopy(body, 0, message, 1 + tail.length, body.length);
        return message;
    }

    private byte[] read(int count) throws IOException {
        byte[] bytes = new byte[count];
        int offset = 0;
        while (offset < count) {
            int n = input.read(bytes, offset, count - offset);
            if (n < 0) {
                throw new EOFException();
            }
            if (n > 0) {
                offset += n;
            }
        }
        return bytes;
    }
}
