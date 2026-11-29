package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.StatusPill
import com.example.ui.screens.AimLabScreen
import com.example.ui.screens.AuthorizedTelemetryScreen
import com.example.ui.screens.ControlPanelScreen
import com.example.ui.screens.TelemetryHudScreen
import com.example.ui.screens.VipLoginScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RTProPanelTheme
import com.example.ui.theme.SubtleDivider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RTProPanelTheme {
                RTProPanelApp()
            }
        }
    }
}

@Composable
fun RTProPanelApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val canDrawOverlays by viewModel.canDrawOverlays.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val aimState by viewModel.aimState.collectAsStateWithLifecycle()
    val authorizedState by viewModel.authorizedTelemetryState.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshOverlayPermission()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshOverlayPermission()
                viewModel.refreshTelemetry()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotificationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!settings.isLoggedIn) {
        VipLoginScreen(
            authState = authState,
            onKeyChanged = viewModel::onKeyInputChanged,
            onSubmitKey = viewModel::submitVipKey,
            onOpenGetKey = viewModel::openGetKeyDialog,
            onDismissGetKey = viewModel::dismissGetKeyDialog,
            onApplyGeneratedKey = viewModel::applyGeneratedKeyToInput
        )
        return
    }

    if (selectedTab != AppTab.PANEL) {
        BackHandler {
            viewModel.selectTab(AppTab.PANEL)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            containerColor = MatteBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                CyberTopBar(
                    activeKeyMasked = settings.activeKeyMasked,
                    overlayActive = settings.overlayServiceActive,
                    onLogout = viewModel::logout
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        contentColor = PureWhite,
                        modifier = Modifier
                            .border(width = 0.5.dp, color = SubtleDivider)
                            .navigationBarsPadding()
                    ) {
                        AppTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = tab == selectedTab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ObsidianElevated,
                                    unselectedIconColor = MutedSlate,
                                    unselectedTextColor = MutedSlate
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        contentColor = PureWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .border(width = 0.5.dp, color = SubtleDivider)
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        AppTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = tab == selectedTab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ObsidianElevated,
                                    unselectedIconColor = MutedSlate,
                                    unselectedTextColor = MutedSlate
                                )
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        AppTab.PANEL -> ControlPanelScreen(
                            settings = settings,
                            canDrawOverlays = canDrawOverlays,
                            hasNotificationPermission = hasNotificationPermission,
                            onRequestOverlayPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    overlaySettingsLauncher.launch(intent)
                                }
                            },
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onToggleOverlay = { enable ->
                                if (enable &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !hasNotificationPermission
                                ) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.toggleOverlayService(enable)
                            },
                            onToggleMiniHud = viewModel::setMiniHudEnabled,
                            onToggleCrosshair = viewModel::setCrosshairEnabled,
                            onSelectCrosshairStyle = viewModel::setCrosshairStyle,
                            onCrosshairSizeChange = viewModel::setCrosshairSize,
                            onCrosshairThicknessChange = viewModel::setCrosshairThickness,
                            onCrosshairGapChange = viewModel::setCrosshairGap,
                            onCrosshairColorChange = viewModel::setCrosshairColor,
                            onCrosshairOpacityChange = viewModel::setCrosshairOpacity,
                            onToggleFov = viewModel::setFovEnabled,
                            onFovRadiusChange = viewModel::setFovRadius,
                            onFovStrokeChange = viewModel::setFovStroke,
                            onFovColorChange = viewModel::setFovColor,
                            onFovOpacityChange = viewModel::setFovOpacity,
                            onToggleFovDashed = viewModel::setFovDashed
                        )

                        AppTab.AIM_LAB -> AimLabScreen(
                            aimState = aimState,
                            settings = settings,
                            onSelectDifficulty = viewModel::selectAimDifficulty,
                            onStartDrill = viewModel::startAimDrill,
                            onStopDrill = viewModel::stopAimDrill,
                            onTargetHit = viewModel::registerAimHit,
                            onTargetMiss = viewModel::registerAimMiss
                        )

                        AppTab.TELEMETRY -> TelemetryHudScreen(
                            telemetry = telemetry,
                            onRefresh = viewModel::refreshTelemetry
                        )

                        AppTab.AUTHORIZED_API -> AuthorizedTelemetryScreen(
                            uiState = authorizedState,
                            onEndpointChanged = viewModel::onEndpointUrlChanged,
                            onPayloadChanged = viewModel::onTelemetryPayloadChanged,
                            onLoadSampleSchema = viewModel::loadAuthorizedSchemaExample,
                            onValidateAndRender = viewModel::parseAuthorizedTelemetryPayload,
                            onClearTelemetry = viewModel::clearAuthorizedTelemetry
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CyberTopBar(
    activeKeyMasked: String,
    overlayActive: Boolean,
    onLogout: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianSurface)
            .statusBarsPadding()
            .border(width = 0.5.dp, color = SubtleDivider)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_rt_icon_core),
                contentDescription = stringResource(id = R.string.cd_brand_logo),
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, NeonCrimson, CircleShape),
                contentScale = ContentScale.Crop
            )
            Column {
                Text(
                    text = "RT PRO PANEL",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
                Text(
                    text = if (activeKeyMasked.isNotEmpty()) "VIP • $activeKeyMasked" else "RT ZENE VIP",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusPill(
                text = if (overlayActive) "OVERLAY ON" else "OVERLAY OFF",
                accentColor = if (overlayActive) ElectricCyan else MutedSlate
            )
            IconButton(
                onClick = onLogout,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("logout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Logout VIP session",
                    tint = NeonCrimson
                )
            }
        }
    }
}

private fun tabIcon(tab: AppTab): ImageVector = when (tab) {
    AppTab.PANEL -> Icons.Filled.Dashboard
    AppTab.AIM_LAB -> Icons.Filled.TrackChanges
    AppTab.TELEMETRY -> Icons.Filled.Speed
    AppTab.AUTHORIZED_API -> Icons.Filled.Api
}
