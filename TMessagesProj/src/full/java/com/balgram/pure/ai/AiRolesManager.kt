package com.balgram.pure.ai

import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Built-in & custom AI roles (system prompts) used by AI Chat and Telegram AI tools.
 */
data class AiRole(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val systemPrompt: String,
    val isBuiltIn: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("description", description)
        put("system_prompt", systemPrompt)
    }

    companion object {
        const val ID_ASSISTANT = "assistant"
        const val ID_SUMMARIZER = "summarizer"
        const val ID_PROOFREADER = "proofreader"

        @JvmStatic
        fun builtInRoles(): List<AiRole> = listOf(
            AiRole(
                id = ID_ASSISTANT,
                name = "Assistant",
                description = BalgramLocale.tr("Универсальный помощник для ответов", "General helpful assistant"),
                systemPrompt = BalgramConfig.DEFAULT_AI_SYSTEM_PROMPT,
                isBuiltIn = true
            ),
            AiRole(
                id = ID_SUMMARIZER,
                name = "Summarizer",
                description = BalgramLocale.tr("Краткие сводки постов и переписок", "Concise summaries of posts & chats"),
                systemPrompt = "Summarize the provided text concisely using clear bullet points in the same language as the input. Highlight only key facts and takeaways.",
                isBuiltIn = true
            ),
            AiRole(
                id = ID_PROOFREADER,
                name = "Proofreader",
                description = BalgramLocale.tr("Исправление ошибок и улучшение стиля", "Fix grammar, spelling & tone"),
                systemPrompt = "Proofread the user's text: fix grammar, spelling, punctuation, and clarity while preserving the original meaning and language. Return only the improved text.",
                isBuiltIn = true
            )
        )

        @JvmStatic
        fun fromJson(obj: JSONObject): AiRole? {
            val id = obj.optString("id", "").trim()
            val name = obj.optString("name", "").trim()
            val prompt = obj.optString("system_prompt", "").trim()
            if (name.isEmpty() || prompt.isEmpty()) return null
            return AiRole(
                id = id.ifEmpty { UUID.randomUUID().toString() },
                name = name,
                description = obj.optString("description", "").trim(),
                systemPrompt = prompt,
                isBuiltIn = false
            )
        }
    }
}

object AiRolesManager {

    @JvmStatic
    fun getCustomRoles(): MutableList<AiRole> {
        if (!BalgramConfig.isInitialized()) return ArrayList()
        val raw = BalgramConfig.getAiRolesJson().trim()
        if (raw.isEmpty()) return ArrayList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<AiRole>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                AiRole.fromJson(obj)?.let { list.add(it) }
            }
            list
        } catch (_: Throwable) {
            ArrayList()
        }
    }

    @JvmStatic
    fun getAllRoles(): List<AiRole> = AiRole.builtInRoles() + getCustomRoles()

    @JvmStatic
    fun getActiveRoleId(): String =
        if (BalgramConfig.isInitialized()) BalgramConfig.getAiActiveRoleId() else AiRole.ID_ASSISTANT

    @JvmStatic
    fun getActiveRole(): AiRole {
        val activeId = getActiveRoleId()
        return getAllRoles().firstOrNull { it.id == activeId } ?: AiRole.builtInRoles().first()
    }

    @JvmStatic
    fun setActiveRole(role: AiRole) {
        if (!BalgramConfig.isInitialized()) return
        BalgramConfig.setAiActiveRoleId(role.id)
        BalgramConfig.setAiSystemPrompt(role.systemPrompt)
    }

    private fun saveCustomRoles(roles: List<AiRole>) {
        val arr = JSONArray()
        roles.filterNot { it.isBuiltIn }.forEach { arr.put(it.toJson()) }
        BalgramConfig.setAiRolesJson(arr.toString())
    }

    @JvmStatic
    fun upsertCustomRole(role: AiRole, makeActive: Boolean = false) {
        val list = getCustomRoles()
        val idx = list.indexOfFirst { it.id == role.id }
        val normalized = role.copy(
            name = role.name.trim(),
            description = role.description.trim(),
            systemPrompt = role.systemPrompt.trim(),
            isBuiltIn = false
        )
        if (idx >= 0) list[idx] = normalized else list.add(normalized)
        saveCustomRoles(list)
        if (makeActive || getActiveRoleId() == normalized.id) {
            setActiveRole(normalized)
        }
    }

    @JvmStatic
    fun deleteCustomRole(id: String) {
        val list = getCustomRoles()
        if (list.removeAll { it.id == id }) {
            saveCustomRoles(list)
            if (getActiveRoleId() == id) {
                setActiveRole(AiRole.builtInRoles().first())
            }
        }
    }
}
