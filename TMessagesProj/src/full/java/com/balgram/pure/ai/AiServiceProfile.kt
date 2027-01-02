package com.balgram.pure.ai

import android.content.Context
import android.os.Build
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.AiPreset
import com.balgram.pure.config.BalgramConfig.AiProvider
import com.balgram.pure.i18n.BalgramLocale
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Saved AI service connection profile.
 * Multiple profiles are stored as JSON in [BalgramConfig.KEY_AI_SERVICES_JSON].
 */
data class AiServiceProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val model: String = "",
    val baseUrl: String = "",
    val apiKey: String = "",
    val providerType: String = PROVIDER_OPENAI,
    val systemPrompt: String = "",
    val temperaturePercent: Int = -1,
    val reasoningEnabled: Boolean = false,
    val lastStatus: String = STATUS_UNKNOWN,
    val lastLatencyMs: Long = 0L,
    val lastError: String = "",
    val isOnDevice: Boolean = false
) {
    val displayName: String
        get() = when {
            model.isNotBlank() -> model.trim()
            name.isNotBlank() -> name.trim()
            else -> BalgramLocale.tr("Без модели", "No model")
        }

    fun toAiProvider(): AiProvider = when (providerType) {
        PROVIDER_GEMINI -> AiProvider.GEMINI
        else -> AiProvider.OPENAI_COMPAT
    }

    fun effectiveSystemPrompt(): String =
        systemPrompt.trim().ifEmpty { BalgramConfig.getAiSystemPrompt() }

    fun effectiveTemperaturePercent(): Int =
        if (temperaturePercent in 0..200) temperaturePercent else BalgramConfig.getAiTemperaturePercent()

    fun effectiveTemperature(): Float = effectiveTemperaturePercent() / 100f

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("model", model)
        put("base_url", baseUrl)
        put("api_key", apiKey)
        put("provider_type", providerType)
        put("system_prompt", systemPrompt)
        put("temperature_percent", temperaturePercent)
        put("reasoning_enabled", reasoningEnabled)
        put("last_status", lastStatus)
        put("last_latency_ms", lastLatencyMs)
        put("last_error", lastError)
    }

    companion object {
        const val PROVIDER_OPENAI = "openai"
        const val PROVIDER_GEMINI = "gemini"
        const val PROVIDER_CUSTOM = "custom"

        const val STATUS_UNKNOWN = "unknown"
        const val STATUS_READY = "ready"
        const val STATUS_ERROR = "error"

        const val ON_DEVICE_ID = "on-device-aicore"

        @JvmStatic
        fun fromJson(obj: JSONObject): AiServiceProfile {
            val rawId = obj.optString("id", "").trim()
            val model = obj.optString("model", "").trim()
            val name = obj.optString("name", "").trim()
            val providerRaw = obj.optString("provider_type", PROVIDER_OPENAI).trim()
            val provider = when (providerRaw) {
                PROVIDER_GEMINI, "gemini" -> PROVIDER_GEMINI
                PROVIDER_CUSTOM, "custom" -> PROVIDER_CUSTOM
                else -> PROVIDER_OPENAI
            }
            val statusRaw = obj.optString("last_status", STATUS_UNKNOWN).trim()
            val status = when (statusRaw) {
                STATUS_READY -> STATUS_READY
                STATUS_ERROR -> STATUS_ERROR
                else -> STATUS_UNKNOWN
            }
            return AiServiceProfile(
                id = rawId.ifEmpty { UUID.randomUUID().toString() },
                name = name.ifEmpty { model },
                model = model,
                baseUrl = obj.optString("base_url", "").trim(),
                apiKey = obj.optString("api_key", "").trim(),
                providerType = provider,
                systemPrompt = obj.optString("system_prompt", "").trim(),
                temperaturePercent = obj.optInt("temperature_percent", -1),
                reasoningEnabled = obj.optBoolean("reasoning_enabled", false),
                lastStatus = status,
                lastLatencyMs = obj.optLong("last_latency_ms", 0L),
                lastError = obj.optString("last_error", "").trim()
            )
        }

        @JvmStatic
        fun listToJson(list: List<AiServiceProfile>): String {
            val arr = JSONArray()
            for (item in list) {
                if (!item.isOnDevice) {
                    arr.put(item.toJson())
                }
            }
            return arr.toString()
        }

        @JvmStatic
        fun listFromJson(raw: String): MutableList<AiServiceProfile> {
            val result = ArrayList<AiServiceProfile>()
            if (raw.isBlank()) return result
            return try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    result.add(fromJson(obj))
                }
                result
            } catch (_: Throwable) {
                ArrayList()
            }
        }
    }
}

