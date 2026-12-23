package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ProEntitlementState
import com.example.data.model.SubscriptionTier
import com.example.ui.components.StudioBadge
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCyanContainer
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeAmberContainer
import com.example.ui.theme.MindViolet
import com.example.ui.theme.OnCinemaCyan
import com.example.ui.theme.OnGradeAmber
import com.example.ui.theme.OnGradeAmberContainer
import com.example.ui.theme.RenderGreen
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.StudioVoid

@Composable
fun ProUpgradeDialog(
    entitlements: ProEntitlementState,
    highlightReason: String?,
    onSelectTier: (SubscriptionTier, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedPlan by remember {
        mutableStateOf(
            if (entitlements.isPro) entitlements.tier else SubscriptionTier.PRO_ANNUAL
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp))
                .background(StudioPanel)
                .border(1.dp, GradeAmber.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(GradeAmber, CinemaCyan))
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "Cutmind Pro",
                            tint = StudioVoid,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Cutmind Pro",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = when {
                                entitlements.isLaunchPromoActive -> "FREE LAUNCH PASS • ${entitlements.launchPromoDaysRemaining} days left"
                                entitlements.hasPaidPlan -> "Active: ${entitlements.tier.displayName}"
                                else -> "Cinema-grade studio unlocked"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entitlements.isPro) RenderGreen else GradeAmber,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Pro upgrade dialog")
                }
            }

            if (entitlements.isLaunchPromoActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RenderGreen.copy(alpha = 0.14f))
                        .border(1.dp, RenderGreen.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = RenderGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Every Pro feature is 100% FREE for ${entitlements.launchPromoDaysRemaining} more days (until ${entitlements.launchPromoEndLabel}). Paid pricing below resumes automatically afterward.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                    )
                }
            } else if (!highlightReason.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GradeAmberContainer)
                        .border(1.dp, GradeAmber.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = GradeAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = highlightReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnGradeAmberContainer,
                    )
                }
            }

            // Pro Benefits
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioElevated)
                    .border(1.dp, StudioOutline, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProPerkRow(Icons.Rounded.Hd, "4K UHD (2160p) & 2K QHD Exports", "HEVC H.265 codec & Cinema Max bitrate", CinemaCyan)
                ProPerkRow(Icons.Rounded.AutoAwesome, "Unlimited AI Auto-Master", "One-tap trim, grade, captions & critique", MindViolet)
                ProPerkRow(Icons.Rounded.Palette, "16 Cinema LUTs + Custom Saved LUTs", "ARRI LogC, Fuji Eterna, Moody Teal & more", GradeAmber)
                ProPerkRow(Icons.Rounded.Speed, "Pro Finishing & Zero Watermark", "Live RGB scopes, vignette, fade & clean exports", RenderGreen)
            }

            // Plan Selector Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    SubscriptionTier.PRO_ANNUAL,
                    SubscriptionTier.PRO_MONTHLY,
                    SubscriptionTier.PRO_LIFETIME,
                ).forEach { tier ->
                    val selected = selectedPlan == tier
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) GradeAmberContainer.copy(alpha = 0.55f) else StudioElevated)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) GradeAmber else StudioOutline,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { selectedPlan = tier }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("pro_plan_${tier.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = tier.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                                tier.badge?.let { badge ->
                                    StudioBadge(
                                        text = badge,
                                        containerColor = if (tier == SubscriptionTier.PRO_ANNUAL) GradeAmber else CinemaCyanContainer,
                                        contentColor = if (tier == SubscriptionTier.PRO_ANNUAL) OnGradeAmber else CinemaCyan,
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tier.billingNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = tier.priceLabel,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (selected) GradeAmber else Color.White,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            if (selected) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = GradeAmber,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Primary Action CTA
            Button(
                onClick = {
                    val isTrial = selectedPlan == SubscriptionTier.PRO_ANNUAL && !entitlements.trialActivated
                    onSelectTier(selectedPlan, isTrial)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GradeAmber,
                    contentColor = OnGradeAmber,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("activate_pro_button"),
            ) {
                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        entitlements.isLaunchPromoActive -> "Enjoy Everything Free (${entitlements.launchPromoDaysRemaining}d Left)"
                        entitlements.tier == selectedPlan && entitlements.hasPaidPlan -> "Active Plan"
                        selectedPlan == SubscriptionTier.PRO_ANNUAL && !entitlements.trialActivated -> "Start 7-Day Free Trial"
                        else -> "Unlock ${selectedPlan.displayName} (${selectedPlan.priceLabel})"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }

            if (entitlements.hasPaidPlan) {
                TextButton(
                    onClick = { onSelectTier(SubscriptionTier.FREE, false) },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        "Switch back to Free Studio",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = "Preview billing mode — activates locally in app settings without charging a card. Ready for Google Play Billing integration in production.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ProPerkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
