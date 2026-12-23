package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.StudioHealthReport
import com.example.core.UserLearnedProfile
import com.example.data.model.DefaultPromptRecipes
import com.example.data.model.EditorTool
import com.example.data.model.ProEntitlementState
import com.example.data.model.PromptRecipe
import com.example.data.model.VideoProject
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.formatTimecode
import com.example.ui.theme.LocalCutmindPalette
import com.example.ui.theme.RenderGreen
import java.io.File

private data class QuickToolChip(
    val label: String,
    val icon: ImageVector,
    val tool: EditorTool,
)

private val HomeQuickTools = listOf(
    QuickToolChip("Trim", Icons.Rounded.ContentCut, EditorTool.TIMELINE),
    QuickToolChip("Color", Icons.Rounded.ColorLens, EditorTool.COLOR),
    QuickToolChip("Sound", Icons.Rounded.GraphicEq, EditorTool.AUDIO),
    QuickToolChip("Subs", Icons.Rounded.Subtitles, EditorTool.TEXT),
)

private val AutopilotExamples = listOf(
    "Viral 9:16 Reel with punchy cuts & bold hook",
    "Cinematic 4K film look with mood sound & subs",
    "Hinglish vlog cut: best topics, tight trim & cover",
    "Clean YouTube master with chapters & balanced audio",
)

