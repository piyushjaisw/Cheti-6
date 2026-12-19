package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CreatorDraft
import com.example.ui.theme.ChetiTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CreatorModule(
    val key: String,
    val label: String,
    val placeholder: String,
    val starterIdeas: List<String>,
    val systemPrompt: String
) {
    YOUTUBE(
        "youtube",
        "YouTube",
        "Video topic likho (e.g., Best free AI apps for students)",
        listOf("Best AI apps for students", "iPhone vs Android 2026", "5 study hacks"),
        "Generate a complete production-ready YouTube kit with clear markdown headings: 5 clickable Titles, Hook (first 5 seconds), structured Script with visual/B-roll cues, SEO Description, 10 Tags, 5 Hashtags, and 2 Thumbnail concepts."
    ),
    IMAGE_PROMPT(
        "image_prompt",
        "Image Prompts",
        "Scene describe karo (e.g., futuristic Indian street market)",
        listOf("Cyberpunk Mumbai rain", "Cozy Diwali terrace", "Minimal tech desk"),
        "Generate 4 high-detail AI image generation prompts ready for Midjourney/Flux/Imagen with clear headings: Hero Shot, Cinematic Alternate, Clean Product/Thumbnail Shot, and Negative/Avoid cues. Include lighting, lens, framing, mood, and aspect ratio."
    ),
    VIDEO_PROMPT(
        "video_prompt",
        "Video Prompts",
        "Video idea likho (e.g., morning productivity montage)",
        listOf("Morning routine montage", "Street food cinematic reel", "Tech unboxing hook"),
        "Create a scene-by-scene AI video storyboard with timestamps, camera movement cues, visual consistency notes, crisp dialogue/VO, SFX/BGM cues, and smooth transitions."
    ),
    MUSIC(
        "music",
        "Music Studio",
        "Song mood/topic likho (e.g., late night lo-fi friendship)",
        listOf("Late night lo-fi dosti", "Gym motivation anthem", "Monsoon chai acoustic"),
        "Write original song lyrics (Intro + Verse 1 + Chorus + Verse 2 + Bridge + Outro), BPM/style/instrument prompt, BGM mood idea, and a crisp audio intro line."
    ),
    SOCIAL(
        "social",
        "Social Captions",
        "Post / Reel topic likho (e.g., weekend coffee vlog)",
        listOf("Weekend travel reel", "App launch post", "Monday motivation quote"),
        "Generate 3 scroll-stopping captions (Short Punchy, Storytelling, Question Hook), a clear CTA line, and a curated mix of broad + niche hashtags."
    )
}