/**
 * Quick presets shown as chips in the AI service editor.
 */
enum class AiServicePreset(
    val key: String,
    private val titleRu: String,
    private val titleEn: String,
    val providerType: String,
    val baseUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>
) {
    GEMINI(
        "gemini", "Gemini", "Gemini",
        AiServiceProfile.PROVIDER_GEMINI,
        "https://generativelanguage.googleapis.com/v1beta",
        "gemini-2.5-flash",
        listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash")
    ),
    OPENAI(
        "openai", "OpenAI", "OpenAI",
        AiServiceProfile.PROVIDER_OPENAI,
        "https://api.openai.com/v1",
        "gpt-4o-mini",
        listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "gpt-4.1")
    ),
    OPENROUTER(
        "openrouter", "OpenRouter", "OpenRouter",
        AiServiceProfile.PROVIDER_OPENAI,
        "https://openrouter.ai/api/v1",
        "openai/gpt-4o-mini",
        listOf("openai/gpt-4o-mini", "google/gemini-2.5-flash", "deepseek/deepseek-chat-v3-0324:free")
    ),
    PERPLEXITY(
        "perplexity", "Perplexity", "Perplexity",
        AiServiceProfile.PROVIDER_OPENAI,
        "https://api.perplexity.ai",
        "sonar-pro",
        listOf("sonar-pro", "sonar", "sonar-reasoning-pro")
    ),
    OLLAMA_CUSTOM(
        "ollama", "Свой", "Custom",
        AiServiceProfile.PROVIDER_CUSTOM,
        "http://127.0.0.1:11434/v1",
        "llama3.2",
        listOf("llama3.2", "qwen2.5:7b", "gemma3:4b", "deepseek-chat")
    );

    val title: String get() = BalgramLocale.tr(titleRu, titleEn)

    companion object {
        @JvmStatic
        fun matchByBaseUrl(url: String): AiServicePreset? {
            val clean = url.trim().trimEnd('/').lowercase()
            if (clean.isEmpty()) return null
            return when {
                clean.contains("generativelanguage.googleapis.com") -> GEMINI
                clean.contains("api.openai.com") -> OPENAI
                clean.contains("openrouter.ai") -> OPENROUTER
                clean.contains("api.perplexity.ai") -> PERPLEXITY
                clean.contains("127.0.0.1") || clean.contains("localhost") -> OLLAMA_CUSTOM
                else -> OLLAMA_CUSTOM
            }
        }
    }
}

/**
 * Manages persisted AI service profiles, active profile selection,
 * and automatic one-time migration from legacy single-service config keys.
 */
object AiServiceManager {

    @Volatile
    private var migrated = false

