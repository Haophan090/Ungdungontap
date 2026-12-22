package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.AiryCard
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.formatDurationSeconds
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.CalculatorMode
import com.example.util.StreakReminderScheduler
import com.example.util.TapSoundManager
import com.example.util.TapSoundStyle
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.UiScalePreset
import com.example.ui.theme.fontFamilyFor
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    displayName: String,
    email: String?,
    isGuest: Boolean,
    selectedGrade: Int,
    tapSoundStyle: TapSoundStyle,
    hapticEnabled: Boolean,
    defaultShuffle: Boolean,
    defaultDurationMinutes: Int,
    calculatorMode: CalculatorMode = CalculatorMode.SCIENTIFIC,
    totalAnswered: Int,
    totalWrong: Int,
    starredCount: Int,
    wrongBankCount: Int = 0,
    offlineCount: Int,
    streakDays: Int = 0,
    bestStreakDays: Int = 0,
    studiedToday: Boolean = false,
    streakReminderEnabled: Boolean = false,
    onlineStatusEnabled: Boolean = true,
    onBack: () -> Unit,
    onSelectSoundStyle: (TapSoundStyle) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleDefaultShuffle: (Boolean) -> Unit,
    onToggleOnlineStatus: (Boolean) -> Unit = {},
    onSelectDefaultDuration: (Int) -> Unit,
    onSelectCalculatorMode: (CalculatorMode) -> Unit = {},
    onToggleStreakReminder: (Boolean) -> Unit = {},
    onStartStarredReview: () -> Unit,
    onStartWrongReview: () -> Unit = {},
    onClearWrongQuestions: () -> Unit = {},
    onOpenReferenceLibrary: () -> Unit = {},
    onOpenOfflineLibrary: () -> Unit,
    onOpenGradePicker: () -> Unit,
    onResetStats: () -> Unit,
    customWebBankUrl: String = "",
    onSaveCustomWebBankUrl: (String) -> Unit = {},
    onOpenWebPortal: () -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    accentColor: AppAccentColor = AppAccentColor.BLUE,
    fontOption: AppFontOption = AppFontOption.BE_VIETNAM_PRO,
    uiScalePreset: UiScalePreset = UiScalePreset.DEFAULT,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSelectAccentColor: (AppAccentColor) -> Unit = {},
    onSelectFontOption: (AppFontOption) -> Unit = {},
    onSelectUiScalePreset: (UiScalePreset) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showResetDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleStreakReminder(true)
            StreakReminderScheduler.postStreakNotification(context, streakDays, studiedToday)
        } else {
            Toast.makeText(
                context,
                "Cần cấp quyền Thông báo để nhận lời nhắc 7:00 sáng mỗi ngày.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Built-in Pomodoro focus timer utility
    var pomoTargetMinutes by remember { mutableIntStateOf(25) }
    var pomoRemainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var pomoRunning by remember { mutableStateOf(false) }

    LaunchedEffect(pomoRunning) {
        while (pomoRunning && pomoRemainingSeconds > 0) {
            delay(1000L)
            pomoRemainingSeconds -= 1
            if (pomoRemainingSeconds == 0) {
                pomoRunning = false
                TapSoundManager.playStyle(TapSoundStyle.BUBBLE)
            }
        }
    }

    val totalCorrect = (totalAnswered - totalWrong).coerceAtLeast(0)
    val accuracy = if (totalAnswered == 0) 0f else (totalCorrect.toFloat() / totalAnswered.toFloat()).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            onBack()
                        },
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                    Column {
                        Text("Cài đặt & Tiện ích", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Âm thanh, thống kê tài khoản & công cụ học tập",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Account & Study Statistics Card
            item {
                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGuest) "Chế độ Khách" else displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = email ?: "Chưa đăng nhập Google • Lớp $selectedGrade",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SoftPillBadge(
                                text = "Lớp $selectedGrade",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SettingsStatBox("Đã làm", "$totalAnswered", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            SettingsStatBox("Câu sai", "$totalWrong", MaterialTheme.colorScheme.error, Modifier.weight(1f))
                            SettingsStatBox("Cần ôn (★)", "$starredCount", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                        }

                        if (totalAnswered > 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Tỉ lệ trả lời đúng", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        "${(accuracy * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { accuracy },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    onStartStarredReview()
                                },
                                enabled = starredCount > 0,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_review_starred_button")
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ôn câu gắn sao", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    showResetDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Đặt lại")
                            }
                        }

                        // Auto-collected Wrong Questions quick review row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    onStartWrongReview()
                                },
                                enabled = wrongBankCount > 0,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_review_wrong_button")
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Luyện câu làm sai ($wrongBankCount)", maxLines = 1)
                            }
                            if (wrongBankCount > 0) {
                                OutlinedButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        onClearWrongQuestions()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Xoá")
                                }
                            }
                        }
                    }
                }
            }

            // Appearance: Light/Dark/System, 8 Accent Button Colors, 12 Famous Fonts, Animated UI Scale
            item(key = "settings_appearance_card") {
                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    "Giao diện, Màu nút, Phông chữ & Tỉ lệ",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Tùy chỉnh trực tiếp với hiệu ứng mượt mà",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Theme Mode: System / Light / Dark
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Chế độ sáng / tối", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = themeMode == mode,
                                        onClick = {
                                            TapSoundManager.playCurrent()
                                            onSelectThemeMode(mode)
                                        },
                                        label = { Text(mode.label, maxLines = 1) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_theme_${mode.id}")
                                    )
                                }
                            }
                        }

                        // 8 Accent / Button Colors
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Màu nút bấm ứng dụng (${accentColor.label})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AppAccentColor.entries.forEach { swatch ->
                                    val selected = accentColor == swatch
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(swatch.lightPrimary)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                                else Color.Black.copy(alpha = 0.1f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                TapSoundManager.playCurrent()
                                                onSelectAccentColor(swatch)
                                            }
                                            .testTag("settings_accent_${swatch.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = swatch.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // UI Scale Presets (animates button/text/element sizes inside app)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    "Phóng to / Thu nhỏ nút bấm (${uiScalePreset.label})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                "Tỉ lệ hoạt ảnh nút bấm & chữ — không làm lệch khung màn hình",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                UiScalePreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = uiScalePreset == preset,
                                        onClick = {
                                            TapSoundManager.playCurrent()
                                            onSelectUiScalePreset(preset)
                                        },
                                        label = { Text(preset.label, maxLines = 1) },
                                        modifier = Modifier.testTag("settings_scale_${preset.id}")
                                    )
                                }
                            }
                        }

                        // 12 Famous Google Fonts Selector
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.FormatSize, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    "12 Phông chữ nổi tiếng (${fontOption.displayName})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                maxItemsInEachRow = 2
                            ) {
                                AppFontOption.entries.forEach { option ->
                                    val selected = fontOption == option
                                    val previewFamily = remember(option) { fontFamilyFor(option) }
                                    Surface(
                                        onClick = {
                                            TapSoundManager.playCurrent()
                                            onSelectFontOption(option)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth(0.48f)
                                            .testTag("settings_font_${option.id}")
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                            Text(
                                                text = option.displayName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = previewFamily,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                maxLines = 1
                                            )
                                            Text(
                                                text = option.styleTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Study Streak & 7:00 AM Daily Phone Notification Card
            item {
                AiryCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Chuỗi ngày học",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Chuỗi ngày ôn tập: $streakDays ngày",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Kỷ lục: $bestStreakDays ngày • " +
                                        if (studiedToday) "Hôm nay bạn đã hoàn thành bài!" else "Làm 1 bài hôm nay để nối chuỗi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Thông báo mỗi ngày lúc 7:00 sáng", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("Gửi nhắc nhở giữ chuỗi Streak về điện thoại lúc 07:00", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = streakReminderEnabled,
                                onCheckedChange = { wantEnable ->
                                    TapSoundManager.playCurrent()
                                    if (!wantEnable) {
                                        onToggleStreakReminder(false)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !StreakReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onToggleStreakReminder(true)
                                    }
                                },
                                modifier = Modifier.testTag("settings_streak_reminder_switch")
                            )
                        }

                        if (streakReminderEnabled) {
                            OutlinedButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !StreakReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        StreakReminderScheduler.postStreakNotification(context, streakDays, studiedToday)
                                        Toast.makeText(context, "Đã gửi thông báo mẫu lên thanh trạng thái!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Gửi thử thông báo 7:00 sáng ngay")
                            }
                        }
                    }
                }
            }

            // Button Tap Sound Effects Section
            item {
                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    "Âm thanh nhấn nút bấm",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Chạm để chọn và nghe thử ngay",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        TapSoundStyle.entries.forEach { style ->
                            val selected = tapSoundStyle == style
                            val icon = when (style) {
                                TapSoundStyle.OFF -> Icons.AutoMirrored.Rounded.VolumeOff
                                TapSoundStyle.WOOD -> Icons.AutoMirrored.Rounded.VolumeUp
                                TapSoundStyle.KEYBOARD -> Icons.Rounded.Keyboard
                                TapSoundStyle.BUBBLE -> Icons.Rounded.BubbleChart
                                TapSoundStyle.SOFT_CHIME -> Icons.Rounded.VolumeUp
                            }
                            Surface(
                                onClick = { onSelectSoundStyle(style) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sound_style_${style.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onSelectSoundStyle(style) }
                                    )
                                    Icon(
                                        icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(style.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text(style.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (style != TapSoundStyle.OFF) {
                                        IconButton(onClick = { TapSoundManager.playStyle(style) }) {
                                            Icon(
                                                Icons.Rounded.PlayArrow,
                                                contentDescription = "Nghe thử ${style.label}",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Convenient Study Utilities
            item {
                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "Tiện ích học tập tiện lợi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Rung nhẹ khi chạm", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("Phản hồi xúc giác khi chọn đáp án & gắn sao", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = hapticEnabled,
                                onCheckedChange = {
                                    TapSoundManager.playCurrent()
                                    onToggleHaptic(it)
                                },
                                modifier = Modifier.testTag("settings_haptic_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Mặc định trộn đề & đáp án", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("Tự động bật đảo câu khi vào luyện tập", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = defaultShuffle,
                                onCheckedChange = {
                                    TapSoundManager.playCurrent()
                                    onToggleDefaultShuffle(it)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Hiển thị trạng thái Online (Hiện hoạt)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("Cho phép bạn bè thấy bạn đang online trên ứng dụng", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = onlineStatusEnabled,
                                onCheckedChange = {
                                    TapSoundManager.playCurrent()
                                    onToggleOnlineStatus(it)
                                },
                                modifier = Modifier.testTag("settings_online_status_switch")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("Thời gian thi thử mặc định", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(10, 15, 30, 45, 50).forEach { mins ->
                                    FilterChip(
                                        selected = defaultDurationMinutes == mins,
                                        onClick = {
                                            TapSoundManager.playCurrent()
                                            onSelectDefaultDuration(mins)
                                        },
                                        label = { Text("$mins phút") }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    onOpenOfflineLibrary()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Offline ($offlineCount)", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    onOpenGradePicker()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Đổi lớp $selectedGrade", maxLines = 1)
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onOpenReferenceLibrary()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Mở Bảng tuần hoàn & Sổ tay công thức", maxLines = 1)
                        }
                    }
                }
            }

            // Default In-Quiz Calculator Type Picker with functional descriptions
            item {
                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    "Loại máy tính cầm tay khi làm bài",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Chọn loại máy tính mặc định cho các lần làm bài tiếp theo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        CalculatorMode.entries.forEach { option ->
                            val selected = calculatorMode == option
                            Surface(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    onSelectCalculatorMode(option)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_calc_mode_${option.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = {
                                            TapSoundManager.playCurrent()
                                            onSelectCalculatorMode(option)
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(option.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                        Text(option.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Zero-Storage Centralized Web Question Bank Link Card
            item {
                var webUrlDraft by remember(customWebBankUrl) { mutableStateOf(customWebBankUrl) }
                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    "Link web tổng hợp câu hỏi (0 KB bộ nhớ)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Truy cập trực tiếp từ đường link web hoặc file JSON trên mạng mà không tải về máy.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = webUrlDraft,
                            onValueChange = { webUrlDraft = it },
                            singleLine = true,
                            label = { Text("Đường link đề web (HTTPS)") },
                            placeholder = { Text("https://khoahoc.vietjack.com/ hoặc link .json") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_web_bank_url_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    onSaveCustomWebBankUrl(webUrlDraft)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_save_web_url_button")
                            ) {
                                Text("Lưu link", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    if (webUrlDraft.trim() != customWebBankUrl.trim()) {
                                        onSaveCustomWebBankUrl(webUrlDraft)
                                    }
                                    onOpenWebPortal()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_open_web_portal_button")
                            ) {
                                Text("Mở Web", maxLines = 1)
                            }
                            if (customWebBankUrl.isNotBlank() || webUrlDraft.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        webUrlDraft = ""
                                        onSaveCustomWebBankUrl("")
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Xoá", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Built-in Pomodoro Focus Timer Utility
            item {
                AiryCard(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Đồng hồ tập trung Pomodoro",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDurationSeconds(pomoRemainingSeconds),
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        if (pomoRemainingSeconds == 0) pomoRemainingSeconds = pomoTargetMinutes * 60
                                        pomoRunning = !pomoRunning
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        if (pomoRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (pomoRunning) "Tạm dừng" else "Bắt đầu")
                                }
                                IconButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        pomoRunning = false
                                        pomoRemainingSeconds = pomoTargetMinutes * 60
                                    }
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Đặt lại đồng hồ")
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5 to "Nghỉ 5p", 15 to "Ôn nhanh 15p", 25 to "Tập trung 25p").forEach { (mins, lbl) ->
                                FilterChip(
                                    selected = pomoTargetMinutes == mins,
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        pomoRunning = false
                                        pomoTargetMinutes = mins
                                        pomoRemainingSeconds = mins * 60
                                    },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Đặt lại thống kê?") },
            text = { Text("Số câu đã làm và số câu sai sẽ về 0. Danh sách câu gắn sao (★) vẫn được giữ nguyên.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetStats()
                    }
                ) { Text("Đặt lại") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Huỷ") }
            }
        )
    }
}

@Composable
private fun SettingsStatBox(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
