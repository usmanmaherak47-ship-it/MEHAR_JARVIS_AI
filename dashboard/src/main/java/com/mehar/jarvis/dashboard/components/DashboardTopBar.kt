package com.mehar.jarvis.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mehar.jarvis.dashboard.DashboardUiState
import com.mehar.jarvis.dashboard.R
import com.mehar.jarvis.dashboard.theme.MeharColors
import com.mehar.jarvis.dashboard.theme.neonGlassCard

/**
 * Top command bar matching the reference dashboard:
 * - Wide layout: single row with brand mascot, live telemetry pills and circular actions.
 * - Compact (portrait) layout: brand row + horizontally scrollable telemetry strip so the
 *   360dp viewport never clips or pushes controls off-screen.
 *
 * Every pill is wired: System/RAM/Network open live diagnostics, Version opens About,
 * AI Brain opens Integrations, and Bell/Settings/Avatar use their real destinations.
 */
@Composable
fun DashboardTopBar(
    uiState: DashboardUiState,
    showDrawerButton: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onOpenDiagnostics: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenAiBrain: () -> Unit = {}
) {
    if (compact) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .neonGlassCard(16.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showDrawerButton) {
                    TopBarAction(
                        icon = Icons.Default.Menu,
                        contentDescription = stringResource(R.string.cd_open_drawer),
                        onClick = onOpenDrawer,
                        tint = MeharColors.NeonCyan,
                        borderColor = MeharColors.NeonCyan.copy(alpha = 0.55f),
                        size = 38.dp
                    )
                }
                BrandBlock(
                    showMascot = false,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                TopBarAction(
                    icon = Icons.Default.Notifications,
                    contentDescription = stringResource(R.string.cd_notifications),
                    onClick = onOpenNotifications,
                    tint = MeharColors.TextPrimary,
                    borderColor = MeharColors.NeonPurple.copy(alpha = 0.75f),
                    size = 38.dp,
                    badgeCount = uiState.notifications.size
                )
                TopBarAction(
                    icon = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    onClick = onOpenSettings,
                    tint = MeharColors.TextPrimary,
                    borderColor = MeharColors.NeonCyan.copy(alpha = 0.55f),
                    size = 38.dp
                )
                TopBarAction(
                    icon = Icons.Default.Person,
                    contentDescription = stringResource(R.string.cd_owner_profile),
                    onClick = onOpenProfile,
                    tint = if (uiState.isOwnerAuthenticated) MeharColors.EmeraldOnline else MeharColors.NeonMagenta,
                    borderColor = if (uiState.isOwnerAuthenticated) MeharColors.EmeraldOnline.copy(alpha = 0.8f) else MeharColors.NeonMagenta.copy(alpha = 0.75f),
                    size = 38.dp
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TelemetryPills(
                    uiState = uiState,
                    onOpenDiagnostics = onOpenDiagnostics,
                    onOpenAbout = onOpenAbout,
                    onOpenAiBrain = onOpenAiBrain
                )
            }
        }
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .neonGlassCard(18.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showDrawerButton) {
            TopBarAction(
                icon = Icons.Default.Menu,
                contentDescription = stringResource(R.string.cd_open_drawer),
                onClick = onOpenDrawer,
                tint = MeharColors.NeonCyan,
                borderColor = MeharColors.NeonCyan.copy(alpha = 0.55f),
                size = 40.dp
            )
        }
        BrandBlock(showMascot = true, compact = false)
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelemetryPills(
                uiState = uiState,
                onOpenDiagnostics = onOpenDiagnostics,
                onOpenAbout = onOpenAbout,
                onOpenAiBrain = onOpenAiBrain
            )
        }
        TopBarAction(
            icon = Icons.Default.Notifications,
            contentDescription = stringResource(R.string.cd_notifications),
            onClick = onOpenNotifications,
            tint = MeharColors.TextPrimary,
            borderColor = MeharColors.NeonPurple.copy(alpha = 0.8f),
            size = 40.dp,
            badgeCount = uiState.notifications.size
        )
        TopBarAction(
            icon = Icons.Default.Settings,
            contentDescription = stringResource(R.string.cd_settings),
            onClick = onOpenSettings,
            tint = MeharColors.TextPrimary,
            borderColor = MeharColors.NeonCyan.copy(alpha = 0.6f),
            size = 40.dp
        )
        TopBarAction(
            icon = Icons.Default.Person,
            contentDescription = stringResource(R.string.cd_owner_profile),
            onClick = onOpenProfile,
            tint = if (uiState.isOwnerAuthenticated) MeharColors.EmeraldOnline else MeharColors.NeonMagenta,
            borderColor = if (uiState.isOwnerAuthenticated) MeharColors.EmeraldOnline.copy(alpha = 0.85f) else MeharColors.NeonMagenta.copy(alpha = 0.8f),
            size = 40.dp
        )
    }
}

