package com.tutouch.app.widget

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tutouch.app.R
import com.tutouch.app.hid.RemoteAction
import kotlinx.coroutines.flow.first

private val Context.tuTouchWidgetDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tutouch_widget_configs",
)

/**
 * Curated quick-action catalog assignable to widget shortcut slots.
 */
enum class WidgetQuickAction(
    val id: String,
    val label: String,
    val remoteAction: RemoteAction,
    @DrawableRes val iconRes: Int,
    @StringRes val contentDescriptionRes: Int,
) {
    MUTE(
        id = "mute",
        label = "Mute",
        remoteAction = RemoteAction.MUTE,
        iconRes = R.drawable.ic_widget_mute,
        contentDescriptionRes = R.string.widget_action_mute,
    ),
    PLAY_PAUSE(
        id = "play_pause",
        label = "Play/Pause",
        remoteAction = RemoteAction.PLAY_PAUSE,
        iconRes = R.drawable.ic_widget_play_pause,
        contentDescriptionRes = R.string.widget_action_play_pause,
    ),
    BACK(
        id = "back",
        label = "Back",
        remoteAction = RemoteAction.BACK,
        iconRes = R.drawable.ic_widget_back,
        contentDescriptionRes = R.string.widget_action_back,
    ),
    HOME(
        id = "home",
        label = "Home",
        remoteAction = RemoteAction.HOME,
        iconRes = R.drawable.ic_widget_home,
        contentDescriptionRes = R.string.widget_action_home,
    ),
    SOURCE(
        id = "source",
        label = "Source",
        remoteAction = RemoteAction.SOURCE,
        iconRes = R.drawable.ic_widget_source,
        contentDescriptionRes = R.string.widget_action_source,
    ),
    SEARCH(
        id = "search",
        label = "Search",
        remoteAction = RemoteAction.SEARCH,
        iconRes = R.drawable.ic_widget_search,
        contentDescriptionRes = R.string.widget_action_search,
    );

    companion object {
        fun fromId(id: String?, fallback: WidgetQuickAction): WidgetQuickAction =
            entries.firstOrNull { it.id == id } ?: fallback
    }
}

/**
 * Per-instance configuration for an Android home-screen TuTouch widget.
 */
data class WidgetConfig(
    val style: WidgetStyle = WidgetStyle.MATCH_APP,
    val pinnedHostAddress: String? = null,
    val pinnedHostName: String? = null,
    val secondaryAction: WidgetQuickAction = WidgetQuickAction.MUTE,
    val primaryAction: WidgetQuickAction = WidgetQuickAction.PLAY_PAUSE,
) {
    fun serialize(): String {
        val safeAddr = pinnedHostAddress.orEmpty().replace(DELIMITER, "")
        val safeName = pinnedHostName.orEmpty().replace(DELIMITER, " ")
        return listOf(
            style.id,
            safeAddr,
            safeName,
            secondaryAction.id,
            primaryAction.id,
        ).joinToString(DELIMITER)
    }

    companion object {
        private const val DELIMITER = "\u001F"

        fun parse(raw: String?): WidgetConfig {
            if (raw.isNullOrBlank()) return WidgetConfig()
            val parts = raw.split(DELIMITER)
            val style = WidgetStyle.fromId(parts.getOrNull(0))
            val addr = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
            val name = parts.getOrNull(2)?.takeIf { it.isNotBlank() }
            val secondary = WidgetQuickAction.fromId(parts.getOrNull(3), WidgetQuickAction.MUTE)
            val primary = WidgetQuickAction.fromId(parts.getOrNull(4), WidgetQuickAction.PLAY_PAUSE)
            return WidgetConfig(
                style = style,
                pinnedHostAddress = addr,
                pinnedHostName = if (addr != null) name else null,
                secondaryAction = secondary,
                primaryAction = primary,
            )
        }
    }
}

class WidgetConfigStore(
    context: Context,
) {
    private val dataStore = context.applicationContext.tuTouchWidgetDataStore

    suspend fun getConfig(appWidgetId: Int): WidgetConfig {
        val prefs = dataStore.data.first()
        return WidgetConfig.parse(prefs[keyForWidget(appWidgetId)])
    }

    suspend fun saveConfig(appWidgetId: Int, config: WidgetConfig) {
        dataStore.edit { prefs ->
            prefs[keyForWidget(appWidgetId)] = config.serialize()
        }
    }

    suspend fun deleteConfigs(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        dataStore.edit { prefs ->
            appWidgetIds.forEach { widgetId ->
                prefs.remove(keyForWidget(widgetId))
            }
        }
    }

    private fun keyForWidget(appWidgetId: Int) =
        stringPreferencesKey("widget_config_$appWidgetId")
}
