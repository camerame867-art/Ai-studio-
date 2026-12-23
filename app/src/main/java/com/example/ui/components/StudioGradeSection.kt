package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import com.example.data.model.AutoGradeMode
import com.example.data.model.StudioGradeCategory
import com.example.data.model.StudioGradeProfile
import com.example.data.model.StudioGradeProfiles
import com.example.media.Media3EffectFactory
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCyanContainer
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeAmberContainer
import com.example.ui.theme.OnCinemaCyan
import com.example.ui.theme.OnCinemaCyanContainer
import com.example.ui.theme.OnGradeAmberContainer
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioHighest
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioVoid
import java.util.Locale

/**
 * One-click mathematical Self Colour Grading card inspired by DaVinci Resolve Auto Color,
 * paired with a categorized Hollywood & studio movie grading library with live keyframe previews
 * and an adjustable Look Intensity blend slider.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun StudioAutoGradeSection(
    previewFrame: Bitmap?,
    selectedAutoMode: AutoGradeMode,
    lastAutoGradeSummary: String?,
    activeStudioGradeId: String?,
    gradeIntensity: Float,
    isPro: Boolean,
    onSelectAutoMode: (AutoGradeMode) -> Unit,
    onRunAutoGrade: (AutoGradeMode) -> Unit,
    onApplyStudioGrade: (StudioGradeProfile) -> Unit,
    onIntensityChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(StudioGradeCategory.ALL) }
    val filteredProfiles = remember(selectedCategory) {
        if (selectedCategory == StudioGradeCategory.ALL) StudioGradeProfiles
        else StudioGradeProfiles.filter { it.category == selectedCategory }
    }
    val hasActiveLook = activeStudioGradeId != null || lastAutoGradeSummary != null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. One-Click Self Colour Grading Studio Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            CinemaCyanContainer.copy(alpha = 0.55f),
                            StudioElevated,
                            GradeAmberContainer.copy(alpha = 0.35f),
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = CinemaCyan.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                )
                .padding(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CinemaCyan.copy(alpha = 0.16f))
                            .border(1.dp, CinemaCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = "Self colour grading",
                            tint = CinemaCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "One-Click Self Grade",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Auto white balance, exposure, contrast & film tone",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = { onRunAutoGrade(selectedAutoMode) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CinemaCyan,
                            contentColor = OnCinemaCyan,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("one_click_auto_grade_button"),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Auto Grade", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }

                // Auto-Grade Target Style Chips (one tap selects + instantly auto-grades!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AutoGradeMode.entries.forEach { mode ->
                        val selected = selectedAutoMode == mode
                        Surface(
                            onClick = {
                                onSelectAutoMode(mode)
                                onRunAutoGrade(mode)
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) CinemaCyanContainer else StudioVoid.copy(alpha = 0.65f),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (selected) CinemaCyan else StudioOutline,
                                    RoundedCornerShape(9.dp),
                                )
                                .testTag("auto_grade_mode_${mode.name}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (selected) OnCinemaCyanContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = lastAutoGradeSummary != null) {
                    if (lastAutoGradeSummary != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioVoid.copy(alpha = 0.72f))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = CinemaCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = lastAutoGradeSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // 2. Movie & Studio Color Grading Library
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MovieFilter,
                        contentDescription = null,
                        tint = GradeAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "Movie & Studio Looks",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "${StudioGradeProfiles.size} full multi-parameter cinema grades",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                StudioBadge(
                    text = "ONE TAP",
                    containerColor = GradeAmberContainer,
                    contentColor = OnGradeAmberContainer,
                )
            }

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StudioGradeCategory.entries.forEach { cat ->
                    val selected = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) GradeAmberContainer else StudioElevated,
                        modifier = Modifier.border(
                            1.dp,
                            if (selected) GradeAmber else StudioOutline,
                            RoundedCornerShape(9.dp),
                        ),
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) OnGradeAmberContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            // Live Keyframe Studio Grade Cards
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filteredProfiles, key = { it.id }) { profile ->
                    val selected = activeStudioGradeId == profile.id
                    val locked = profile.isPro && !isPro
                    val colorFilter = remember(profile.id) {
                        ColorFilter.colorMatrix(
                            ColorMatrix(Media3EffectFactory.buildAndroidColorMatrix(profile.grade))
                        )
                    }
                    Column(
                        modifier = Modifier
                            .width(136.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) StudioHighest else StudioElevated)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = when {
                                    selected -> CinemaCyan
                                    profile.isPro -> GradeAmber.copy(alpha = 0.55f)
                                    else -> StudioOutline
                                },
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { onApplyStudioGrade(profile) }
                            .padding(6.dp)
                            .testTag("studio_grade_${profile.id}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(listOf(profile.swatchA, profile.swatchB))),
                        ) {
                            if (previewFrame != null) {
                                Image(
                                    bitmap = previewFrame.asImageBitmap(),
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = colorFilter,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            // Dual-tone cinema swatch strip at bottom of preview
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(Brush.horizontalGradient(listOf(profile.swatchA, profile.swatchB))),
                            )
                            // Studio reference badge
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioVoid.copy(alpha = 0.82f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = profile.studioRef,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = if (profile.isPro) GradeAmber else Color.White,
                                )
                            }
                            if (locked) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(StudioVoid.copy(alpha = 0.88f))
                                        .padding(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Pro grade",
                                        tint = GradeAmber,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            } else if (selected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CinemaCyan)
                                        .padding(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Applied",
                                        tint = OnCinemaCyan,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                selected -> CinemaCyan
                                profile.isPro -> GradeAmber
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = profile.description,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Look Intensity Blend Slider (shown whenever an Auto-Grade or Movie Look is active!)
            AnimatedVisibility(visible = hasActiveLook) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioElevated)
                        .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = CinemaCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Look Strength",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Slider(
                        value = gradeIntensity,
                        onValueChange = onIntensityChange,
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = CinemaCyan,
                            activeTrackColor = CinemaCyan,
                            inactiveTrackColor = StudioOutline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_grade_intensity_slider"),
                    )
                    Text(
                        text = String.format(Locale.US, "%.0f%%", gradeIntensity * 100f),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CinemaCyan,
                    )
                }
            }
        }
    }
}
