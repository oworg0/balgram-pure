package com.balgram.pure.data.filters

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/**
 * Single post/message filter rule (keyword or safe regex).
 */
data class MessageFilterRule(
    val id: String = UUID.randomUUID().toString(),
    val type: RuleType = RuleType.KEYWORD,
    val pattern: String = "",
    val enabled: Boolean = true
) {
    enum class RuleType {
        KEYWORD,
        REGEX
    }

    @Transient
    private var compiledRegex: Pattern? = null

    @Transient
    private var compileAttempted: Boolean = false

    fun getCompiledPattern(): Pattern? {
        if (type != RuleType.REGEX || pattern.isBlank()) return null
        if (!compileAttempted) {
            compileAttempted = true
            compiledRegex = try {
                Pattern.compile(pattern, Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)
            } catch (_: PatternSyntaxException) {
                null
            } catch (_: Exception) {
                null
            }
        }
        return compiledRegex
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("pattern", pattern)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(obj: JSONObject): MessageFilterRule? {
            val pattern = obj.optString("pattern", "").trim()
            if (pattern.isEmpty()) return null
            val typeStr = obj.optString("type", RuleType.KEYWORD.name)
            val type = try {
                RuleType.valueOf(typeStr)
            } catch (_: Exception) {
                RuleType.KEYWORD
            }
            return MessageFilterRule(
                id = obj.optString("id", UUID.randomUUID().toString()).ifBlank { UUID.randomUUID().toString() },
                type = type,
                pattern = pattern,
                enabled = obj.optBoolean("enabled", true)
            )
        }

        fun listFromJson(raw: String): List<MessageFilterRule> {
            if (raw.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                val out = ArrayList<MessageFilterRule>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    fromJson(obj)?.let { out.add(it) }
                }
                out
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun listToJson(rules: List<MessageFilterRule>): String {
            val arr = JSONArray()
            rules.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }
    }
}
