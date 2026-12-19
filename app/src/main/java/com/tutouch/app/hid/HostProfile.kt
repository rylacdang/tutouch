package com.tutouch.app.hid

sealed interface HidCommand {
    data class KeyboardKey(
        val keyCode: Int,
        val modifiers: Int = HidConstants.MOD_NONE,
    ) : HidCommand

    data class ConsumerKey(
        val usageId: Int,
    ) : HidCommand
}

enum class RemoteAction {
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    OK,
    BACK,
    HOME,
    SOURCE,
    MENU,
    VOLUME_UP,
    VOLUME_DOWN,
    MUTE,
    PLAY_PAUSE,
    MEDIA_NEXT,
    MEDIA_PREV,
    APP_SWITCH,
    POWER,
    SEARCH,
}

enum class HostProfile(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val subtitle: String,
) {
    UNIVERSAL(
        id = "universal",
        displayName = "Universal HID",
        shortLabel = "Universal",
        subtitle = "Android TV, Google TV, Fire TV, Tablets",
    ),
    SAMSUNG_TIZEN(
        id = "samsung_tizen",
        displayName = "Samsung Tizen TV",
        shortLabel = "Samsung TV",
        subtitle = "Samsung Smart TVs (Esc Back, F5 Home, F6 Source, F8-F10 Vol)",
    ),
    LG_WEBOS(
        id = "lg_webos",
        displayName = "LG webOS TV",
        shortLabel = "LG webOS",
        subtitle = "LG Smart TVs (Esc Back, Consumer Home & Media)",
    ),
    DESKTOP(
        id = "desktop",
        displayName = "Desktop / PC",
        shortLabel = "Desktop",
        subtitle = "Windows, macOS, Linux (Super Home, Alt+Tab)",
    );

    fun mapAction(action: RemoteAction): HidCommand = when (action) {
        RemoteAction.DPAD_UP -> HidCommand.KeyboardKey(HidConstants.KEY_UP_ARROW)
        RemoteAction.DPAD_DOWN -> HidCommand.KeyboardKey(HidConstants.KEY_DOWN_ARROW)
        RemoteAction.DPAD_LEFT -> HidCommand.KeyboardKey(HidConstants.KEY_LEFT_ARROW)
        RemoteAction.DPAD_RIGHT -> HidCommand.KeyboardKey(HidConstants.KEY_RIGHT_ARROW)
        RemoteAction.OK -> HidCommand.KeyboardKey(HidConstants.KEY_ENTER)

        RemoteAction.BACK -> when (this) {
            UNIVERSAL -> HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_BACK)
            SAMSUNG_TIZEN, LG_WEBOS, DESKTOP -> HidCommand.KeyboardKey(HidConstants.KEY_ESCAPE)
        }

        RemoteAction.HOME -> when (this) {
            UNIVERSAL, LG_WEBOS -> HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_HOME)
            SAMSUNG_TIZEN -> HidCommand.KeyboardKey(HidConstants.KEY_F5)
            DESKTOP -> HidCommand.KeyboardKey(HidConstants.KEY_NONE, HidConstants.MOD_LEFT_GUI)
        }

        RemoteAction.SOURCE -> when (this) {
            SAMSUNG_TIZEN -> HidCommand.KeyboardKey(HidConstants.KEY_F6)
            DESKTOP -> HidCommand.KeyboardKey(HidConstants.KEY_TAB, HidConstants.MOD_LEFT_ALT)
            UNIVERSAL, LG_WEBOS -> HidCommand.ConsumerKey(HidConstants.CONSUMER_MENU)
        }

        RemoteAction.MENU -> when (this) {
            SAMSUNG_TIZEN -> HidCommand.ConsumerKey(HidConstants.CONSUMER_MENU)
            UNIVERSAL, LG_WEBOS, DESKTOP -> HidCommand.KeyboardKey(HidConstants.KEY_MENU)
        }

        RemoteAction.VOLUME_UP -> when (this) {
            SAMSUNG_TIZEN -> HidCommand.KeyboardKey(HidConstants.KEY_F10)
            UNIVERSAL, LG_WEBOS, DESKTOP -> HidCommand.ConsumerKey(HidConstants.CONSUMER_VOLUME_UP)
        }

        RemoteAction.VOLUME_DOWN -> when (this) {
            SAMSUNG_TIZEN -> HidCommand.KeyboardKey(HidConstants.KEY_F9)
            UNIVERSAL, LG_WEBOS, DESKTOP -> HidCommand.ConsumerKey(HidConstants.CONSUMER_VOLUME_DOWN)
        }

        RemoteAction.MUTE -> when (this) {
            SAMSUNG_TIZEN -> HidCommand.KeyboardKey(HidConstants.KEY_F8)
            UNIVERSAL, LG_WEBOS, DESKTOP -> HidCommand.ConsumerKey(HidConstants.CONSUMER_MUTE)
        }
        RemoteAction.PLAY_PAUSE -> when (this) {
            SAMSUNG_TIZEN -> HidCommand.KeyboardKey(HidConstants.KEY_SPACE)
            UNIVERSAL, LG_WEBOS, DESKTOP -> HidCommand.ConsumerKey(HidConstants.CONSUMER_PLAY_PAUSE)
        }
        RemoteAction.MEDIA_NEXT -> when (this) {
            SAMSUNG_TIZEN -> HidCommand.KeyboardKey(HidConstants.KEY_RIGHT_ARROW)
            UNIVERSAL, LG_WEBOS, DESKTOP -> HidCommand.ConsumerKey(HidConstants.CONSUMER_SCAN_NEXT)
        }
        RemoteAction.MEDIA_PREV -> when (this) {
            SAMSUNG_TIZEN -> HidCommand.KeyboardKey(HidConstants.KEY_LEFT_ARROW)
            UNIVERSAL, LG_WEBOS, DESKTOP -> HidCommand.ConsumerKey(HidConstants.CONSUMER_SCAN_PREV)
        }

        RemoteAction.APP_SWITCH -> when (this) {
            SAMSUNG_TIZEN -> HidCommand.KeyboardKey(HidConstants.KEY_F5)
            LG_WEBOS -> HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_HOME)
            UNIVERSAL, DESKTOP -> HidCommand.KeyboardKey(HidConstants.KEY_TAB, HidConstants.MOD_LEFT_ALT)
        }

        RemoteAction.POWER -> HidCommand.ConsumerKey(HidConstants.CONSUMER_POWER)

        RemoteAction.SEARCH -> when (this) {
            DESKTOP -> HidCommand.KeyboardKey(HidConstants.KEY_A + ('f' - 'a'), HidConstants.MOD_LEFT_CTRL)
            UNIVERSAL, SAMSUNG_TIZEN, LG_WEBOS -> HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_SEARCH)
        }
    }

    companion object {
        fun fromId(id: String?): HostProfile? = entries.firstOrNull { it.id == id }

        fun detectFromDeviceName(deviceName: String?): HostProfile {
            val normalized = deviceName?.trim()?.lowercase().orEmpty()
            if (normalized.isEmpty()) return UNIVERSAL

            return when {
                normalized.contains("samsung") ||
                    normalized.contains("tizen") ||
                    normalized.contains("qled") ||
                    normalized.contains("crystal uhd") ||
                    normalized.contains("au7000") ||
                    normalized.contains("the frame") -> SAMSUNG_TIZEN

                normalized.contains("webos") ||
                    normalized.startsWith("lg ") ||
                    normalized.contains("[lg]") ||
                    (normalized.contains("lg") && normalized.contains("tv")) -> LG_WEBOS

                normalized.contains("windows") ||
                    normalized.contains("desktop") ||
                    normalized.contains("laptop") ||
                    normalized.contains("macbook") ||
                    normalized.contains("imac") ||
                    normalized.contains("mac mini") ||
                    normalized.contains("linux") ||
                    normalized.contains("ubuntu") ||
                    normalized.contains("thinkpad") ||
                    normalized.contains("dell") ||
                    normalized.contains("lenovo") ||
                    normalized.contains("asus") ||
                    normalized.contains("surface") -> DESKTOP

                else -> UNIVERSAL
            }
        }
    }
}