@Composable
fun HomeScreen(
    recentProjects: List<VideoProject>,
    entitlements: ProEntitlementState,
    healthReport: StudioHealthReport,
    learnedProfile: UserLearnedProfile,
    autopilotPrompt: String,
    isImporting: Boolean,
    onAutopilotPromptChange: (String) -> Unit,
    onLaunchAutopilotClick: () -> Unit,
    onImportClick: () -> Unit,
    onQuickToolClick: (EditorTool) -> Unit,
    onOpenThemesClick: () -> Unit,
    onOpenIntelligenceClick: () -> Unit,
    onOpenProClick: () -> Unit,
    onRecipeClick: (PromptRecipe) -> Unit,
    onOpenProject: (VideoProject) -> Unit,
    onSeeAllProjects: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCutmindPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.base),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Header modeled cleanly after the 30 CutMind UI Concept boards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.accentContainer)
                                .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MovieCreation,
                                contentDescription = "CutMind logo",
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "CutMind",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary,
                            )
                            Text(
                                text = "${palette.name} • ${palette.index.toString().padStart(2, '0')}/30",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onOpenIntelligenceClick,
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            modifier = Modifier
                                .size(42.dp)
                                .border(
                                    1.dp,
                                    if (healthReport.safeModeNotice != null) palette.secondary else palette.outline,
                                    RoundedCornerShape(10.dp),
                                )
                                .testTag("home_health_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.HealthAndSafety,
                                    contentDescription = "Self-healing & learning",
                                    tint = if (healthReport.safeModeNotice != null) palette.secondary else RenderGreen,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenThemesClick,
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            modifier = Modifier
                                .height(42.dp)
                                .border(1.dp, palette.outline, RoundedCornerShape(10.dp))
                                .testTag("home_themes_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = "Choose CutMind theme",
                                    tint = palette.accent,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "30",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary,
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenProClick,
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                entitlements.isLaunchPromoActive -> RenderGreen.copy(alpha = 0.16f)
                                entitlements.hasPaidPlan -> palette.secondaryContainer
                                else -> palette.accent
                            },
                            modifier = Modifier
                                .height(42.dp)
                                .border(
                                    1.dp,
                                    if (entitlements.isLaunchPromoActive) RenderGreen.copy(alpha = 0.5f)
                                    else palette.accent.copy(alpha = 0.55f),
                                    RoundedCornerShape(10.dp),
                                )
                                .testTag("home_pro_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = "CutMind Pro",
                                    tint = when {
                                        entitlements.isLaunchPromoActive -> RenderGreen
                                        entitlements.hasPaidPlan -> palette.secondary
                                        else -> palette.onAccent
                                    },
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        entitlements.isLaunchPromoActive -> "FREE ${entitlements.launchPromoDaysRemaining}d"
                                        entitlements.hasPaidPlan -> "PRO"
                                        else -> "GO PRO"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        entitlements.isLaunchPromoActive -> RenderGreen
                                        entitlements.hasPaidPlan -> palette.secondary
                                        else -> palette.onAccent
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Centerpiece: Zero-Touch One-Prompt Autopilot Studio Composer
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.outline, RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StudioBadge(
                            text = "ONE-PROMPT AUTOPILOT",
                            containerColor = palette.accentContainer,
                            contentColor = palette.onAccentContainer,
                            borderColor = palette.accent.copy(alpha = 0.35f),
                        )
                        Text(
                            text = when {
                                entitlements.isLaunchPromoActive -> "ALL FREE • ${entitlements.launchPromoDaysRemaining}d LEFT"
                                entitlements.hasPaidPlan -> "4K UHD • UNLIMITED"
                                else -> "${entitlements.remainingFreePrompts}/${entitlements.dailyFreePromptLimit} AI left"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (entitlements.isLaunchPromoActive) RenderGreen else palette.inkSecondary,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Make something amazing.",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary,
                        )
                        Text(
                            text = "Write one prompt. CutMind finds topics, cuts, grades, mixes sound, adds subtitles, builds a cover & renders your final MP4 automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary,
                        )
                    }

                    OutlinedTextField(
                        value = autopilotPrompt,
                        onValueChange = onAutopilotPromptChange,
                        placeholder = {
                            Text(
                                text = "e.g. Make a viral cinema reel, find best moments, Hinglish subs & render 4K…",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.base,
                            unfocusedContainerColor = palette.base,
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.outline,
                            focusedTextColor = palette.inkPrimary,
                            unfocusedTextColor = palette.inkPrimary,
                            cursorColor = palette.accent,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onLaunchAutopilotClick() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_autopilot_prompt_input"),
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        learnedProfile.personalizedPromptSuggestion?.let { smart ->
                            item(key = "learned_suggestion") {
                                Surface(
                                    onClick = { onAutopilotPromptChange(smart) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.accentContainer,
                                    modifier = Modifier
                                        .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                                ) {
                                    Text(
                                        text = "★ For You: ${smart.take(26)}${if (smart.length > 26) "…" else ""}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.onAccentContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                        items(AutopilotExamples) { sample ->
                            Surface(
                                onClick = { onAutopilotPromptChange(sample) },
                                shape = RoundedCornerShape(10.dp),
                                color = palette.base,
                                modifier = Modifier
                                    .border(1.dp, palette.outline, RoundedCornerShape(10.dp)),
                            ) {
                                Text(
                                    text = sample.take(26) + if (sample.length > 26) "…" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onLaunchAutopilotClick,
                            enabled = !isImporting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            modifier = Modifier
                                .weight(1.6f)
                                .height(48.dp)
                                .testTag("home_create_render_button"),
                        ) {
                            if (isImporting) {
                                CircularProgressIndicator(
                                    color = palette.onAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(19.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Create & Render",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }

                        OutlinedButton(
                            onClick = onImportClick,
                            enabled = !isImporting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_video_button"),
                        ) {
                            Icon(
                                Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Studio",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.inkPrimary,
                            )
                        }
                    }
                }
            }

            // Quick Tools Row — matching the clean 4-tile layout from the PDF concepts
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "QUICK TOOLS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                        color = palette.inkSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HomeQuickTools.forEach { item ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.surface)
                                    .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
                                    .clickable { onQuickToolClick(item.tool) }
                                    .padding(vertical = 12.dp)
                                    .testTag("quick_tool_${item.label.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.accentContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary,
                                )
                            }
                        }
                    }
                }
            }

            // Recent Projects
            if (recentProjects.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudioSectionHeader(
                            title = "Recent Projects",
                            subtitle = "${recentProjects.size} saved project${if (recentProjects.size == 1) "" else "s"}",
                            trailing = {
                                Surface(
                                    onClick = onSeeAllProjects,
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("see_all_projects_button"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                    ) {
                                        Text(
                                            text = "All",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.accent,
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = "See all projects",
                                            tint = palette.accent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(recentProjects.take(6), key = { it.id }) { project ->
                                RecentProjectCard(
                                    project = project,
                                    onClick = { onOpenProject(project) },
                                )
                            }
                        }
                    }
                }
            }

            // AI Director Recipes
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StudioSectionHeader(
                        title = "One-Tap Director Styles",
                        subtitle = "Pick any style to launch Autopilot on your video",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DefaultPromptRecipes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { recipe ->
                                    RecipeCard(
                                        recipe = recipe,
                                        isLocked = recipe.isPro && !entitlements.isPro,
                                        onClick = { onRecipeClick(recipe) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun RecentProjectCard(
    project: VideoProject,
    onClick: () -> Unit,
) {
    val palette = LocalCutmindPalette.current
    Column(
        modifier = Modifier
            .width(190.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("recent_project_card_${project.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(palette.base),
        ) {
            val thumbFile = project.thumbnailPath?.let(::File)?.takeIf { it.exists() }
            if (thumbFile != null) {
                AsyncImage(
                    model = thumbFile,
                    contentDescription = project.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Open project",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            StudioBadge(
                text = formatTimecode(project.metadata.durationMs),
                containerColor = Color.Black.copy(alpha = 0.8f),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
            )
            if (project.editState.colorGrade.lutPreset.code != "REC709") {
                StudioBadge(
                    text = project.editState.colorGrade.lutPreset.code,
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                )
            }
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = project.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${project.metadata.displayWidth}×${project.metadata.displayHeight} • ${project.editState.activeBadgeCount(project.metadata.durationMs)} edits",
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun RecipeCard(
    recipe: PromptRecipe,
    isLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCutmindPalette.current
    val badgeBg = if (recipe.isPro) palette.secondaryContainer else palette.accentContainer
    val badgeFg = if (recipe.isPro) palette.secondary else palette.onAccentContainer

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(
                1.dp,
                if (recipe.isPro) palette.secondary.copy(alpha = 0.45f) else palette.outline,
                RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("recipe_card_${recipe.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioBadge(text = recipe.badge, containerColor = badgeBg, contentColor = badgeFg)
            Icon(
                imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.AutoAwesome,
                contentDescription = if (isLocked) "Pro recipe" else null,
                tint = if (isLocked) palette.secondary else palette.accent,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = recipe.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = recipe.prompt,
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
