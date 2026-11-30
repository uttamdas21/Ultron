package com.ultron.assistant.data.model

import kotlinx.serialization.Serializable

/**
 * Structured device action commands parsed from user intent or LLM response.
 */
@Serializable
sealed class ActionCommand {

    @Serializable
    data class OpenApp(
        val appType: AppTarget,
        val packageName: String? = null
    ) : ActionCommand()

    @Serializable
    data class CallPhone(
        val phoneNumber: String,
        val contactName: String? = null
    ) : ActionCommand()

    @Serializable
    data class SendSms(
        val phoneNumber: String,
        val message: String
    ) : ActionCommand()

    @Serializable
    data class SendWhatsApp(
        val phoneNumber: String?,
        val message: String
    ) : ActionCommand()

    @Serializable
    data class ToggleSetting(
        val settingType: SettingType,
        val enable: Boolean? = null
    ) : ActionCommand()

    @Serializable
    data class WebSearch(
        val query: String
    ) : ActionCommand()

    @Serializable
    data class Speak(
        val text: String
    ) : ActionCommand()

    @Serializable
    data class None(
        val reason: String = ""
    ) : ActionCommand()
}

@Serializable
enum class AppTarget {
    YOUTUBE,
    WHATSAPP,
    FACEBOOK,
    CHROME,
    CAMERA,
    SETTINGS,
    CUSTOM
}

@Serializable
enum class SettingType {
    FLASHLIGHT,
    WIFI,
    BLUETOOTH,
    VOLUME_UP,
    VOLUME_DOWN,
    BATTERY_SAVER
}
