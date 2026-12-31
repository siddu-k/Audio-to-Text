package com.animide.audiototext.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animide.audiototext.AudioToTextApp
import com.animide.audiototext.BuildConfig
import com.animide.audiototext.asr.TinyAsrCatalog
import com.animide.audiototext.asr.TinyAsrNative
import com.animide.audiototext.data.ExportFormat
import com.animide.audiototext.export.formatFileSize
import com.animide.audiototext.ui.components.NeoBackgroundCanvas
import com.animide.audiototext.ui.components.NeoButton
import com.animide.audiototext.ui.components.NeoDialog
import com.animide.audiototext.ui.components.NeoFlatCard
import com.animide.audiototext.ui.components.NeoLanguagePickerDialog
import com.animide.audiototext.ui.components.NeoOptionRowCard
import com.animide.audiototext.ui.theme.NeoTheme
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    app: AudioToTextApp,
    onGoHome: () -> Unit,
    onOpenDownloadLanguage: () -> Unit,
) {
    val context = LocalContext.current
    val colors = NeoTheme.colors
    val scope = rememberCoroutineScope()
    val settings by app.settingsStore.settings.collectAsState()
    val modelState by app.modelManager.state.collectAsState()

    var defaultLangExpanded by remember { mutableStateOf(false) }
    var exportFmtExpanded by remember { mutableStateOf(false) }
    var tempCacheBytes by remember { mutableLongStateOf(app.calculateTempCacheBytes()) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showProDialog by remember { mutableStateOf(false) }

    val selectedLang = TinyAsrCatalog.findLanguage(settings.defaultLanguageCode)

    Box(modifier = Modifier.fillMaxSize()) {
        NeoBackgroundCanvas()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Top bar matching Showcase Panel 8
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Settings",
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onGoHome),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "Home",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // APPEARANCE
            SettingsSectionHeader("Appearance")
            NeoFlatCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = colors.surface,
                borderColor = colors.borderSubtle,
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { app.settingsStore.setDarkTheme(false) }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.LightMode, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Light Theme", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        RadioButton(
                            selected = !settings.isDarkTheme,
                            onClick = { app.settingsStore.setDarkTheme(false) },
                            colors = RadioButtonDefaults.colors(selectedColor = colors.primary),
                        )
                    }
                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { app.settingsStore.setDarkTheme(true) }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Dark Theme", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        RadioButton(
                            selected = settings.isDarkTheme,
                            onClick = { app.settingsStore.setDarkTheme(true) },
                            colors = RadioButtonDefaults.colors(selectedColor = colors.primary),
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // LANGUAGE & MODEL
            SettingsSectionHeader("Language & Model")
            NeoFlatCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = colors.surface,
                borderColor = colors.borderSubtle,
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { defaultLangExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Default Language", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(selectedLang?.name ?: settings.defaultLanguageCode.uppercase(), color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }

                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto Detect Language", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (modelState.hasLid) "TinyLID offline detector ready" else "Downloads 3.7 MB TinyLID model",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                            )
                        }
                        Switch(
                            checked = settings.autoDetectLanguage,
                            onCheckedChange = { enabled ->
                                app.settingsStore.setAutoDetectLanguage(enabled)
                                if (enabled && !modelState.hasLid) {
                                    scope.launch {
                                        runCatching { app.modelManager.ensureAutoDetectModel() }
                                            .onSuccess {
                                                Toast.makeText(context, "TinyLID language detector installed", Toast.LENGTH_SHORT).show()
                                            }
                                            .onFailure {
                                                Toast.makeText(context, "TinyLID download will retry when online", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.primary,
                            ),
                        )
                    }

                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))

                    SettingsArrowRow(
                        icon = Icons.Rounded.FolderZip,
                        title = "Manage Language Models",
                        trailingText = "${modelState.installedLangCodes.size} installed",
                        onClick = onOpenDownloadLanguage,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // STORAGE & EXPORT
            SettingsSectionHeader("Storage & Export")
            NeoFlatCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = colors.surface,
                borderColor = colors.borderSubtle,
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDownloadLanguage)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Model Storage", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.lavenderBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = formatFileSize(modelState.totalStorageBytes),
                                color = colors.primaryDark,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val freed = app.clearTemporaryFiles()
                                tempCacheBytes = app.calculateTempCacheBytes()
                                Toast.makeText(context, "Cleared ${formatFileSize(freed)} of temporary files", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Clear Temporary Files", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(formatFileSize(tempCacheBytes), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { exportFmtExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Default Export Format", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(settings.defaultExportFormat.extension.uppercase(), color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // PRO & ABOUT
            SettingsSectionHeader("About")
            NeoFlatCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = colors.surface,
                borderColor = colors.borderSubtle,
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsArrowRow(
                        icon = Icons.Rounded.WorkspacePremium,
                        title = "Audio to Text Pro",
                        trailingText = "Remove Ads",
                        onClick = { showProDialog = true },
                    )
                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("App Version", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(BuildConfig.VERSION_NAME, color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))
                    SettingsArrowRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "Privacy Policy",
                        onClick = { showPrivacyDialog = true },
                    )
                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))
                    SettingsArrowRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "Ad Privacy & Consent Options",
                        onClick = {
                            val act = context as? Activity
                            if (act != null) {
                                UserMessagingPlatform.showPrivacyOptionsForm(act) { formError ->
                                    if (formError != null) {
                                        Toast.makeText(context, "Consent options not required in your region.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                    )
                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.6f))
                    SettingsArrowRow(
                        icon = Icons.Rounded.Info,
                        title = "About Audio to Text",
                        onClick = { showAboutDialog = true },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (defaultLangExpanded) {
        val list = app.modelManager.installedLanguages().ifEmpty { TinyAsrCatalog.languages.take(15) }
        NeoLanguagePickerDialog(
            title = "Default Language",
            languages = list,
            selectedCode = settings.defaultLanguageCode,
            onSelect = { app.settingsStore.setDefaultLanguage(it.code) },
            onDownloadMore = onOpenDownloadLanguage,
            onDismiss = { defaultLangExpanded = false },
        )
    }

    if (exportFmtExpanded) {
        NeoDialog(
            title = "Default Export Format",
            icon = Icons.Rounded.Description,
            onDismiss = { exportFmtExpanded = false },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExportFormat.entries.forEach { fmt ->
                    NeoOptionRowCard(
                        title = fmt.label,
                        icon = if (fmt == ExportFormat.SRT) Icons.Rounded.Subtitles else Icons.Rounded.Description,
                        selected = fmt == settings.defaultExportFormat,
                        onClick = {
                            app.settingsStore.setDefaultExportFormat(fmt)
                            exportFmtExpanded = false
                        },
                    )
                }
            }
        }
    }

    if (showProDialog) {
        ProFeaturesDialog(onDismiss = { showProDialog = false })
    }

    if (showPrivacyDialog) {
        NeoDialog(
            title = "Privacy Policy",
            icon = Icons.Rounded.PrivacyTip,
            onDismiss = { showPrivacyDialog = false },
        ) {
            Text(
                text = "Audio to Text processes all audio, video, and live microphone recordings 100% locally on your Android device using the offline TinyASR engine.\n\n" +
                    "• Your recordings and transcripts are never uploaded to external servers.\n" +
                    "• Network access is used solely to download TinyASR language packs you request from Hugging Face and to load non-intrusive banner ads via Google AdMob.",
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(18.dp))
            NeoButton(
                text = "Close",
                isPrimary = true,
                onClick = { showPrivacyDialog = false },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showAboutDialog) {
        val nativeVer = if (TinyAsrNative.isAvailable()) "v${TinyAsrNative.nativeVersion()} (Native JNI Ready)" else "Unavailable"
        NeoDialog(
            title = "About Audio to Text",
            icon = Icons.Rounded.Info,
            onDismiss = { showAboutDialog = false },
        ) {
            Text(
                text = "Audio to Text v${BuildConfig.VERSION_NAME}\n\n" +
                    "Offline Speech Recognition Engine: TinyASR $nativeVer (Apache License 2.0, TelegramMessenger/TinyASR & dkaraush/tinyasr)\n" +
                    "Voice Activity Detection: Silero VAD (MIT License)\n\n" +
                    "Built with native Kotlin, Jetpack Compose, and Rust JNI.",
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(18.dp))
            NeoButton(
                text = "Close",
                isPrimary = true,
                onClick = { showAboutDialog = false },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        color = NeoTheme.colors.primary,
        fontSize = 14.5.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsArrowRow(
    icon: ImageVector,
    title: String,
    trailingText: String? = null,
    onClick: () -> Unit,
) {
    val colors = NeoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}