    @JvmStatic
    @Synchronized
    fun ensureMigrated() {
        if (!BalgramConfig.isInitialized()) return
        val existingRaw = BalgramConfig.getAiServicesJson().trim()
        if (existingRaw.isNotEmpty()) {
            migrated = true
            return
        }
        if (migrated) return
        migrated = true

        // Migrate existing single-provider settings so no user loses their API key or model
        val legacyKey = BalgramConfig.getAiApiKey().trim()
        val legacyUrl = BalgramConfig.getAiBaseUrl().trim()
        val legacyModel = BalgramConfig.getAiModel().trim()
        val legacyProvider = BalgramConfig.getAiProvider()
        val legacyPreset = BalgramConfig.getAiPreset()
        val legacySysPrompt = BalgramConfig.getAiSystemPrompt().trim()
        val legacyTempPct = BalgramConfig.getAiTemperaturePercent()

        val hasCustomLegacy = legacyKey.isNotEmpty() ||
            BalgramConfig.contains(BalgramConfig.KEY_AI_BASE_URL) ||
            BalgramConfig.contains(BalgramConfig.KEY_AI_MODEL) ||
            BalgramConfig.isAiEnabled()

        if (hasCustomLegacy) {
            val providerType = when {
                legacyProvider == AiProvider.GEMINI || legacyPreset == AiPreset.GEMINI -> AiServiceProfile.PROVIDER_GEMINI
                legacyPreset == AiPreset.OLLAMA || legacyPreset == AiPreset.CUSTOM -> AiServiceProfile.PROVIDER_CUSTOM
                else -> AiServiceProfile.PROVIDER_OPENAI
            }
            val profile = AiServiceProfile(
                id = "migrated-default",
                name = legacyModel.ifEmpty { legacyPreset.title },
                model = legacyModel.ifEmpty { legacyPreset.defaultModel },
                baseUrl = legacyUrl.ifEmpty { legacyPreset.defaultBaseUrl },
                apiKey = legacyKey,
                providerType = providerType,
                systemPrompt = if (legacySysPrompt == BalgramConfig.DEFAULT_AI_SYSTEM_PROMPT) "" else legacySysPrompt,
                temperaturePercent = if (legacyTempPct == BalgramConfig.DEFAULT_AI_TEMPERATURE_PERCENT) -1 else legacyTempPct,
                lastStatus = AiServiceProfile.STATUS_UNKNOWN
            )
            BalgramConfig.setAiServicesJson(AiServiceProfile.listToJson(listOf(profile)))
            BalgramConfig.setAiActiveServiceId(profile.id)
        } else {
            BalgramConfig.setAiServicesJson("[]")
        }
    }

    @JvmStatic
    fun getServices(context: Context? = null): MutableList<AiServiceProfile> {
        ensureMigrated()
        val list = if (BalgramConfig.isInitialized()) {
            AiServiceProfile.listFromJson(BalgramConfig.getAiServicesJson())
        } else {
            ArrayList()
        }
        if (context != null && isOnDeviceAiRuntimeAvailable(context)) {
            list.add(
                AiServiceProfile(
                    id = AiServiceProfile.ON_DEVICE_ID,
                    name = "On-device AI",
                    model = "On-device",
                    baseUrl = "AICore",
                    apiKey = "",
                    providerType = AiServiceProfile.PROVIDER_CUSTOM,
                    lastStatus = AiServiceProfile.STATUS_READY,
                    isOnDevice = true
                )
            )
        }
        return list
    }

    @JvmStatic
    fun getActiveServiceId(): String {
        ensureMigrated()
        return BalgramConfig.getAiActiveServiceId()
    }

    @JvmStatic
    fun getActiveService(context: Context? = null): AiServiceProfile? {
        val services = getServices(context)
        if (services.isEmpty()) return null
        val activeId = getActiveServiceId()
        return services.firstOrNull { it.id == activeId } ?: services.first()
    }

    @JvmStatic
    fun getServiceById(id: String?): AiServiceProfile? {
        if (id.isNullOrBlank()) return null
        return getServices().firstOrNull { it.id == id }
    }

    @JvmStatic
    @Synchronized
    fun setActiveService(id: String) {
        ensureMigrated()
        val services = AiServiceProfile.listFromJson(BalgramConfig.getAiServicesJson())
        val target = services.firstOrNull { it.id == id } ?: return
        BalgramConfig.setAiActiveServiceId(target.id)
        syncLegacyFields(target)
    }

