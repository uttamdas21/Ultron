package com.ultron.assistant.domain.action

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.ultron.assistant.data.model.ActionCommand
import com.ultron.assistant.data.model.AppTarget
import com.ultron.assistant.data.model.SettingType

/**
 * Modular handler executing device actions: opening apps, making calls,
 * sending SMS/WhatsApp messages, performing web searches, and toggling system settings.
 */
class DeviceActionHandler(private val context: Context) {

    private val cameraManager by lazy {
        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    }

    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    private var isTorchOn: Boolean = false

    fun execute(command: ActionCommand): Result<String> {
        return try {
            when (command) {
                is ActionCommand.OpenApp -> openApp(command)
                is ActionCommand.CallPhone -> makePhoneCall(command)
                is ActionCommand.SendSms -> sendSms(command)
                is ActionCommand.SendWhatsApp -> sendWhatsApp(command)
                is ActionCommand.WebSearch -> searchWeb(command.query)
                is ActionCommand.ToggleSetting -> toggleSetting(command)
                is ActionCommand.Speak -> Result.success("Speaking: ${command.text}")
                is ActionCommand.None -> Result.success("No action required")
            }
        } catch (e: Exception) {
            Log.e("DeviceActionHandler", "Action execution error: $command", e)
            Result.failure(e)
        }
    }

    /**
     * Opens YouTube, WhatsApp, Facebook, Chrome, Camera, Settings, or custom apps.
     */
    fun openApp(cmd: ActionCommand.OpenApp): Result<String> {
        val targetPackage = when (cmd.appType) {
            AppTarget.YOUTUBE -> "com.google.android.youtube"
            AppTarget.WHATSAPP -> "com.whatsapp"
            AppTarget.FACEBOOK -> "com.facebook.katana"
            AppTarget.CHROME -> "com.android.chrome"
            AppTarget.CAMERA -> {
                val intent = Intent("android.media.action.IMAGE_CAPTURE").apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                return Result.success("Opened Camera")
            }
            AppTarget.SETTINGS -> {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                return Result.success("Opened System Settings")
            }
            AppTarget.CUSTOM -> cmd.packageName
        }

        if (targetPackage != null) {
            val pm = context.packageManager
            val launchIntent = pm.getLaunchIntentForPackage(targetPackage)
            return if (launchIntent != null) {
                launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(launchIntent)
                Result.success("Opened ${cmd.appType.name.lowercase().replaceFirstChar { it.uppercase() }}")
            } else {
                when (cmd.appType) {
                    AppTarget.YOUTUBE -> openUrl("https://www.youtube.com")
                    AppTarget.FACEBOOK -> openUrl("https://www.facebook.com")
                    else -> Result.failure(Exception("Package $targetPackage is not installed"))
                }
            }
        }

        return Result.failure(Exception("Target application could not be resolved"))
    }

    /**
     * Places a direct phone call or opens the system dialer.
     */
    fun makePhoneCall(cmd: ActionCommand.CallPhone): Result<String> {
        val cleanNumber = cmd.phoneNumber.filter { it.isDigit() || it == '+' }
        if (cleanNumber.isBlank()) {
            return Result.failure(Exception("Phone number is empty or invalid"))
        }

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val intent = if (hasPermission) {
            Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleanNumber"))
        } else {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber"))
        }.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        context.startActivity(intent)
        return Result.success("Initiating call to $cleanNumber")
    }

    /**
     * Sends an SMS text message directly or opens the system SMS composer.
     */
    fun sendSms(cmd: ActionCommand.SendSms): Result<String> {
        val cleanNumber = cmd.phoneNumber.filter { it.isDigit() || it == '+' }
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        return if (hasPermission && cleanNumber.isNotBlank()) {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager.sendTextMessage(cleanNumber, null, cmd.message, null, null)
            Result.success("SMS sent to $cleanNumber")
        } else {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$cleanNumber")
                putExtra("sms_body", cmd.message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Result.success("Opened SMS composer for $cleanNumber")
        }
    }

    /**
     * Sends a message via WhatsApp (direct API intent or browser fallback).
     */
    fun sendWhatsApp(cmd: ActionCommand.SendWhatsApp): Result<String> {
        val number = cmd.phoneNumber?.filter { it.isDigit() || it == '+' }
        val url = if (!number.isNullOrBlank()) {
            "https://api.whatsapp.com/send?phone=$number&text=${Uri.encode(cmd.message)}"
        } else {
            "https://api.whatsapp.com/send?text=${Uri.encode(cmd.message)}"
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(url)
            `package` = "com.whatsapp"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        return try {
            context.startActivity(intent)
            Result.success("WhatsApp message dispatched")
        } catch (_: Exception) {
            openUrl(url)
        }
    }

    /**
     * Performs a web search with the query.
     */
    fun searchWeb(query: String): Result<String> {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return try {
            context.startActivity(intent)
            Result.success("Searching web for: $query")
        } catch (_: Exception) {
            openUrl("https://www.google.com/search?q=${Uri.encode(query)}")
        }
    }

    /**
     * Toggles flashlight, volume, or system settings screens.
     */
    fun toggleSetting(cmd: ActionCommand.ToggleSetting): Result<String> {
        return when (cmd.settingType) {
            SettingType.FLASHLIGHT -> toggleFlashlight(cmd.enable)
            SettingType.WIFI -> {
                val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                Result.success("Opened WiFi Settings")
            }
            SettingType.BLUETOOTH -> {
                val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                Result.success("Opened Bluetooth Settings")
            }
            SettingType.VOLUME_UP -> {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                Result.success("Volume increased")
            }
            SettingType.VOLUME_DOWN -> {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                Result.success("Volume decreased")
            }
            SettingType.BATTERY_SAVER -> {
                val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                Result.success("Opened Battery Saver Settings")
            }
        }
    }

    private fun toggleFlashlight(targetState: Boolean?): Result<String> {
        return try {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return Result.failure(Exception("Flashlight hardware not found"))

            val newState = targetState ?: !isTorchOn
            cameraManager.setTorchMode(cameraId, newState)
            isTorchOn = newState
            Result.success("Torch turned ${if (newState) "ON" else "OFF"}")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun openUrl(url: String): Result<String> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return Result.success("Opened $url")
    }
}
