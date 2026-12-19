package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ChatPersona
import com.example.data.model.ChetiAccentTheme
import com.example.data.model.CompanionSettings
import com.example.data.model.GeminiModel
import com.example.data.model.ReplyLanguage
import com.example.data.model.SubscriptionState
import com.example.data.model.VoiceSettings
import com.example.ui.theme.ChetiTheme
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    currentSettings: AppSettings,
    voiceSettings: VoiceSettings,
    companionSettings: CompanionSettings = CompanionSettings(),
    memoryCount: Int = 0,
    userEmail: String?,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onOpenStudio: () -> Unit = onOpenVoiceSettings,
    onOpenMemory: () -> Unit = {},
    onToggleAutoSpeak: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onDeleteAllChats: () -> Unit,
    onSignOut: () -> Unit,
    subscriptionState: SubscriptionState = SubscriptionState(),
    onOpenSubscription: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = ChetiTheme.extended

    var userName by remember(currentSettings) { mutableStateOf(currentSettings.userName) }
    var selectedModel by remember(currentSettings) { mutableStateOf(currentSettings.model) }
    var selectedPersona by remember(currentSettings) { mutableStateOf(currentSettings.persona) }
    var selectedLang by remember(currentSettings) { mutableStateOf(currentSettings.replyLanguage) }
    var selectedAccent by remember(currentSettings) { mutableStateOf(currentSettings.accentTheme) }
    var temperature by remember(currentSettings) { mutableFloatStateOf(currentSettings.temperature) }
    var fontSizeSp by remember(currentSettings) { mutableFloatStateOf(currentSettings.messageFontSizeSp) }
    var speechRate by remember(currentSettings) { mutableFloatStateOf(currentSettings.speechRate) }
    var customPrompt by remember(currentSettings) { mutableStateOf(currentSettings.customSystemPrompt) }
    var darkTheme by remember(currentSettings) { mutableStateOf(currentSettings.darkTheme) }

    var confirmDeleteArmed by remember { mutableStateOf(false) }
    LaunchedEffect(confirmDeleteArmed) {
        if (confirmDeleteArmed) {
            delay(4000)
            confirmDeleteArmed = false
        }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                )
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_settings_button")) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Settings band karo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = extended.subtleBorder)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Connected Account & AI Status
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = null,
                            tint = extended.success,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Firebase AI & Cloud Sync active",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = userEmail?.let { "Account: $it" }
                                    ?: "Koi API key nahi chahiye — direct Gemini connected hai.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = extended.mutedText
                                )
                            )
                        }
                    }
                }

                // Discreet Subscription & Plan Status Row
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (subscriptionState.isProActive) {
                        Color(0xFFF5B014).copy(alpha = if (extended.isDark) 0.14f else 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (subscriptionState.isProActive) {
                            Color(0xFFF5B014).copy(alpha = 0.55f)
                        } else {
                            extended.subtleBorder
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenSubscription)
                        .testTag("settings_subscription_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFF5B014), Color(0xFFFF7A18))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "Subscription Plan",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = subscriptionState.statusLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = if (subscriptionState.isProActive) {
                                    "Manage, refresh ya billing support"
                                } else {
                                    "UPI • Cards • NetBanking — Pro plans dekho"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = extended.mutedText
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Manage plan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Owner & Official Support Card (prominently visible in main Settings)
                OwnerAndSupportCard()

                // Name Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel("Aapka Naam")
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it.take(60) },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        placeholder = { Text("Jaise: Rahul, Priya...") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_name_input")
                    )
                }

                HorizontalDivider(color = extended.subtleBorder)

                // Accent Theme Swatches
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Accent Color Theme")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ChetiAccentTheme.entries.forEach { theme ->
                            val isSelected = selectedAccent == theme
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedAccent = theme }
                                    .padding(vertical = 4.dp)
                                    .testTag("accent_swatch_${theme.key}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(theme.startHex), Color(theme.endHex))
                                            )
                                        )
                                        .then(
                                            if (isSelected) Modifier.border(
                                                2.5.dp,
                                                MaterialTheme.colorScheme.onSurface,
                                                CircleShape
                                            ) else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "${theme.label} selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = theme.label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface
                                        else extended.mutedText,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }
                        }
                    }
                }

                // Message Font Size
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Message Font Size")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            13f to "Chhota (13)",
                            15f to "Normal (15)",
                            17f to "Bada (17)",
                            19f to "XL (19)"
                        ).forEach { (sizeVal, label) ->
                            FilterChip(
                                selected = fontSizeSp == sizeVal,
                                onClick = { fontSizeSp = sizeVal },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Hindi Female Voice System Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenStudio() }
                                .padding(vertical = 2.dp)
                                .testTag("open_voice_settings_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                val activeStyle = companionSettings.styleFor(voiceSettings.gender)
                                Text(
                                    text = "Personality & Voice Studio (24 Voices)",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Text(
                                    text = "${activeStyle.name} • ${companionSettings.personalityMode.label} • Att ${companionSettings.attitudeLevel}%",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = extended.mutedText
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Voice Studio kholo",
                                tint = extended.mutedText
                            )
                        }
                        HorizontalDivider(color = extended.subtleBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenMemory() }
                                .padding(vertical = 2.dp)
                                .testTag("open_memory_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Personal Memory & Private Mode",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Text(
                                    text = if (companionSettings.privateMode) {
                                        "Private Mode ON • memory hidden"
                                    } else {
                                        "$memoryCount saved • Memory ${if (companionSettings.memoryEnabled) "ON" else "OFF"}"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = extended.mutedText
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Memory manager kholo",
                                tint = extended.mutedText
                            )
                        }
                        HorizontalDivider(color = extended.subtleBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto Speak",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Text(
                                    text = "Har naye jawab ko apne aap padho",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = extended.mutedText
                                    )
                                )
                            }
                            Switch(
                                checked = voiceSettings.autoSpeak,
                                onCheckedChange = { onToggleAutoSpeak() },
                                modifier = Modifier.testTag("settings_auto_speak_switch")
                            )
                        }
                    }
                }

                HorizontalDivider(color = extended.subtleBorder)

                // Model Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Model Chuno")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GeminiModel.entries.forEach { model ->
                            FilterChip(
                                selected = selectedModel == model,
                                onClick = { selectedModel = model },
                                label = { Text(model.shortLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                    Text(
                        text = selectedModel.description,
                        style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                    )
                }

                // Smart Persona Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("AI Persona Mode")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChatPersona.entries.forEach { persona ->
                            FilterChip(
                                selected = selectedPersona == persona,
                                onClick = { selectedPersona = persona },
                                label = { Text(persona.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                    Text(
                        text = selectedPersona.shortHint,
                        style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                    )
                }

                // Reply Language Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Jawab ki Bhasha")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReplyLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLang == lang,
                                onClick = { selectedLang = lang },
                                label = { Text(lang.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Creativity / Temperature Slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel("Creativity (Temperature)")
                        Text(
                            text = String.format(Locale.US, "%.1f", temperature),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                    Slider(
                        value = temperature,
                        onValueChange = { temperature = (it * 10f).toInt() / 10f },
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("temperature_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Accurate (0.0)",
                            style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                        )
                        Text(
                            text = "Creative (1.5)",
                            style = MaterialTheme.typography.labelSmall.copy(color = extended.mutedText)
                        )
                    }
                }

                // Dark / Light Theme Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, extended.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (darkTheme) "Dark theme chalu hai" else "Light theme chalu hai",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = "Neon dark ya clean light",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = extended.mutedText
                                )
                            )
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = { darkTheme = it },
                            modifier = Modifier.testTag("theme_toggle_switch")
                        )
                    }
                }

                // Custom Personality Prompt
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel("Custom Personality / Instructions")
                    OutlinedTextField(
                        value = customPrompt,
                        onValueChange = { customPrompt = it.take(2000) },
                        minLines = 3,
                        maxLines = 5,
                        placeholder = {
                            Text("Jaise: Hamesha funny style mein aur chhote bullets mein samjhao...")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_prompt_input")
                    )
                }

                HorizontalDivider(color = extended.subtleBorder)

                // JSON Chat Backup & Restore
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Chats Backup & Restore (JSON)")
                    Text(
                        text = "Apni saari chats file mein export ya restore karo.",
                        style = MaterialTheme.typography.bodySmall.copy(color = extended.mutedText)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportBackup,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup")
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }

                // Sign Out Button
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, extended.subtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Google account se Sign Out")
                }

                // Delete All Chats (Double-Tap Confirm)
                OutlinedButton(
                    onClick = {
                        if (confirmDeleteArmed) {
                            confirmDeleteArmed = false
                            onDeleteAllChats()
                        } else {
                            confirmDeleteArmed = true
                        }
                    },
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (confirmDeleteArmed) extended.errorContainer
                        else Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_all_chats_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (confirmDeleteArmed) "Pakka? Dobara tap karo!"
                        else "Saari chats hatao"
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            HorizontalDivider(color = extended.subtleBorder)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(selectedAccent.startHex), Color(selectedAccent.endHex))
                            )
                        )
                        .clickable {
                            onSave(
                                AppSettings(
                                    userName = userName.trim().ifBlank { "Dost" },
                                    model = selectedModel,
                                    replyLanguage = selectedLang,
                                    temperature = temperature,
                                    customSystemPrompt = customPrompt.trim(),
                                    darkTheme = darkTheme,
                                    accentTheme = selectedAccent,
                                    persona = selectedPersona,
                                    messageFontSizeSp = fontSizeSp,
                                    speechRate = speechRate
                                )
                            )
                        }
                        .testTag("save_settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Save karo",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerAndSupportCard() {
    val context = LocalContext.current
    val extended = ChetiTheme.extended
    val ownerName = stringResource(id = R.string.app_owner_name)
    val supportEmail = stringResource(id = R.string.support_email)
    val emailSubject = stringResource(id = R.string.support_email_subject)
    val ownerGold = Color(0xFFF5B014)
    val ownerSaffron = Color(0xFFFF7A18)
    val ownerNavy = Color(0xFF0A1428)

    val openSupportEmail: () -> Unit = {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$supportEmail")
            putExtra(Intent.EXTRA_SUBJECT, emailSubject)
            putExtra(
                Intent.EXTRA_TEXT,
                "Namaste $ownerName,\n\nMujhe CHETI AI app mein yeh madad / problem aa rahi hai:\n\n"
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canHandle = intent.resolveActivity(context.packageManager) != null
        val launched = canHandle && runCatching {
            context.startActivity(Intent.createChooser(intent, "Support email bhejo"))
        }.isSuccess
        if (!launched) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("CHETI AI Support Email", supportEmail))
            Toast.makeText(
                context,
                "Email app nahi mila — $supportEmail copy ho gaya!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (extended.isDark) ownerNavy else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.linearGradient(listOf(ownerGold, ownerSaffron, ownerGold.copy(alpha = 0.55f)))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_support_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Custom Luxury PJ Monogram Logo
                Image(
                    painter = painterResource(id = R.drawable.img_owner_logo_1797618031856),
                    contentDescription = "$ownerName Owner Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(listOf(ownerGold, ownerSaffron)),
                            shape = RoundedCornerShape(16.dp)
                        )
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "OWNER & CREATOR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (extended.isDark) ownerGold else Color(0xFFB36B00),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = ownerName,
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = if (extended.isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified Owner",
                            tint = ownerGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "CHETI AI — App Owner & Support",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (extended.isDark) Color(0xFFC8D3E8) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            HorizontalDivider(
                color = ownerGold.copy(alpha = if (extended.isDark) 0.28f else 0.35f)
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "For support, feedback, or issues, email:",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (extended.isDark) Color(0xFFD5DEF0) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = supportEmail,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (extended.isDark) ownerGold else Color(0xFF9E5A00),
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = openSupportEmail)
                        .padding(vertical = 4.dp)
                        .testTag("support_email_text")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = openSupportEmail,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ownerGold,
                        contentColor = Color(0xFF1A1200)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("support_email_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Email,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mail Bhejo", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("CHETI AI Support Email", supportEmail))
                        Toast.makeText(context, "Support email copy ho gaya!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ownerGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("copy_support_email_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Support email copy karo",
                        tint = if (extended.isDark) ownerGold else Color(0xFF9E5A00),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Copy",
                        color = if (extended.isDark) ownerGold else Color(0xFF9E5A00),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    )
}