    @JvmStatic
    @Synchronized
    fun upsertService(profile: AiServiceProfile, makeActive: Boolean = false): AiServiceProfile {
        ensureMigrated()
        if (profile.isOnDevice) return profile
        val services = AiServiceProfile.listFromJson(BalgramConfig.getAiServicesJson())
        val idx = services.indexOfFirst { it.id == profile.id }
        val normalized = profile.copy(
            name = profile.name.trim().ifEmpty { profile.model.trim() },
            model = profile.model.trim(),
            baseUrl = profile.baseUrl.trim(),
            apiKey = profile.apiKey.trim(),
            systemPrompt = profile.systemPrompt.trim()
        )
        if (idx >= 0) {
            services[idx] = normalized
        } else {
            services.add(normalized)
        }
        BalgramConfig.setAiServicesJson(AiServiceProfile.listToJson(services))

        val currentActive = BalgramConfig.getAiActiveServiceId()
        if (makeActive || currentActive.isBlank() || services.none { it.id == currentActive }) {
            BalgramConfig.setAiActiveServiceId(normalized.id)
            syncLegacyFields(normalized)
        } else if (currentActive == normalized.id) {
            syncLegacyFields(normalized)
        }
        return normalized
    }

    @JvmStatic
    @Synchronized
    fun deleteService(id: String) {
        ensureMigrated()
        val services = AiServiceProfile.listFromJson(BalgramConfig.getAiServicesJson())
        val removed = services.removeAll { it.id == id }
        if (!removed) return
        BalgramConfig.setAiServicesJson(AiServiceProfile.listToJson(services))

        if (BalgramConfig.getAiActiveServiceId() == id) {
            val next = services.firstOrNull()
            if (next != null) {
                BalgramConfig.setAiActiveServiceId(next.id)
                syncLegacyFields(next)
            } else {
                BalgramConfig.setAiActiveServiceId("")
            }
        }
    }

    @JvmStatic
    @Synchronized
    fun updateStatus(id: String, status: String, latencyMs: Long = 0L, error: String = "") {
        ensureMigrated()
        val services = AiServiceProfile.listFromJson(BalgramConfig.getAiServicesJson())
        val idx = services.indexOfFirst { it.id == id }
        if (idx < 0) return
        services[idx] = services[idx].copy(
            lastStatus = status,
            lastLatencyMs = latencyMs,
            lastError = error.take(240)
        )
        BalgramConfig.setAiServicesJson(AiServiceProfile.listToJson(services))
    }

    /**
     * Keeps legacy single-service fields synced with the active profile so
     * diagnostics, STT key fallback, and older helpers keep working seamlessly.
     */
    private fun syncLegacyFields(profile: AiServiceProfile) {
        if (!BalgramConfig.isInitialized() || profile.isOnDevice) return
        BalgramConfig.setAiProvider(profile.toAiProvider())
        BalgramConfig.setAiBaseUrl(profile.baseUrl)
        BalgramConfig.setAiApiKey(profile.apiKey)
        BalgramConfig.setAiModel(profile.model)
        val matched = AiServicePreset.matchByBaseUrl(profile.baseUrl)
        val legacyPreset = when (matched) {
            AiServicePreset.GEMINI -> AiPreset.GEMINI
            AiServicePreset.OPENAI -> AiPreset.OPENAI
            AiServicePreset.OPENROUTER -> AiPreset.OPENROUTER
            AiServicePreset.PERPLEXITY -> AiPreset.CUSTOM
            AiServicePreset.OLLAMA_CUSTOM -> AiPreset.OLLAMA
            null -> if (profile.providerType == AiServiceProfile.PROVIDER_GEMINI) AiPreset.GEMINI else AiPreset.CUSTOM
        }
        BalgramConfig.setAiPreset(legacyPreset)
    }

    /**
     * Checks whether a usable system on-device GenAI runtime (Google AICore + Prompt API)
     * is present without bundling any heavy models inside the APK.
     * Returns false cleanly when unavailable so Zero-Clutter hides the row.
     */
    @JvmStatic
    fun isOnDeviceAiRuntimeAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 34) return false
        return try {
            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val hasAiCore = pm.getPackageInfo("com.google.android.aicore", 0) != null
            if (!hasAiCore) return false
            // Only expose the profile when the runtime Prompt API class actually exists
            Class.forName("com.google.mlkit.genai.prompt.Generation")
            true
        } catch (_: Throwable) {
            false
        }
    }
}
