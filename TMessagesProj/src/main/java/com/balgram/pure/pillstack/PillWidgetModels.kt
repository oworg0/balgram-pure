package com.balgram.pure.pillstack

import org.json.JSONArray
import org.json.JSONObject

/**
 * Data models and JSON serialization for Pill Stack interactive search-bar widgets.
 */
enum class PillSourceType(val key: String) {
    NONE("none"),
    HTTP("http");

    companion object {
        @JvmStatic
        fun fromKey(key: String?): PillSourceType =
            values().firstOrNull { it.key == key } ?: NONE
    }
}

enum class PillHttpMethod(val key: String) {
    GET("GET"),
    POST("POST");

    companion object {
        @JvmStatic
        fun fromKey(key: String?): PillHttpMethod =
            if (key.equals("POST", ignoreCase = true)) POST else GET
    }
}

enum class PillTapAction(val key: String) {
    REFRESH("refresh"),
    OPEN_URL("open_url"),
    COPY("copy"),
    EDIT("edit");

    companion object {
        @JvmStatic
        fun fromKey(key: String?): PillTapAction =
            values().firstOrNull { it.key == key } ?: REFRESH
    }
}

enum class PillValueFormat(val key: String) {
    RAW("raw"),
    NUMBER("number"),
    COMPACT("compact"),
    INT("int"),
    CURRENCY_USD("currency_usd"),
    CURRENCY_RUB("currency_rub"),
    PERCENT("percent"),
    TEMP_C("temp_c");

    companion object {
        @JvmStatic
        fun fromKey(key: String?): PillValueFormat =
            values().firstOrNull { it.key == key } ?: RAW
    }
}

enum class PillConditionOp(val key: String, val symbol: String) {
    LT("lt", "<"),
    LTE("lte", "<="),
    GT("gt", ">"),
    GTE("gte", ">="),
    EQ("eq", "="),
    NEQ("neq", "!="),
    CONTAINS("contains", "∋");

    companion object {
        @JvmStatic
        fun fromKey(key: String?): PillConditionOp =
            values().firstOrNull { it.key == key } ?: GT
    }
}

enum class PillPresetKind(val key: String) {
    NONE("none"),
    WEATHER("weather"),
    CRYPTO_GRAM("crypto_gram"),
    CRYPTO_BTC("crypto_btc"),
    FX_USD("fx_usd"),
    GITHUB_STARS("github_stars"),
    SERVER_STATUS("server_status"),
    WALLET_BALANCE("wallet_balance"),
    MEMORY("memory"),
    PROXY("proxy"),
    COUNTDOWN("countdown");

    companion object {
        @JvmStatic
        fun fromKey(key: String?): PillPresetKind =
            values().firstOrNull { it.key == key } ?: NONE
    }
}

data class PillExtractor(
    val name: String,
    val jsonPath: String,
    val format: PillValueFormat = PillValueFormat.RAW,
    val scale: Double = 1.0
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("path", jsonPath)
        put("format", format.key)
        if (scale != 1.0) put("scale", scale)
    }

    companion object {
        fun fromJson(obj: JSONObject): PillExtractor = PillExtractor(
            name = obj.optString("name", "").trim(),
            jsonPath = obj.optString("path", "").trim(),
            format = PillValueFormat.fromKey(obj.optString("format", PillValueFormat.RAW.key)),
            scale = obj.optDouble("scale", 1.0).let { if (it.isNaN() || it.isInfinite() || it == 0.0) 1.0 else it }
        )
    }
}

data class PillCondition(
    val field: String,
    val op: PillConditionOp,
    val value: String,
    val colorArgb: Int = 0,
    val iconKey: String = "",
    val overrideText: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("field", field)
        put("op", op.key)
        put("value", value)
        put("color", colorArgb)
        put("icon", iconKey)
        put("text", overrideText)
    }

    companion object {
        fun fromJson(obj: JSONObject): PillCondition = PillCondition(
            field = obj.optString("field", "status_code").trim(),
            op = PillConditionOp.fromKey(obj.optString("op", PillConditionOp.GT.key)),
            value = obj.optString("value", ""),
            colorArgb = obj.optInt("color", 0),
            iconKey = obj.optString("icon", ""),
            overrideText = obj.optString("text", "")
        )
    }
}

