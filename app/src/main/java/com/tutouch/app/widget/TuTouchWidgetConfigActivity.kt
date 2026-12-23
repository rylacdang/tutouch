package com.tutouch.app.widget

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tutouch.app.R
import com.tutouch.app.bluetooth.BondedHost
import com.tutouch.app.data.AppThemeMode
import com.tutouch.app.data.SettingsRepository
import com.tutouch.app.ui.components.SkeuoActionButton
import com.tutouch.app.ui.theme.TuTouchTheme
import com.tutouch.app.ui.theme.TuTouchTokens
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Per-widget configuration & reconfiguration activity showing a live preview across
 * 4x1 / 4x2 / 4x4 sizes, style selector, pinned target host picker, and quick-action slots.
 */
class TuTouchWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Default to CANCELED so pressing Back aborts placing a new widget cleanly
        setResult(Activity.RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val bondedHosts = readBondedHostsSafely()
        applySystemBarTheme(isLight = false)

        setContent {
            val scope = rememberCoroutineScope()
            var appThemeMode by remember { mutableStateOf(AppThemeMode.DARK) }
            var lastHostName by remember { mutableStateOf<String?>(null) }
            var hostNicknames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
            var config by remember { mutableStateOf(WidgetConfig()) }
            var isLoaded by remember { mutableStateOf(false) }

            LaunchedEffect(appWidgetId) {
                val appContext = applicationContext
                val settings = runCatching {
                    SettingsRepository(appContext).settingsFlow.first()
                }.getOrNull()
                if (settings != null) {
                    appThemeMode = settings.themeMode
                    lastHostName = settings.resolveLastHostDisplayName()
                    hostNicknames = settings.hostNicknames
                }
                config = runCatching {
                    WidgetConfigStore(appContext).getConfig(appWidgetId)
                }.getOrDefault(WidgetConfig())
                isLoaded = true
            }

            val isLight = appThemeMode == AppThemeMode.LIGHT
            val appliedLight = remember { mutableStateOf<Boolean?>(null) }
            SideEffect {
                if (appliedLight.value != isLight) {
                    appliedLight.value = isLight
                    applySystemBarTheme(isLight)
                }
            }

            TuTouchTheme(themeMode = appThemeMode) {
                WidgetConfigScreen(
                    config = config,
                    appThemeMode = appThemeMode,
                    bondedHosts = bondedHosts,
                    hostNicknames = hostNicknames,
                    fallbackHostName = lastHostName ?: "Living Room TV",
                    isSaveEnabled = isLoaded,
                    onConfigChange = { config = it },
                    onSave = {
                        scope.launch {
                            WidgetConfigStore(applicationContext).saveConfig(appWidgetId, config)
                            TuTouchWidgetProvider.updateWidgetNow(applicationContext, appWidgetId)
                            val resultValue = Intent().putExtra(
                                AppWidgetManager.EXTRA_APPWIDGET_ID,
                                appWidgetId,
                            )
                            setResult(Activity.RESULT_OK, resultValue)
                            finish()
                        }
                    },
                    onCancel = { finish() },
                )
            }
        }
    }

    private fun readBondedHostsSafely(): List<BondedHost> {
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return emptyList()

        return runCatching {
            val adapter = getSystemService(BluetoothManager::class.java)?.adapter
            @Suppress("MissingPermission")
            adapter?.bondedDevices.orEmpty()
                .mapNotNull { device ->
                    val address = device.address ?: return@mapNotNull null
                    val name = device.name?.takeIf { it.isNotBlank() } ?: address
                    BondedHost(name = name, address = address)
                }
                .sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    private fun applySystemBarTheme(isLight: Boolean) {
        if (isLight) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(
                    AndroidColor.TRANSPARENT,
                    AndroidColor.TRANSPARENT,
                ),
                navigationBarStyle = SystemBarStyle.light(
                    AndroidColor.TRANSPARENT,
                    AndroidColor.TRANSPARENT,
                ),
            )
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigScreen(
    config: WidgetConfig,
    appThemeMode: AppThemeMode,
    bondedHosts: List<BondedHost>,
    hostNicknames: Map<String, String>,
    fallbackHostName: String,
    isSaveEnabled: Boolean,
    onConfigChange: (WidgetConfig) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    val hw = TuTouchTokens.colors
    var previewTier by remember { mutableStateOf(WidgetSizeTier.STANDARD_4X2) }
    val previewHostName = config.pinnedHostAddress?.let { addr ->
        hostNicknames[addr.uppercase()]?.takeIf { it.isNotBlank() }
    } ?: config.pinnedHostName ?: fallbackHostName

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Customize Widget",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onCancel) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Cancel widget setup",
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding(),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    SkeuoActionButton(
                        contentDescriptionText = "Save widget",
                        shape = RoundedCornerShape(999.dp),
                        topColor = hw.vermilionTop,
                        bottomColor = hw.vermilionBottom,
                        rimColor = hw.vermilionRim,
                        borderBottomColor = hw.vermilionBottom,
                        shadowElevation = 5.dp,
                        enabled = isSaveEnabled,
                        onClick = onSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text(
                            text = "Save Widget",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live Wallpaper Preview Swatch + Size Switcher (4x1 / 4x2 / 4x4)
            WidgetLivePreviewCard(
                config = config,
                appThemeMode = appThemeMode,
                previewHostName = previewHostName,
                previewTier = previewTier,
                onPreviewTierChange = { previewTier = it },
            )

            // 1. Style Picker
            ConfigSectionCard(
                title = "Widget Style",
                subtitle = "Match TuTouch's Dark / White theme or pick a dedicated finish.",
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WidgetStyle.entries.forEach { style ->
                        SelectablePillChip(
                            label = style.label,
                            isSelected = config.style == style,
                            onClick = { onConfigChange(config.copy(style = style)) },
                        )
                    }
                }
            }

            // 2. Target Device Picker (Auto or Pinned Host)
            ConfigSectionCard(
                title = "Target Device",
                subtitle = "Follow your last connected host or pin this widget to a specific TV or PC.",
            ) {
                HostOptionRow(
                    title = "Auto (Last connected device)",
                    subtitle = "Automatically follows whichever host you connected to last",
                    isSelected = config.pinnedHostAddress == null,
                    onClick = {
                        onConfigChange(config.copy(pinnedHostAddress = null, pinnedHostName = null))
                    },
                )
                bondedHosts.forEach { host ->
                    val displayName = hostNicknames[host.address.uppercase()]?.takeIf { it.isNotBlank() }
                        ?: host.name
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    HostOptionRow(
                        title = displayName,
                        subtitle = if (displayName != host.name) "${host.name} · ${host.address}" else host.address,
                        isSelected = config.pinnedHostAddress.equals(host.address, ignoreCase = true),
                        onClick = {
                            onConfigChange(
                                config.copy(
                                    pinnedHostAddress = host.address,
                                    pinnedHostName = displayName,
                                ),
                            )
                        },
                    )
                }
                if (bondedHosts.isEmpty()) {
                    Text(
                        text = "Pair a TV or PC in Bluetooth settings to pin individual devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            // 3. Customizable Quick Buttons
            ConfigSectionCard(
                title = "Quick Buttons",
                subtitle = "Choose what the quick-action keys trigger across widget sizes.",
            ) {
                Text(
                    text = "Secondary button",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WidgetQuickAction.entries.forEach { action ->
                        SelectablePillChip(
                            label = action.label,
                            isSelected = config.secondaryAction == action,
                            onClick = { onConfigChange(config.copy(secondaryAction = action)) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Primary button (Signal Vermilion)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WidgetQuickAction.entries.forEach { action ->
                        SelectablePillChip(
                            label = action.label,
                            isSelected = config.primaryAction == action,
                            onClick = { onConfigChange(config.copy(primaryAction = action)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetLivePreviewCard(
    config: WidgetConfig,
    appThemeMode: AppThemeMode,
    previewHostName: String,
    previewTier: WidgetSizeTier,
    onPreviewTierChange: (WidgetSizeTier) -> Unit,
) {
    val palette = remember(config.style, appThemeMode) {
        WidgetPalette.resolve(config.style, appThemeMode)
    }
    val effectiveStyle = if (config.style == WidgetStyle.MATCH_APP) {
        if (appThemeMode == AppThemeMode.LIGHT) WidgetStyle.LIGHT else WidgetStyle.DARK
    } else {
        config.style
    }

    val widgetBgBrush = when (effectiveStyle) {
        WidgetStyle.LIGHT -> Brush.verticalGradient(listOf(Color(0xFFF8F5F0), Color(0xFFEAE4DB)))
        WidgetStyle.GLASS_DARK -> Brush.verticalGradient(listOf(Color(0xB31D1B19), Color(0xCC100F0E)))
        WidgetStyle.GLASS_LIGHT -> Brush.verticalGradient(listOf(Color(0xD9FAF7F2), Color(0xC4EAE4DB)))
        else -> Brush.verticalGradient(listOf(Color(0xFF1C1A18), Color(0xFF11100F)))
    }
    val widgetBorderColor = when (effectiveStyle) {
        WidgetStyle.LIGHT -> Color(0xFFD5CEC2)
        WidgetStyle.GLASS_DARK -> Color(0x4DFFFFFF)
        WidgetStyle.GLASS_LIGHT -> Color(0xE6FFFFFF)
        else -> Color(0xFF3E3A34)
    }
    val keyBgColor = when (effectiveStyle) {
        WidgetStyle.LIGHT -> Color(0xFFFFFFFF)
        WidgetStyle.GLASS_DARK -> Color(0x782B2824)
        WidgetStyle.GLASS_LIGHT -> Color(0xD9FFFFFF)
        else -> Color(0xFF272420)
    }
    val keyBorderColor = when (effectiveStyle) {
        WidgetStyle.LIGHT -> Color(0xFFD5CEC2)
        WidgetStyle.GLASS_DARK -> Color(0x42FFFFFF)
        WidgetStyle.GLASS_LIGHT -> Color(0xCCFFFFFF)
        else -> Color(0xFF3E3A34)
    }
    val hostTextColor = Color(palette.hostNameColor)
    val statusColor = Color(palette.statusConnectedColor)
    val iconColor = Color(palette.iconTint)
    val vermilionBrush = Brush.verticalGradient(listOf(Color(0xFFFF7242), Color(0xFFD94414)))
    val sandBrush = Brush.verticalGradient(listOf(Color(0xFFE7D5B8), Color(0xFFCBB38D)))

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Wallpaper preview canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .drawWithCache {
                    val wallpaper = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF2E3B4E),
                            Color(0xFF6B4E46),
                            Color(0xFF3D5A6C),
                        ),
                    )
                    onDrawBehind { drawRect(wallpaper) }
                }
                .padding(horizontal = 16.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            val widgetShape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(widgetShape)
                    .background(widgetBgBrush)
                    .border(1.dp, widgetBorderColor, widgetShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (previewTier) {
                    WidgetSizeTier.COMPACT_4X1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusColor),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = previewHostName,
                                style = MaterialTheme.typography.titleSmall,
                                color = hostTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(keyBgColor)
                                    .border(1.dp, keyBorderColor, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = "Disconnect",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(palette.chipDisconnectTextColor),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            PreviewCircleIcon(
                                iconRes = config.secondaryAction.iconRes,
                                tint = iconColor,
                                bgColor = keyBgColor,
                                borderColor = keyBorderColor,
                                size = 34.dp,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            PreviewAccentCircleIcon(
                                iconRes = config.primaryAction.iconRes,
                                tint = Color(palette.primaryIconTint),
                                brush = vermilionBrush,
                                size = 34.dp,
                            )
                        }
                    }

                    WidgetSizeTier.STANDARD_4X2 -> {
                        PreviewWidgetHeader(
                            hostName = previewHostName,
                            hostTextColor = hostTextColor,
                            statusColor = statusColor,
                            chipBg = keyBgColor,
                            chipBorder = keyBorderColor,
                            chipTextColor = Color(palette.chipDisconnectTextColor),
                        )
                        HorizontalDivider(color = Color(palette.dividerColor))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1.45f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(keyBgColor)
                                    .border(1.dp, keyBorderColor, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_minus),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "VOL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(palette.volLabelColor),
                                )
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_plus),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            PreviewCircleIcon(
                                iconRes = config.secondaryAction.iconRes,
                                tint = iconColor,
                                bgColor = keyBgColor,
                                borderColor = keyBorderColor,
                                size = 42.dp,
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(keyBgColor)
                                    .border(1.dp, keyBorderColor, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_prev),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                PreviewAccentCircleIcon(
                                    iconRes = config.primaryAction.iconRes,
                                    tint = Color(palette.primaryIconTint),
                                    brush = vermilionBrush,
                                    size = 36.dp,
                                )
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_next),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    WidgetSizeTier.EXPANDED_4X4 -> {
                        PreviewWidgetHeader(
                            hostName = previewHostName,
                            hostTextColor = hostTextColor,
                            statusColor = statusColor,
                            chipBg = keyBgColor,
                            chipBorder = keyBorderColor,
                            chipTextColor = Color(palette.chipDisconnectTextColor),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(132.dp)
                                    .clip(CircleShape)
                                    .background(keyBgColor)
                                    .border(1.5.dp, keyBorderColor, CircleShape)
                                    .padding(8.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_arrow_up),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.TopCenter),
                                )
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_arrow_down),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.BottomCenter),
                                )
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_arrow_left),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.CenterStart),
                                )
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_arrow_right),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.CenterEnd),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(vermilionBrush),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "OK",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(palette.primaryIconTint),
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .width(52.dp)
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(keyBgColor)
                                    .border(1.dp, keyBorderColor, RoundedCornerShape(999.dp))
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_plus),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "VOL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = Color(palette.volLabelColor),
                                )
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_minus),
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PreviewCircleIcon(
                                iconRes = R.drawable.ic_widget_back,
                                tint = iconColor,
                                bgColor = keyBgColor,
                                borderColor = keyBorderColor,
                                size = 40.dp,
                            )
                            PreviewAccentCircleIcon(
                                iconRes = R.drawable.ic_widget_home,
                                tint = Color(palette.homeIconTint),
                                brush = sandBrush,
                                size = 40.dp,
                            )
                            PreviewCircleIcon(
                                iconRes = config.secondaryAction.iconRes,
                                tint = iconColor,
                                bgColor = keyBgColor,
                                borderColor = keyBorderColor,
                                size = 40.dp,
                            )
                            PreviewAccentCircleIcon(
                                iconRes = config.primaryAction.iconRes,
                                tint = Color(palette.primaryIconTint),
                                brush = vermilionBrush,
                                size = 40.dp,
                            )
                        }
                    }
                }
            }
        }

        // Preview size switcher chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                WidgetSizeTier.COMPACT_4X1 to "4×1 Bar",
                WidgetSizeTier.STANDARD_4X2 to "4×2 Quick",
                WidgetSizeTier.EXPANDED_4X4 to "4×4 Mini Remote",
            ).forEachIndexed { idx, (tier, label) ->
                if (idx > 0) Spacer(modifier = Modifier.width(8.dp))
                SelectablePillChip(
                    label = label,
                    isSelected = previewTier == tier,
                    onClick = { onPreviewTierChange(tier) },
                )
            }
        }
    }
}

