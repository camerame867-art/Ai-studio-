package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.RecoveryLogEntry
import com.example.core.StudioHealthReport
import com.example.core.UserLearnedProfile
import com.example.data.model.ProEntitlementState
import com.example.ui.components.StudioBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCutmindPalette
import com.example.ui.theme.RenderGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudioIntelligenceDialog(
    entitlements: ProEntitlementState,
    healthReport: StudioHealthReport,
    learnedProfile: UserLearnedProfile,
    onRunRepair: () -> Unit,
    onClearLogs: () -> Unit,
    onDismissSafeMode: () -> Unit,
    onResetLearning: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalCutmindPalette.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f)
                .testTag("studio_intelligence_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = palette.base,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.outline),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.accentContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = "Self-healing & learning",
                                tint = palette.accent,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Self-Heal & Smart Brain",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary,
                            )
                            Text(
                                text = "Auto-recovery • Private on-device learning",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.inkSecondary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Safe-mode recovery banner if triggered
                    healthReport.safeModeNotice?.let { notice ->
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.secondaryContainer)
                                    .border(1.dp, palette.secondary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.secondary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSecondaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onDismissSafeMode) {
                                    Text("OK", color = palette.secondary)
                                }
                            }
                        }
                    }

                    // 5-Month Launch Free Access Status
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.WorkspacePremium,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (entitlements.isLaunchPromoActive) "5-Month Free Launch Pass"
                                        else if (entitlements.hasPaidPlan) entitlements.tier.displayName
                                        else "Free Studio Plan",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.inkPrimary,
                                    )
                                }
                                StudioBadge(
                                    text = if (entitlements.isLaunchPromoActive) "${entitlements.launchPromoDaysRemaining}d LEFT"
                                    else if (entitlements.hasPaidPlan) "PRO"
                                    else "FREE",
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                )
                            }
                            Text(
                                text = if (entitlements.isLaunchPromoActive) {
                                    "Every feature (4K HEVC, unlimited AI Autopilot, all LUTs, zero watermark) is free until ${entitlements.launchPromoEndLabel}. Standard paid plans resume automatically after that date."
                                } else {
                                    "The 5-month free launch pass has ended. Upgrade to CutMind Pro to keep unlimited 4K, HEVC & Pro studio features."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                            )
                        }
                    }

                    // Self-Healing Diagnostics Card
                    item {
                        val cacheMb = "%.1f MB".format(healthReport.cacheBytes / (1024.0 * 1024.0))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "System Self-Healing",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary,
                                )
                                StudioBadge(
                                    text = "${healthReport.healthScore}% HEALTHY",
                                    containerColor = RenderGreen.copy(alpha = 0.16f),
                                    contentColor = RenderGreen,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MiniMetric("Temp Cache", cacheMb, Modifier.weight(1f))
                                MiniMetric("Auto-Fixed", "${healthReport.totalHealedCount}", Modifier.weight(1f))
                                MiniMetric("Crash Guard", "ACTIVE", Modifier.weight(1f))
                            }
                            Text(
                                text = "Automatically retries failed 4K/HEVC exports in safe 1080p H.264, clears stale frame memory, and preserves project edits if an unexpected error occurs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onRunRepair,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("run_self_heal_button"),
                                ) {
                                    Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Clean & Repair")
                                }
                                if (healthReport.logs.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = onClearLogs,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Adaptive Usage Learning Card
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Psychology,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Usage Learning",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.inkPrimary,
                                    )
                                }
                                StudioBadge(
                                    text = learnedProfile.skillLevel.uppercase(),
                                    containerColor = palette.accentContainer,
                                    contentColor = palette.onAccentContainer,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MiniMetric("Actions", "${learnedProfile.totalActions}", Modifier.weight(1f))
                                MiniMetric("Autopilot", "${learnedProfile.totalAutopilotRuns}", Modifier.weight(1f))
                                MiniMetric("Exports", "${learnedProfile.totalExports}", Modifier.weight(1f))
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                learnedProfile.adaptiveTips.forEach { tip ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(14.dp).padding(top = 2.dp),
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = tip,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkPrimary,
                                        )
                                    }
                                }
                            }

                            if (learnedProfile.totalActions > 0) {
                                OutlinedButton(
                                    onClick = onResetLearning,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Text("Reset Learned Preferences", color = palette.inkSecondary)
                                }
                            }
                        }
                    }

                    // Recovery Log History
                    if (healthReport.logs.isNotEmpty()) {
                        item {
                            Text(
                                text = "RECOVERY LOG (${healthReport.logs.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary,
                            )
                        }
                        items(healthReport.logs, key = { it.id }) { entry ->
                            RecoveryLogRow(entry)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCutmindPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.base)
            .border(1.dp, palette.outlineSubtle, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun RecoveryLogRow(entry: RecoveryLogEntry) {
    val palette = LocalCutmindPalette.current
    val timeLabel = remember(entry.timestampMs) {
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(entry.timestampMs))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.outlineSubtle, RoundedCornerShape(12.dp))
            .padding(11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(if (entry.autoFixed) RenderGreen else palette.secondary),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = entry.category,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary,
                )
                Text(
                    text = timeLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = palette.inkMuted,
                )
            }
            Text(
                text = entry.issue,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Fix: ${entry.resolution}",
                style = MaterialTheme.typography.labelSmall,
                color = RenderGreen,
            )
        }
    }
}