@Composable
private fun TelemetryPills(
    uiState: DashboardUiState,
    onOpenDiagnostics: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAiBrain: () -> Unit
) {
    val systemOnline = uiState.isNetworkOnline
    val brainConfigured = uiState.isApiConfigured

    TelemetryPill(
        label = if (systemOnline) {
            stringResource(R.string.status_system_online)
        } else {
            stringResource(R.string.status_system_standby)
        },
        dotColor = if (systemOnline) MeharColors.EmeraldOnline else MeharColors.AmberWarn,
        borderColor = if (systemOnline) MeharColors.EmeraldOnline else MeharColors.AmberWarn,
        onClick = onOpenDiagnostics
    )
    TelemetryPill(
        label = stringResource(R.string.status_version_format, uiState.appVersion),
        leadingIcon = Icons.Default.Star,
        iconTint = MeharColors.NeonMagenta,
        borderColor = MeharColors.NeonPurple,
        onClick = onOpenAbout
    )
    TelemetryPill(
        label = if (brainConfigured) {
            stringResource(R.string.status_brain_hybrid)
        } else {
            stringResource(R.string.status_brain_unconfigured)
        },
        leadingIcon = Icons.Default.Memory,
        iconTint = if (brainConfigured) MeharColors.NeonCyan else MeharColors.AmberWarn,
        borderColor = if (brainConfigured) MeharColors.NeonCyan else MeharColors.AmberWarn,
        onClick = onOpenAiBrain
    )
    TelemetryPill(
        label = stringResource(R.string.status_ram_format, uiState.ramUsagePercent.coerceIn(0, 100)),
        leadingIcon = Icons.Default.BarChart,
        iconTint = MeharColors.NeonCyan,
        borderColor = MeharColors.NeonCyan,
        onClick = onOpenDiagnostics
    )
    TelemetryPill(
        label = if (uiState.isNetworkOnline) {
            stringResource(R.string.status_network_online)
        } else {
            stringResource(R.string.status_network_offline)
        },
        leadingIcon = Icons.Default.Language,
        iconTint = if (uiState.isNetworkOnline) MeharColors.EmeraldOnline else MeharColors.CrimsonError,
        borderColor = if (uiState.isNetworkOnline) MeharColors.EmeraldOnline else MeharColors.CrimsonError,
        onClick = onOpenDiagnostics
    )
}

@Composable
private fun BrandBlock(
    showMascot: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
    ) {
        if (showMascot) {
            Box(
                modifier = Modifier
                    .size(if (compact) 34.dp else 42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF3B82F6), Color(0xFF312E81), Color(0xFF070B1D))
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(MeharColors.NeonCyan, MeharColors.NeonPurple, MeharColors.NeonMagenta)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 18.dp else 24.dp)
                )
            }
        }
        Column {
            Text(
                text = stringResource(R.string.brand_title),
                color = MeharColors.TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 14.sp else 17.sp,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.brand_subtitle),
                color = MeharColors.TextMuted,
                fontSize = if (compact) 9.sp else 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TelemetryPill(
    label: String,
    dotColor: Color? = null,
    leadingIcon: ImageVector? = null,
    iconTint: Color = MeharColors.NeonCyan,
    borderColor: Color = MeharColors.BorderSubtle,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF081126))
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = Color(0xFFF1F5F9),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun TopBarAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    badgeCount: Int = 0
) {
    BadgedBox(
        badge = {
            if (badgeCount > 0) {
                Badge(containerColor = MeharColors.NeonMagenta) {
                    Text(
                        text = if (badgeCount > 99) "99+" else "$badgeCount",
                        fontSize = 9.sp
                    )
                }
            }
        },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xD90A1026))
                .border(1.dp, borderColor, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}
