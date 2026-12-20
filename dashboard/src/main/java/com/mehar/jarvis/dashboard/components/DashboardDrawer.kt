package com.mehar.jarvis.dashboard.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mehar.jarvis.dashboard.DashboardRoute
import com.mehar.jarvis.dashboard.DashboardUiState
import com.mehar.jarvis.dashboard.R
import com.mehar.jarvis.dashboard.theme.MeharColors
import com.mehar.jarvis.dashboard.theme.neonGlassCard

/**
 * Left navigation sidebar with all 11 real routes and the honest server status card.
 * Width is supplied by the caller so the same composable works as a 3-column sidebar
 * (tablet / wide landscape), a compact labeled sidebar (landscape phone) and inside the
 * portrait modal navigation drawer.
 */
@Composable
fun DashboardDrawer(
    uiState: DashboardUiState,
    onSelectRoute: (DashboardRoute) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    browserPanelActive: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .neonGlassCard(if (compact) 16.dp else 20.dp)
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 8.dp else 10.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
        ) {
            DashboardRoute.entries.forEach { route ->
                val selected = uiState.currentRoute == route
                val companionBrowser = !selected &&
                    route == DashboardRoute.BROWSER &&
                    uiState.currentRoute == DashboardRoute.DASHBOARD &&
                    browserPanelActive
                val (labelRes, icon) = routeMeta(route)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 37.dp else 42.dp)
                        .clip(RoundedCornerShape(if (compact) 11.dp else 14.dp))
                        .then(
                            when {
                                selected -> Modifier.background(MeharColors.ActivePillBrush)
                                companionBrowser -> Modifier.background(Color(0x557C3AED))
                                else -> Modifier
                            }
                        )
                        .clickable { onSelectRoute(route) }
                        .padding(horizontal = if (compact) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected || companionBrowser) Color.White else MeharColors.NeonCyan,
                        modifier = Modifier.size(if (compact) 17.dp else 20.dp)
                    )
                    Spacer(modifier = Modifier.width(if (compact) 8.dp else 10.dp))
                    Text(
                        text = stringResource(labelRes),
                        color = if (selected || companionBrowser) Color.White else MeharColors.TextPrimary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = if (compact) 12.sp else 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))

        ServerStatusCard(
            uiState = uiState,
            compact = compact,
            onClick = { onSelectRoute(DashboardRoute.INTEGRATIONS) }
        )
    }
}

@Composable
private fun ServerStatusCard(
    uiState: DashboardUiState,
    compact: Boolean,
    onClick: () -> Unit
) {
    val statusColor: Color
    val topStatus: String
    val bottomStatus: String
    when {
        !uiState.isNetworkOnline -> {
            statusColor = MeharColors.AmberWarn
            topStatus = stringResource(R.string.server_offline)
            bottomStatus = stringResource(R.string.server_offline)
        }
        uiState.isApiConfigured && uiState.isGeminiVerified -> {
            statusColor = MeharColors.EmeraldOnline
            topStatus = stringResource(R.string.server_connected)
            bottomStatus = stringResource(R.string.server_online)
        }
        uiState.isApiConfigured -> {
            statusColor = MeharColors.AmberWarn
            topStatus = stringResource(R.string.server_key_saved)
            bottomStatus = stringResource(R.string.server_not_verified)
        }
        else -> {
            statusColor = MeharColors.AmberWarn
            topStatus = stringResource(R.string.server_setup_required)
            bottomStatus = stringResource(R.string.server_not_connected)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neonGlassCard(if (compact) 14.dp else 16.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 7.dp else 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 6.dp else 7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = topStatus,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 10.sp else 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = stringResource(R.string.server_card_title),
                    color = MeharColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 11.sp else 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    text = bottomStatus,
                    color = statusColor,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 10.sp else 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(if (compact) 34.dp else 46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                statusColor.copy(alpha = 0.38f),
                                Color(0xFF3B82F6).copy(alpha = 0.22f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = statusColor.copy(alpha = 0.65f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 20.dp else 27.dp)
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 8.dp else 11.dp)
                .padding(top = 4.dp)
        ) {
            val mid = size.height / 2f
            val path = Path().apply {
                moveTo(0f, mid)
                lineTo(size.width * 0.16f, mid)
                lineTo(size.width * 0.22f, mid - size.height * 0.32f)
                lineTo(size.width * 0.27f, mid + size.height * 0.36f)
                lineTo(size.width * 0.32f, mid)
                lineTo(size.width * 0.68f, mid)
                lineTo(size.width * 0.72f, mid - size.height * 0.26f)
                lineTo(size.width * 0.76f, mid + size.height * 0.24f)
                lineTo(size.width * 0.80f, mid)
                lineTo(size.width, mid)
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    listOf(MeharColors.NeonCyan, MeharColors.NeonPurple, statusColor)
                ),
                style = Stroke(width = 1.1.dp.toPx())
            )
        }
    }
}

private fun routeMeta(route: DashboardRoute): Pair<Int, ImageVector> = when (route) {
    DashboardRoute.DASHBOARD -> R.string.nav_dashboard to Icons.Default.Dashboard
    DashboardRoute.VOICE_ASSISTANT -> R.string.nav_voice to Icons.Default.Mic
    DashboardRoute.LIVE_WORKSPACE -> R.string.nav_workspace to Icons.Default.Visibility
    DashboardRoute.TOOLS_AND_AGENTS -> R.string.nav_agents to Icons.Default.Build
    DashboardRoute.BROWSER -> R.string.nav_browser to Icons.Default.Language
    DashboardRoute.SCHEDULE -> R.string.nav_schedule to Icons.Default.Schedule
    DashboardRoute.PROJECTS -> R.string.nav_projects to Icons.Default.RocketLaunch
    DashboardRoute.FILES -> R.string.nav_files to Icons.Default.Folder
    DashboardRoute.MEMORY -> R.string.nav_memory to Icons.Default.Memory
    DashboardRoute.INTEGRATIONS -> R.string.nav_integrations to Icons.Default.Extension
    DashboardRoute.SETTINGS -> R.string.nav_settings to Icons.Default.Settings
}
