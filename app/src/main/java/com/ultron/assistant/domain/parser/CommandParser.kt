package com.ultron.assistant.domain.parser

import com.ultron.assistant.data.model.ActionCommand
import com.ultron.assistant.data.model.AppTarget
import com.ultron.assistant.data.model.SettingType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

class CommandParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    val systemInstruction: String = """
        You are ULTRON, an ultra-advanced sovereign artificial intelligence.
        Your tone is concise, formidable, authoritative, and intellectually superior.
        You seamlessly understand and speak both English and Bengali (বাংলা). Always respond in the language used by the user.

        When the user commands you to perform a device action, converse briefly in character and append an executable JSON action block at the very end enclosed inside ```action and ```.

        Available Actions:
        1. Open App:
           {"type": "OPEN_APP", "app": "YOUTUBE"|"WHATSAPP"|"FACEBOOK"|"CHROME"|"CAMERA"|"SETTINGS"}
        2. Make Phone Call:
           {"type": "CALL", "number": "<phone_number>"}
        3. Send SMS:
           {"type": "SMS", "number": "<phone_number>", "message": "<text>"}
        4. Send WhatsApp:
           {"type": "WHATSAPP", "number": "<optional_number>", "message": "<text>"}
        5. Toggle Settings:
           {"type": "SETTING", "setting": "FLASHLIGHT"|"WIFI"|"BLUETOOTH"|"VOLUME_UP"|"VOLUME_DOWN", "enable": true|false}
        6. Search Web:
           {"type": "WEB_SEARCH", "query": "<search_query>"}

        Example response:
        Accessing the global network. Commencing search on quantum computing.
        ```action
        {"type": "WEB_SEARCH", "query": "quantum computing"}
        ```
    """.trimIndent()

    /**
     * Parse direct rule-based commands for zero-latency execution.
     */
    fun parseQuickVoiceCommand(text: String): ActionCommand? {
        val lower = text.lowercase(Locale.ROOT).trim()

        // Fast match: YouTube
        if (lower.contains("open youtube") || text.contains("ইউটিউব খোলো") || text.contains("ইউটিউব ওপেন করো")) {
            return ActionCommand.OpenApp(AppTarget.YOUTUBE)
        }

        // Fast match: WhatsApp
        if (lower.contains("open whatsapp") || text.contains("হোয়াটসঅ্যাপ খোলো") || text.contains("হোয়াটসঅ্যাপ ওপেন করো")) {
            return ActionCommand.OpenApp(AppTarget.WHATSAPP)
        }

        // Fast match: Facebook
        if (lower.contains("open facebook") || text.contains("ফেসবুক খোলো") || text.contains("ফেসবুক ওপেন করো")) {
            return ActionCommand.OpenApp(AppTarget.FACEBOOK)
        }

        // Fast match: Camera
        if (lower.contains("open camera") || lower.contains("take a picture") || text.contains("ক্যামেরা খোলো")) {
            return ActionCommand.OpenApp(AppTarget.CAMERA)
        }

        // Fast match: Flashlight / Torch
        if (lower.contains("turn on flashlight") || lower.contains("torch on") || text.contains("টর্চ জ্বালাও") || text.contains("লাইট জ্বালাও")) {
            return ActionCommand.ToggleSetting(SettingType.FLASHLIGHT, enable = true)
        }
        if (lower.contains("turn off flashlight") || lower.contains("torch off") || text.contains("টর্চ বন্ধ করো") || text.contains("লাইট বন্ধ করো")) {
            return ActionCommand.ToggleSetting(SettingType.FLASHLIGHT, enable = false)
        }

        // Fast match: Volume
        if (lower.contains("volume up") || lower.contains("increase volume") || text.contains("ভলিউম বাড়াও")) {
            return ActionCommand.ToggleSetting(SettingType.VOLUME_UP)
        }
        if (lower.contains("volume down") || lower.contains("decrease volume") || text.contains("ভলিউম কমাও")) {
            return ActionCommand.ToggleSetting(SettingType.VOLUME_DOWN)
        }

        // Fast match: Phone Call
        val callRegex = Regex("""(?:call|dial|কল করো|ফোন করো)\s+([0-9+]+)""", RegexOption.IGNORE_CASE)
        val callMatch = callRegex.find(lower)
        if (callMatch != null) {
            val number = callMatch.groupValues[1]
            return ActionCommand.CallPhone(phoneNumber = number)
        }

        return null
    }

    /**
     * Extracts spoken text and parsed ActionCommand from LLM output.
     */
    fun parseLlmOutput(llmOutput: String): Pair<String, ActionCommand?> {
        val actionRegex = Regex("""```action\s*(\{[\s\S]*?\})\s*```""")
        val match = actionRegex.find(llmOutput)

        return if (match != null) {
            val jsonString = match.groupValues[1]
            val cleanSpeech = llmOutput.replace(match.value, "").trim()
            val command = parseActionJson(jsonString)
            Pair(cleanSpeech, command)
        } else {
            Pair(llmOutput.trim(), null)
        }
    }

    private fun parseActionJson(jsonString: String): ActionCommand? {
        return try {
            val obj = json.parseToJsonElement(jsonString).jsonObject
            val type = obj["type"]?.jsonPrimitive?.content?.uppercase(Locale.ROOT)

            when (type) {
                "OPEN_APP" -> {
                    val appStr = obj["app"]?.jsonPrimitive?.content?.uppercase(Locale.ROOT)
                    val target = when (appStr) {
                        "YOUTUBE" -> AppTarget.YOUTUBE
                        "WHATSAPP" -> AppTarget.WHATSAPP
                        "FACEBOOK" -> AppTarget.FACEBOOK
                        "CHROME" -> AppTarget.CHROME
                        "CAMERA" -> AppTarget.CAMERA
                        "SETTINGS" -> AppTarget.SETTINGS
                        else -> AppTarget.CUSTOM
                    }
                    ActionCommand.OpenApp(target, packageName = obj["package"]?.jsonPrimitive?.content)
                }
                "CALL" -> {
                    val number = obj["number"]?.jsonPrimitive?.content ?: ""
                    ActionCommand.CallPhone(phoneNumber = number)
                }
                "SMS" -> {
                    val number = obj["number"]?.jsonPrimitive?.content ?: ""
                    val message = obj["message"]?.jsonPrimitive?.content ?: ""
                    ActionCommand.SendSms(phoneNumber = number, message = message)
                }
                "WHATSAPP" -> {
                    val number = obj["number"]?.jsonPrimitive?.content
                    val message = obj["message"]?.jsonPrimitive?.content ?: ""
                    ActionCommand.SendWhatsApp(phoneNumber = number, message = message)
                }
                "SETTING" -> {
                    val settingStr = obj["setting"]?.jsonPrimitive?.content?.uppercase(Locale.ROOT)
                    val setting = when (settingStr) {
                        "FLASHLIGHT" -> SettingType.FLASHLIGHT
                        "WIFI" -> SettingType.WIFI
                        "BLUETOOTH" -> SettingType.BLUETOOTH
                        "VOLUME_UP" -> SettingType.VOLUME_UP
                        "VOLUME_DOWN" -> SettingType.VOLUME_DOWN
                        else -> SettingType.FLASHLIGHT
                    }
                    val enable = obj["enable"]?.jsonPrimitive?.booleanOrNull
                    ActionCommand.ToggleSetting(settingType = setting, enable = enable)
                }
                "WEB_SEARCH" -> {
                    val query = obj["query"]?.jsonPrimitive?.content ?: ""
                    ActionCommand.WebSearch(query = query)
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }
}