@Composable
private fun PreviewWidgetHeader(
    hostName: String,
    hostTextColor: Color,
    statusColor: Color,
    chipBg: Color,
    chipBorder: Color,
    chipTextColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(statusColor),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = hostName,
                style = MaterialTheme.typography.titleSmall,
                color = hostTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Connected",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = statusColor,
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(chipBg)
                .border(1.dp, chipBorder, CircleShape)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = "Disconnect",
                style = MaterialTheme.typography.labelSmall,
                color = chipTextColor,
            )
        }
    }
}

@Composable
private fun PreviewCircleIcon(
    iconRes: Int,
    tint: Color,
    bgColor: Color,
    borderColor: Color,
    size: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun PreviewAccentCircleIcon(
    iconRes: Int,
    tint: Color,
    brush: Brush,
    size: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(brush),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ConfigSectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val cardShape = RoundedCornerShape(18.dp)
    val topColor = if (hw.isLight) hw.keycapTop else MaterialTheme.colorScheme.surfaceContainer
    val bottomColor = if (hw.isLight) hw.keycapBottom else MaterialTheme.colorScheme.surfaceContainerLow

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (hw.isLight) 4.dp else 3.dp,
                shape = cardShape,
                ambientColor = hw.keycapShadow,
                spotColor = hw.keycapShadow,
                clip = false,
            )
            .clip(cardShape)
            .drawWithCache {
                val fill = Brush.verticalGradient(colors = listOf(topColor, bottomColor))
                onDrawBehind { drawRect(brush = fill) }
            }
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            hw.keycapRimLight.copy(alpha = if (hw.isLight) 0.9f else 0.55f),
                            outlineVariant,
                        ),
                    ),
                ),
                shape = cardShape,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )
        content()
    }
}

@Composable
private fun SelectablePillChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val hw = TuTouchTokens.colors
    val pillShape = RoundedCornerShape(999.dp)
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val textColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(pillShape)
            .background(if (!isSelected && hw.isLight) hw.keycapTop else bgColor)
            .border(BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor), shape = pillShape)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun HostOptionRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = onClick)
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