/**
 * Full-featured Gemini-powered AI Creator Studio:
 * - YouTube Scripts, Image Prompts, Video Prompts, Music Studio, Social Media Captions
 * - Format / Style / Platform / Tone / Language controls tailored per module
 * - Starter idea chips for instant brainstorming
 * - Saved Drafts tab (offline DataStore)
 * - Copy, Share, Send-to-Chat, Export .md, and Export .txt options
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreatorStudioSheet(
    isGenerating: Boolean,
    outputText: String,
    drafts: List<CreatorDraft> = emptyList(),
    onDismiss: () -> Unit,
    onGenerate: (module: CreatorModule, topic: String, optionsSummary: String, extraInstruction: String) -> Unit,
    onSaveDraft: (module: CreatorModule, title: String, content: String, metaSummary: String) -> Unit = { _, _, _, _ -> },
    onDeleteDraft: (id: String) -> Unit = {},
    onExportMarkdown: (fileName: String, content: String) -> Unit = { _, _ -> },
    onExportText: (fileName: String, content: String) -> Unit = { _, _ -> },
    onShareText: (String) -> Unit,
    onSendToChat: (String) -> Unit,
    onCopiedToast: () -> Unit,
    isProActive: Boolean = false,
    creatorUsedToday: Int = 0,
    creatorDailyLimit: Int = 3,
    onRequireProExport: () -> Unit = {}
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = ChetiTheme.extended

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedModule by remember { mutableStateOf(CreatorModule.YOUTUBE) }
    var topic by remember { mutableStateOf("") }

    // Smart context options
    var ytFormat by remember { mutableStateOf("Shorts (60s)") }
    var imageStyle by remember { mutableStateOf("Cinematic") }
    var imageRatio by remember { mutableStateOf("16:9") }
    var socialPlatform by remember { mutableStateOf("Instagram") }
    var videoFormat by remember { mutableStateOf("Reel / Short") }
    var musicMood by remember { mutableStateOf("Lo-Fi") }
    var selectedTone by remember { mutableStateOf("Friendly") }
    var selectedLanguage by remember { mutableStateOf("Hinglish") }

    // Allow reopening a saved draft into the active preview
    var previewDraft by remember { mutableStateOf<CreatorDraft?>(null) }
    val activeContent = previewDraft?.content ?: outputText
    val activeTitle = previewDraft?.title ?: topic.trim().ifBlank { "${selectedModule.label} Output" }

    val buildOptionsSummary: () -> Pair<String, String> = {
        when (selectedModule) {
            CreatorModule.YOUTUBE -> {
                val summary = "$ytFormat • $selectedTone • $selectedLanguage"
                summary to "Format: $ytFormat. Tone: $selectedTone. Language: $selectedLanguage."
            }
            CreatorModule.IMAGE_PROMPT -> {
                val summary = "$imageStyle • $imageRatio"
                summary to "Primary visual style: $imageStyle. Aspect ratio: $imageRatio."
            }
            CreatorModule.VIDEO_PROMPT -> {
                val summary = "$videoFormat • $selectedTone • $selectedLanguage"
                summary to "Format: $videoFormat. Tone: $selectedTone. Dialogue language: $selectedLanguage."
            }
            CreatorModule.MUSIC -> {
                val summary = "$musicMood • $selectedLanguage"
                summary to "Mood/Genre: $musicMood. Lyrics language: $selectedLanguage."
            }
            CreatorModule.SOCIAL -> {
                val summary = "$socialPlatform • $selectedTone • $selectedLanguage"
                summary to "Target platform: $socialPlatform. Tone: $selectedTone. Language: $selectedLanguage."
            }
        }
    }

    val safeFileSlug: (String) -> String = { raw ->
        raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(36)
            .ifBlank { "cheti-creator" }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Creator Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Scripts, image/video prompts, captions, drafts & export",
                        style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_creator_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Creator Studio")
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Create", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("creator_tab_create")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = if (drafts.isEmpty()) "Drafts" else "Drafts (${drafts.size})",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    modifier = Modifier.testTag("creator_tab_drafts")
                )
            }
            HorizontalDivider(color = extended.subtleBorder)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedTab == 0) {
                    // Module Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CreatorModule.entries.forEach { mod ->
                            FilterChip(
                                selected = selectedModule == mod,
                                onClick = {
                                    selectedModule = mod
                                    previewDraft = null
                                },
                                label = { Text(mod.label, fontWeight = FontWeight.Medium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("creator_module_${mod.key}")
                            )
                        }
                    }

                    // Context-Specific Option Chips
                    when (selectedModule) {
                        CreatorModule.YOUTUBE -> {
                            OptionChipGroup(
                                title = "Format",
                                options = listOf("Shorts (60s)", "Long Video (8m)", "Tutorial", "Storytelling"),
                                selected = ytFormat,
                                onSelect = { ytFormat = it }
                            )
                            OptionChipGroup(
                                title = "Tone",
                                options = listOf("Energetic", "Friendly", "Professional", "Funny", "Emotional"),
                                selected = selectedTone,
                                onSelect = { selectedTone = it }
                            )
                            OptionChipGroup(
                                title = "Language",
                                options = listOf("Hinglish", "Hindi", "English"),
                                selected = selectedLanguage,
                                onSelect = { selectedLanguage = it }
                            )
                        }
                        CreatorModule.IMAGE_PROMPT -> {
                            OptionChipGroup(
                                title = "Style",
                                options = listOf("Realistic", "Cinematic", "3D / Stylized", "Thumbnail", "Product Shot"),
                                selected = imageStyle,
                                onSelect = { imageStyle = it }
                            )
                            OptionChipGroup(
                                title = "Aspect Ratio",
                                options = listOf("16:9", "9:16", "1:1", "4:5"),
                                selected = imageRatio,
                                onSelect = { imageRatio = it }
                            )
                        }
                        CreatorModule.VIDEO_PROMPT -> {
                            OptionChipGroup(
                                title = "Format",
                                options = listOf("Reel / Short", "YouTube Intro", "Story Scene", "Ad Spot"),
                                selected = videoFormat,
                                onSelect = { videoFormat = it }
                            )
                            OptionChipGroup(
                                title = "Tone",
                                options = listOf("Cinematic", "Energetic", "Friendly", "Emotional"),
                                selected = selectedTone,
                                onSelect = { selectedTone = it }
                            )
                        }
                        CreatorModule.MUSIC -> {
                            OptionChipGroup(
                                title = "Mood / Genre",
                                options = listOf("Lo-Fi", "Motivational", "Romantic", "Rap / Trap", "Acoustic"),
                                selected = musicMood,
                                onSelect = { musicMood = it }
                            )
                            OptionChipGroup(
                                title = "Language",
                                options = listOf("Hinglish", "Hindi", "English"),
                                selected = selectedLanguage,
                                onSelect = { selectedLanguage = it }
                            )
                        }
                        CreatorModule.SOCIAL -> {
                            OptionChipGroup(
                                title = "Platform",
                                options = listOf("Instagram", "YouTube Post", "Facebook", "LinkedIn", "X / Twitter"),
                                selected = socialPlatform,
                                onSelect = { socialPlatform = it }
                            )
                            OptionChipGroup(
                                title = "Tone",
                                options = listOf("Friendly", "Punchy", "Professional", "Funny", "Inspirational"),
                                selected = selectedTone,
                                onSelect = { selectedTone = it }
                            )
                            OptionChipGroup(
                                title = "Language",
                                options = listOf("Hinglish", "Hindi", "English"),
                                selected = selectedLanguage,
                                onSelect = { selectedLanguage = it }
                            )
                        }
                    }

                    // Topic Input + Quick Idea Chips
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it.take(400) },
                        label = { Text(selectedModule.placeholder) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_topic_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedModule.starterIdeas.forEach { idea ->
                            SuggestionChip(
                                onClick = { topic = idea },
                                label = { Text(idea, maxLines = 1) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            previewDraft = null
                            val (summary, instruction) = buildOptionsSummary()
                            onGenerate(selectedModule, topic.trim(), summary, instruction)
                        },
                        enabled = topic.isNotBlank() && !isGenerating,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("creator_generate_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generating...")
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate ${selectedModule.label}", fontWeight = FontWeight.Bold)
                        }
                    }

                    val remainingCreator = (creatorDailyLimit - creatorUsedToday).coerceAtLeast(0)
                    Text(
                        text = if (isProActive) {
                            "Pro active • Aaj bache: $remainingCreator / $creatorDailyLimit"
                        } else {
                            "Free plan • Aaj bache: $remainingCreator / $creatorDailyLimit generations"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (remainingCreator == 0) MaterialTheme.colorScheme.error else extended.mutedText
                        )
                    )

                    // Active Generated Output or Reopened Draft
                    if (activeContent.isNotBlank()) {
                        val (metaSummary, _) = buildOptionsSummary()
                        val exportMeta = previewDraft?.metaSummary?.ifBlank { metaSummary } ?: metaSummary
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, extended.subtleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_output_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (previewDraft != null) "Saved Draft" else "${selectedModule.label} Ready",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = exportMeta,
                                        style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = activeContent,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        lineHeight = 22.sp
                                    )
                                )

                                HorizontalDivider(color = extended.subtleBorder)

                                // Action Row 1: Save, Copy, Share
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (previewDraft == null) {
                                        OutlinedButton(
                                            onClick = {
                                                onSaveDraft(selectedModule, activeTitle, activeContent, metaSummary)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("creator_save_draft_button")
                                        ) {
                                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Save", maxLines = 1)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("CHETI Creator", activeContent))
                                            onCopiedToast()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("creator_copy_button")
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { onShareText(activeContent) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("creator_share_button")
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Share", maxLines = 1)
                                    }
                                }

                                // Action Row 2: Export .md, Export .txt, Send to Chat
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (!isProActive) {
                                                onRequireProExport()
                                                return@OutlinedButton
                                            }
                                            val mdContent = buildString {
                                                appendLine("# $activeTitle")
                                                if (exportMeta.isNotBlank()) appendLine("_${exportMeta}_")
                                                appendLine()
                                                appendLine(activeContent)
                                            }
                                            onExportMarkdown("${safeFileSlug(activeTitle)}.md", mdContent)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("creator_export_md_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isProActive) Icons.Outlined.FileDownload else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(".MD", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (!isProActive) {
                                                onRequireProExport()
                                                return@OutlinedButton
                                            }
                                            val txtContent = "$activeTitle\n$exportMeta\n\n$activeContent"
                                            onExportText("${safeFileSlug(activeTitle)}.txt", txtContent)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("creator_export_txt_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isProActive) Icons.Outlined.Description else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(".TXT", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onSendToChat(activeContent)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("creator_send_chat_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Chat", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Saved Drafts Tab
                    if (drafts.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, extended.subtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    tint = extended.mutedText,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Abhi koi draft saved nahi hai",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Create tab se script, prompt ya caption bana kar Save karo.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                                )
                            }
                        }
                    } else {
                        val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
                        drafts.forEach { draft ->
                            Surface(
                                shape = RoundedCornerShape(15.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, extended.subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = draft.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${draft.moduleLabel} • ${dateFormat.format(Date(draft.createdAt))}",
                                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteDraft(draft.id) },
                                            modifier = Modifier.testTag("creator_delete_draft_button")
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete draft",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = draft.content,
                                        style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                previewDraft = draft
                                                selectedTab = 0
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Open")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val md = "# ${draft.title}\n_${draft.metaSummary}_\n\n${draft.content}"
                                                onExportMarkdown("${safeFileSlug(draft.title)}.md", md)
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(".MD")
                                        }
                                        OutlinedButton(
                                            onClick = { onShareText(draft.content) },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Share")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun OptionChipGroup(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                color = ChetiTheme.extended.mutedText,
                fontWeight = FontWeight.SemiBold
            )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(option) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }
        }
    }
}
