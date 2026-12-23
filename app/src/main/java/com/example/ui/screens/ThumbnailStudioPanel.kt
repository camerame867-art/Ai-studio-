package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ThumbnailConcept
import com.example.data.model.ThumbnailTemplate
import com.example.ui.AiTaskState
import com.example.ui.components.StudioBadge
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCyanContainer
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeAmberContainer
import com.example.ui.theme.MindViolet
import com.example.ui.theme.OnCinemaCyan
import com.example.ui.theme.OnCinemaCyanContainer
import com.example.ui.theme.OnGradeAmberContainer
import com.example.ui.theme.RenderGreen
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioVoid
import kotlinx.coroutines.launch

private val ThumbnailAccents = listOf("#00E5FF", "#FFB020", "#FF3366", "#2CE59B", "#C084FC", "#FFFFFF")

@Composable
fun ThumbnailStudioPanel(
    concepts: List<ThumbnailConcept>,
    selectedId: String?,
    frames: List<Bitmap>,
    renderedBitmap: Bitmap?,
    vertical: Boolean,
    aiState: AiTaskState,
    onEnsureLoaded: () -> Unit,
    onGenerateConcepts: () -> Unit,
    onSelectConcept: (String) -> Unit,
    onUpdateConcept: ((ThumbnailConcept) -> ThumbnailConcept) -> Unit,
    onSetVertical: (Boolean) -> Unit,
    onSaveToGallery: () -> Unit,
    onBuildShareIntent: suspend () -> Intent?,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) { onEnsureLoaded() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val active = concepts.firstOrNull { it.id == selectedId }
    val isThinking = aiState is AiTaskState.Thinking

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Thumbnail Studio", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(
                    "Real graded frame compositor with CTR scoring",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onGenerateConcepts,
                enabled = !isThinking,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MindViolet, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("generate_thumbnails_button"),
            ) {
                if (isThinking) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(5.dp))
                Text("AI Ideas", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Aspect toggle (16:9 YouTube vs 9:16 Reels/Shorts Cover)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { onSetVertical(false) },
                shape = RoundedCornerShape(9.dp),
                color = if (!vertical) CinemaCyanContainer else StudioElevated,
                modifier = Modifier.border(1.dp, if (!vertical) CinemaCyan else StudioOutline, RoundedCornerShape(9.dp)),
            ) {
                Text(
                    "16:9 YouTube",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!vertical) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
            Surface(
                onClick = { onSetVertical(true) },
                shape = RoundedCornerShape(9.dp),
                color = if (vertical) CinemaCyanContainer else StudioElevated,
                modifier = Modifier.border(1.dp, if (vertical) CinemaCyan else StudioOutline, RoundedCornerShape(9.dp)),
            ) {
                Text(
                    "9:16 Cover",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (vertical) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
        }

        // Live Composited Thumbnail Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (vertical) Modifier.height(260.dp) else Modifier.aspectRatio(16f / 9f))
                .clip(RoundedCornerShape(14.dp))
                .background(StudioVoid)
                .border(1.dp, StudioOutline, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (renderedBitmap != null) {
                Image(
                    bitmap = renderedBitmap.asImageBitmap(),
                    contentDescription = "Rendered thumbnail preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Image, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("Extracting sharp video frames…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Save / Share High-Res JPEG Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onSaveToGallery,
                enabled = renderedBitmap != null,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = OnCinemaCyan),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_thumbnail_button"),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save JPEG")
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val intent = onBuildShareIntent()
                        if (intent != null) {
                            context.startActivity(Intent.createChooser(intent, "Share Thumbnail"))
                        }
                    }
                },
                enabled = renderedBitmap != null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
        }

        // AI Concepts Selector Cards
        if (concepts.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(concepts) { _, item ->
                    val isSelected = item.id == selectedId
                    Column(
                        modifier = Modifier
                            .width(156.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isSelected) GradeAmberContainer.copy(alpha = 0.4f) else StudioElevated)
                            .border(1.5.dp, if (isSelected) GradeAmber else StudioOutline, RoundedCornerShape(11.dp))
                            .clickable { onSelectConcept(item.id) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            StudioBadge(item.badgeText.uppercase(), GradeAmberContainer, OnGradeAmberContainer)
                            Text("CTR ${item.predictedCtr}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = RenderGreen)
                        }
                        Text(
                            item.headline,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.rationale.isNotBlank()) {
                            Text(
                                item.rationale,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Editable Controls for Active Thumbnail
        if (active != null) {
            Text("Template Style", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ThumbnailTemplate.entries.forEach { tpl ->
                    val sel = active.template == tpl
                    Surface(
                        onClick = { onUpdateConcept { it.copy(template = tpl) } },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) CinemaCyanContainer else StudioElevated,
                        modifier = Modifier.border(1.dp, if (sel) CinemaCyan else StudioOutline, RoundedCornerShape(8.dp)),
                    ) {
                        Text(
                            tpl.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) OnCinemaCyanContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            if (frames.isNotEmpty()) {
                Text("Select Keyframe", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(frames) { idx, bmp ->
                        val sel = active.frameIndex == idx
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Frame $idx",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(72.dp)
                                .height(46.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(if (sel) 2.dp else 1.dp, if (sel) CinemaCyan else StudioOutline, RoundedCornerShape(8.dp))
                                .clickable { onUpdateConcept { it.copy(frameIndex = idx) } },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = active.headline,
                onValueChange = { txt -> onUpdateConcept { it.copy(headline = txt) } },
                label = { Text("Headline") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = active.subheadline,
                onValueChange = { txt -> onUpdateConcept { it.copy(subheadline = txt) } },
                label = { Text("Subheadline") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = active.badgeText,
                    onValueChange = { txt -> onUpdateConcept { it.copy(badgeText = txt.take(10)) } },
                    label = { Text("Badge") },
                    singleLine = true,
                    modifier = Modifier.width(110.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThumbnailAccents.forEach { hex ->
                        val c = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    if (active.accentHex.equals(hex, true)) 3.dp else 1.dp,
                                    if (active.accentHex.equals(hex, true)) Color.White else StudioOutline,
                                    CircleShape,
                                )
                                .clickable { onUpdateConcept { it.copy(accentHex = hex) } },
                        )
                    }
                }
            }
        }
    }
}