data class PillWidget(
    val id: String,
    val name: String,
    val nameEn: String = "",
    val iconKey: String = "chart",
    val colorArgb: Int = 0,
    val sourceType: PillSourceType = PillSourceType.NONE,
    val url: String = "",
    val method: PillHttpMethod = PillHttpMethod.GET,
    val headers: Map<String, String> = emptyMap(),
    val body: String = "",
    val secrets: Map<String, String> = emptyMap(),
    val refreshIntervalSec: Int = 300,
    val template: String = "",
    val extractors: List<PillExtractor> = emptyList(),
    val conditions: List<PillCondition> = emptyList(),
    val tapAction: PillTapAction = PillTapAction.REFRESH,
    val actionUrl: String = "",
    val countdownTargetMs: Long = 0L,
    val presetKind: PillPresetKind = PillPresetKind.NONE,
    val active: Boolean = false
) {
    fun displayName(isRussian: Boolean): String {
        return if (!isRussian && nameEn.isNotBlank()) nameEn else name
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        if (nameEn.isNotBlank()) put("name_en", nameEn)
        put("icon", iconKey)
        put("color", colorArgb)
        put("source", sourceType.key)
        put("url", url)
        put("method", method.key)
        put("headers", JSONObject().apply {
            headers.forEach { (k, v) -> put(k, v) }
        })
        if (body.isNotEmpty()) put("body", body)
        put("secrets", JSONObject().apply {
            secrets.forEach { (k, v) -> put(k, v) }
        })
        put("interval_sec", refreshIntervalSec)
        put("template", template)
        put("extractors", JSONArray().apply {
            extractors.forEach { put(it.toJson()) }
        })
        put("conditions", JSONArray().apply {
            conditions.forEach { put(it.toJson()) }
        })
        put("tap_action", tapAction.key)
        if (actionUrl.isNotEmpty()) put("action_url", actionUrl)
        if (countdownTargetMs > 0L) put("countdown_target", countdownTargetMs)
        put("preset", presetKind.key)
        put("active", active)
    }

    companion object {
        fun fromJson(obj: JSONObject): PillWidget {
            val headersMap = LinkedHashMap<String, String>()
            obj.optJSONObject("headers")?.let { hObj ->
                val keys = hObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    headersMap[k] = hObj.optString(k, "")
                }
            }
            val secretsMap = LinkedHashMap<String, String>()
            obj.optJSONObject("secrets")?.let { sObj ->
                val keys = sObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    secretsMap[k] = sObj.optString(k, "")
                }
            }
            val extList = ArrayList<PillExtractor>()
            obj.optJSONArray("extractors")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let {
                        val e = PillExtractor.fromJson(it)
                        if (e.name.isNotEmpty() && e.jsonPath.isNotEmpty()) extList.add(e)
                    }
                }
            }
            val condList = ArrayList<PillCondition>()
            obj.optJSONArray("conditions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { condList.add(PillCondition.fromJson(it)) }
                }
            }
            return PillWidget(
                id = obj.optString("id", "").ifBlank { "w_${System.nanoTime()}" },
                name = obj.optString("name", ""),
                nameEn = obj.optString("name_en", ""),
                iconKey = obj.optString("icon", "chart").ifBlank { "chart" },
                colorArgb = obj.optInt("color", 0),
                sourceType = PillSourceType.fromKey(obj.optString("source", PillSourceType.NONE.key)),
                url = obj.optString("url", ""),
                method = PillHttpMethod.fromKey(obj.optString("method", "GET")),
                headers = headersMap,
                body = obj.optString("body", ""),
                secrets = secretsMap,
                refreshIntervalSec = obj.optInt("interval_sec", 300).coerceAtLeast(0),
                template = obj.optString("template", ""),
                extractors = extList,
                conditions = condList,
                tapAction = PillTapAction.fromKey(obj.optString("tap_action", PillTapAction.REFRESH.key)),
                actionUrl = obj.optString("action_url", ""),
                countdownTargetMs = obj.optLong("countdown_target", 0L),
                presetKind = PillPresetKind.fromKey(obj.optString("preset", PillPresetKind.NONE.key)),
                active = obj.optBoolean("active", false)
            )
        }
    }
}

data class PillRuntimeState(
    val text: String = "—",
    val colorArgb: Int = 0,
    val iconKey: String = "",
    val statusCode: Int = 0,
    val latencyMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val rawBody: String = "",
    val error: String = "",
    val isLoading: Boolean = false,
    val values: Map<String, String> = emptyMap()
) {
    fun toCacheJson(): JSONObject = JSONObject().apply {
        put("text", text)
        put("status_code", statusCode)
        put("latency_ms", latencyMs)
        put("updated_at_ms", updatedAtMs)
        put("raw_body", rawBody.take(16384))
        put("values", JSONObject().apply {
            values.forEach { (k, v) -> put(k, v) }
        })
    }

    companion object {
        fun fromCacheJson(obj: JSONObject): PillRuntimeState {
            val map = LinkedHashMap<String, String>()
            obj.optJSONObject("values")?.let { vObj ->
                val keys = vObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = vObj.optString(k, "")
                }
            }
            return PillRuntimeState(
                text = obj.optString("text", "—").ifBlank { "—" },
                statusCode = obj.optInt("status_code", 0),
                latencyMs = obj.optLong("latency_ms", 0L),
                updatedAtMs = obj.optLong("updated_at_ms", 0L),
                rawBody = obj.optString("raw_body", ""),
                values = map
            )
        }
    }
}
