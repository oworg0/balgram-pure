package com.balgram.pure.config

import android.content.Context
import android.content.SharedPreferences
import com.balgram.pure.relay.DeviceSecureStorage
import org.json.JSONArray
import java.util.concurrent.CopyOnWriteArraySet

/**
 * SharedPreferences backing store, listener registry, generic typed accessors, and
 * DeviceSecureStorage migration/stripping/hydration for balGram Pure configuration.
 *
 * Part of the Stage 4 BalgramConfig decomposition; all call sites may continue using
 * [BalgramConfig] as the backward-compatible facade.
 */
object BalgramConfigStore {
    internal fun getAppContext(): Context? = appContext

    // --- CORE ---
    const val PREFS_NAME = "balgram_pure_config"


    // --- Backing Store & Migration ---
    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    private var appContext: Context? = null

    private val listeners = CopyOnWriteArraySet<BalgramConfig.Listener>()

    @JvmStatic
    fun init(context: Context) {
        val ctx = context.applicationContext
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    appContext = ctx
                    prefs = ctx.getSharedPreferences(
                        PREFS_NAME,
                        Context.MODE_PRIVATE
                    )
                    migrateSecretsToSecureStorage(ctx)
                }
            }
        } else if (appContext == null) {
            appContext = ctx
            migrateSecretsToSecureStorage(ctx)
        }
    }

    /**
     * Migrates legacy plaintext AI/Groq API keys and Cloudflare Worker secret from
     * SharedPreferences (`balgram_pure_config`) into hardware-backed [DeviceSecureStorage].
     * Preserves all `BalgramConfig.KEY_*` names and removes plaintext entries only after
     * confirming secure persistence succeeded.
     *
     * TODO(needs-device-verify): Verify migration on real devices upgraded from 13.4.6.
     */
    private fun migrateSecretsToSecureStorage(ctx: Context) {
        try {
            val p = prefs ?: return
            val simpleSecretKeys = arrayOf(
                BalgramAiSecurityConfig.KEY_AI_API_KEY,
                BalgramAiSecurityConfig.KEY_STT_GROQ_API_KEY,
                BalgramProxyConfig.KEY_TGWS_CF_WORKER_SECRET
            )
            val editor = p.edit()
            var dirty = false
            for (key in simpleSecretKeys) {
                if (!p.contains(key)) continue
                val legacy = p.getString(key, "")?.trim().orEmpty()
                if (legacy.isEmpty()) {
                    editor.remove(key)
                    dirty = true
                } else if (DeviceSecureStorage.putSecret(ctx, key, legacy)) {
                    editor.remove(key)
                    dirty = true
                }
            }
            val rawServices = p.getString(BalgramAiSecurityConfig.KEY_AI_SERVICES_JSON, "").orEmpty()
            if (rawServices.contains("\"api_key\"")) {
                val stripped = stripAndStoreAiServiceKeys(ctx, rawServices)
                if (stripped != null && stripped != rawServices) {
                    editor.putString(BalgramAiSecurityConfig.KEY_AI_SERVICES_JSON, stripped)
                    dirty = true
                }
            }
            if (dirty) {
                editor.apply()
            }
        } catch (_: Throwable) {
            // Never crash app startup if OEM KeyStore temporarily errors.
        }
    }

    internal fun getSecretValue(key: String): String {
        if (!isInitialized()) return ""
        val ctx = appContext
        if (ctx != null) {
            val secure = DeviceSecureStorage.getSecret(ctx, key)
            if (secure.isNotEmpty()) return secure
        }
        // Fallback only if a legacy value could not yet be migrated (e.g. broken OEM KeyStore).
        return getString(key, "").trim()
    }

    internal fun setSecretValue(key: String, value: String) {
        val clean = value.trim()
        val ctx = appContext
        if (ctx != null) {
            val savedSecure = if (clean.isEmpty()) {
                DeviceSecureStorage.removeSecret(ctx, key)
            } else {
                DeviceSecureStorage.putSecret(ctx, key, clean)
            }
            if (savedSecure) {
                if (isInitialized() && requirePrefs().contains(key)) {
                    requirePrefs().edit().remove(key).apply()
                }
                notifyChanged(key)
                return
            }
        }
        if (clean.isEmpty()) {
            remove(key)
        } else {
            setString(key, clean)
        }
    }

    internal fun stripAndStoreAiServiceKeys(ctx: Context, rawJson: String): String? {
        if (rawJson.isBlank()) return rawJson
        return try {
            val arr = JSONArray(rawJson)
            val liveSecretKeys = HashSet<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                if (id.isEmpty()) continue
                val secretKey = DeviceSecureStorage.SECRET_AI_SERVICE_KEY_PREFIX + id
                liveSecretKeys.add(secretKey)
                val apiKey = obj.optString("api_key", "").trim()
                if (apiKey.isNotEmpty()) {
                    if (DeviceSecureStorage.putSecret(ctx, secretKey, apiKey)) {
                        obj.put("api_key", "")
                    }
                }
            }
            // Remove vaulted keys belonging to deleted AI service profiles.
            for (existingKey in DeviceSecureStorage.getSecretKeysWithPrefix(ctx, DeviceSecureStorage.SECRET_AI_SERVICE_KEY_PREFIX)) {
                if (!liveSecretKeys.contains(existingKey)) {
                    DeviceSecureStorage.removeSecret(ctx, existingKey)
                }
            }
            arr.toString()
        } catch (_: Throwable) {
            null
        }
    }

    internal fun hydrateAiServiceKeys(ctx: Context, rawJson: String): String {
        if (rawJson.isBlank()) return rawJson
        return try {
            val arr = JSONArray(rawJson)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                if (id.isEmpty()) continue
                val existing = obj.optString("api_key", "").trim()
                if (existing.isEmpty()) {
                    val vaulted = DeviceSecureStorage.getSecret(ctx, DeviceSecureStorage.SECRET_AI_SERVICE_KEY_PREFIX + id)
                    if (vaulted.isNotEmpty()) {
                        obj.put("api_key", vaulted)
                    }
                }
            }
            arr.toString()
        } catch (_: Throwable) {
            rawJson
        }
    }

    @JvmStatic
    fun ensureInitialized() {
        if (prefs == null) {
            try {
                val ctx = org.telegram.messenger.ApplicationLoader.applicationContext
                if (ctx != null) {
                    init(ctx)
                }
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun isInitialized(): Boolean = prefs != null

    internal fun requirePrefs(): SharedPreferences =
        checkNotNull(prefs) { "com.balgram.pure.config.BalgramConfig.init(context) must be called before use" }

    @JvmStatic
    fun addListener(listener: BalgramConfig.Listener) {
        listeners.add(listener)
    }

    @JvmStatic
    fun removeListener(listener: BalgramConfig.Listener) {
        listeners.remove(listener)
    }

    internal fun notifyChanged(key: String) {
        for (listener in listeners) {
            listener.onConfigChanged(key)
        }
    }


    // --- Generic helpers ---
    @JvmStatic
    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean =
        requirePrefs().getBoolean(key, defaultValue)

    @JvmStatic
    fun setBoolean(key: String, value: Boolean) {
        requirePrefs().edit().putBoolean(key, value).apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun setBooleanCommit(key: String, value: Boolean) {
        requirePrefs().edit().putBoolean(key, value).commit()
        notifyChanged(key)
    }

    @JvmStatic
    fun getInt(key: String, defaultValue: Int = 0): Int =
        requirePrefs().getInt(key, defaultValue)

    @JvmStatic
    fun setInt(key: String, value: Int) {
        requirePrefs().edit().putInt(key, value).apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun getLong(key: String, defaultValue: Long = 0L): Long =
        requirePrefs().getLong(key, defaultValue)

    @JvmStatic
    fun setLong(key: String, value: Long) {
        requirePrefs().edit().putLong(key, value).apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun getFloat(key: String, defaultValue: Float = 0f): Float =
        requirePrefs().getFloat(key, defaultValue)

    @JvmStatic
    fun setFloat(key: String, value: Float) {
        requirePrefs().edit().putFloat(key, value).apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun getString(key: String, defaultValue: String = ""): String =
        requirePrefs().getString(key, defaultValue) ?: defaultValue

    @JvmStatic
    fun setString(key: String, value: String?) {
        requirePrefs().edit().putString(key, value ?: "").apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun setStringCommit(key: String, value: String?) {
        requirePrefs().edit().putString(key, value ?: "").commit()
        notifyChanged(key)
    }

    @JvmStatic
    fun remove(key: String) {
        requirePrefs().edit().remove(key).apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun contains(key: String): Boolean = requirePrefs().contains(key)

}
