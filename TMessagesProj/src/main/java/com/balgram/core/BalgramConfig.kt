package com.balgram.core

import android.content.Context
import android.content.SharedPreferences

/**
 * Core configuration store for balGram Pure.
 * Wraps a dedicated SharedPreferences file isolated from Telegram's stock configs,
 * ready for future settings and portable modules.
 */
object BalgramConfig {
    private const val PREFS_NAME = "balgram_pure_config"

    @Volatile
    private var prefs: SharedPreferences? = null

    @JvmStatic
    fun init(context: Context) {
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    prefs = context.applicationContext.getSharedPreferences(
                        PREFS_NAME,
                        Context.MODE_PRIVATE
                    )
                }
            }
        }
    }

    private fun requirePrefs(): SharedPreferences {
        return checkNotNull(prefs) { "BalgramConfig.init(context) must be called before use" }
    }

    @JvmStatic
    fun isInitialized(): Boolean = prefs != null

    @JvmStatic
    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean =
        requirePrefs().getBoolean(key, defaultValue)

    @JvmStatic
    fun setBoolean(key: String, value: Boolean) {
        requirePrefs().edit().putBoolean(key, value).apply()
    }

    @JvmStatic
    fun getInt(key: String, defaultValue: Int = 0): Int =
        requirePrefs().getInt(key, defaultValue)

    @JvmStatic
    fun setInt(key: String, value: Int) {
        requirePrefs().edit().putInt(key, value).apply()
    }

    @JvmStatic
    fun getLong(key: String, defaultValue: Long = 0L): Long =
        requirePrefs().getLong(key, defaultValue)

    @JvmStatic
    fun setLong(key: String, value: Long) {
        requirePrefs().edit().putLong(key, value).apply()
    }

    @JvmStatic
    fun getString(key: String, defaultValue: String? = null): String? =
        requirePrefs().getString(key, defaultValue)

    @JvmStatic
    fun setString(key: String, value: String?) {
        requirePrefs().edit().putString(key, value).apply()
    }

    @JvmStatic
    fun remove(key: String) {
        requirePrefs().edit().remove(key).apply()
    }

    @JvmStatic
    fun contains(key: String): Boolean = requirePrefs().contains(key)
}
