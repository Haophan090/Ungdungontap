package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream

data class PresetAvatarSpec(
    val id: String,
    val label: String,
    val emoji: String,
    val topColor: Color,
    val bottomColor: Color,
    val accentColor: Color
)

object AvatarCatalog {
    val presets: List<PresetAvatarSpec> = listOf(
        PresetAvatarSpec("preset_1", "Cú học giả", "🦉", Color(0xFF3B82F6), Color(0xFF1D4ED8), Color(0xFFFDE68A)),
        PresetAvatarSpec("preset_2", "Mèo phi hành", "🐱", Color(0xFF8B5CF6), Color(0xFF4C1D95), Color(0xFFC4B5FD)),
        PresetAvatarSpec("preset_3", "Cáo thông minh", "🦊", Color(0xFFF97316), Color(0xFFC2410C), Color(0xFFFFEDD5)),
        PresetAvatarSpec("preset_4", "Sư tử vàng", "🦁", Color(0xFFF59E0B), Color(0xFFB45309), Color(0xFFFEF3C7)),
        PresetAvatarSpec("preset_5", "Gấu trúc", "🐼", Color(0xFF10B981), Color(0xFF047857), Color(0xFFD1FAE5)),
        PresetAvatarSpec("preset_6", "Thỏ san hô", "🐰", Color(0xFFFB7185), Color(0xFFBE123C), Color(0xFFFFE4E6)),
        PresetAvatarSpec("preset_7", "Sói bạc", "🐺", Color(0xFF6366F1), Color(0xFF312E81), Color(0xFFE0E7FF)),
        PresetAvatarSpec("preset_8", "Chim cánh cụt", "🐧", Color(0xFF06B6D4), Color(0xFF0E7490), Color(0xFFCFFAFE)),
        PresetAvatarSpec("preset_9", "Gấu mật", "🐻", Color(0xFFA16207), Color(0xFF713F12), Color(0xFFFEF9C3)),
        PresetAvatarSpec("preset_10", "Shiba năng động", "🐶", Color(0xFF14B8A6), Color(0xFF0F766E), Color(0xFFCCFBF1)),
        PresetAvatarSpec("preset_11", "Koala xanh", "🐨", Color(0xFF64748B), Color(0xFF334155), Color(0xFFE2E8F0)),
        PresetAvatarSpec("preset_12", "Đại bàng đỏ", "🦅", Color(0xFFEF4444), Color(0xFF991B1B), Color(0xFFFEE2E2))
    )

    fun find(id: String?): PresetAvatarSpec? = presets.firstOrNull { it.id == id }

    fun saveCustomAvatar(context: Context, uri: Uri): String? = runCatching {
        val resolver = context.contentResolver
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
        saveCustomAvatarBitmap(context, raw)
    }.getOrNull()

    fun saveCustomAvatarBitmap(context: Context, bitmap: Bitmap): String? = runCatching {
        val maxDim = 512
        val scale = (maxDim.toFloat() / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
        val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) else bitmap
        val outFile = File(context.filesDir, "custom_avatar_${System.currentTimeMillis()}.jpg")
        // Clean up older avatar files
        context.filesDir.listFiles { f -> f.name.startsWith("custom_avatar_") }?.forEach { it.delete() }
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
        }
        outFile.absolutePath
    }.getOrNull()
}

@Composable
fun UserAvatarView(
    displayName: String,
    avatarId: String = "google",
    googlePhotoUrl: String? = null,
    localPhotoPath: String? = null,
    size: Dp = 44.dp,
    showOnlineBadge: Boolean = false,
    isOnline: Boolean = false,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    modifier: Modifier = Modifier
) {
    val preset = remember(avatarId) { AvatarCatalog.find(avatarId) }
    val localFile = remember(localPhotoPath) {
        if (!localPhotoPath.isNullOrBlank()) File(localPhotoPath).takeIf { it.exists() } else null
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    brush = if (preset != null) {
                        Brush.linearGradient(listOf(preset.topColor, preset.bottomColor))
                    } else {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    }
                )
                .border(1.5.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            when {
                avatarId == "photo" && localFile != null -> {
                    AsyncImage(
                        model = localFile,
                        contentDescription = "Ảnh đại diện của $displayName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                preset != null -> {
                    IllustratedPresetAvatar(spec = preset)
                }

                !googlePhotoUrl.isNullOrBlank() -> {
                    AsyncImage(
                        model = googlePhotoUrl,
                        contentDescription = "Ảnh đại diện Google của $displayName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    val initial = displayName.trim().take(1).uppercase()
                    if (initial.isNotEmpty()) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "Ảnh đại diện",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(size * 0.65f)
                        )
                    }
                }
            }
        }

        if (showOnlineBadge) {
            val dotSize = (size * 0.28f).coerceIn(10.dp, 16.dp)
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(if (isOnline) Color(0xFF22C55E) else Color(0xFF94A3B8))
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
private fun IllustratedPresetAvatar(spec: PresetAvatarSpec) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawDecorativeAvatarBackdrop(spec)
        }
        Text(
            text = spec.emoji,
            fontSize = androidx.compose.ui.unit.TextUnit.Unspecified,
            style = MaterialTheme.typography.titleLarge
        )
    }
}

private fun DrawScope.drawDecorativeAvatarBackdrop(spec: PresetAvatarSpec) {
    val w = size.width
    val h = size.height
    // Subtle glowing arc highlight at top
    drawCircle(
        color = spec.accentColor.copy(alpha = 0.28f),
        radius = w * 0.42f,
        center = Offset(w * 0.25f, h * 0.22f)
    )
    // Soft wave accent near bottom
    val wave = Path().apply {
        moveTo(0f, h * 0.72f)
        quadraticTo(w * 0.5f, h * 0.56f, w, h * 0.78f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(wave, color = Color.White.copy(alpha = 0.16f))
    // Tiny sparkle dot
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(w * 0.72f, h * 0.16f),
        size = Size(w * 0.11f, h * 0.11f)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvatarPickerContent(
    displayName: String,
    currentAvatarId: String,
    googlePhotoUrl: String?,
    localPhotoPath: String?,
    onSelectPreset: (String) -> Unit,
    onUseGoogleDefault: () -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatarView(
                displayName = displayName,
                avatarId = currentAvatarId,
                googlePhotoUrl = googlePhotoUrl,
                localPhotoPath = localPhotoPath,
                size = 64.dp,
                showOnlineBadge = true,
                isOnline = true
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Chọn ảnh Google, 12 nhân vật có sẵn, tải ảnh lên hoặc chụp ảnh mới.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPickFromGallery,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tải ảnh", maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = onTakePhoto,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Chụp ảnh", maxLines = 1, softWrap = false)
            }
        }

        if (!googlePhotoUrl.isNullOrBlank()) {
            Surface(
                onClick = onUseGoogleDefault,
                shape = RoundedCornerShape(12.dp),
                color = if (currentAvatarId == "google") MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(
                    width = if (currentAvatarId == "google") 2.dp else 1.dp,
                    color = if (currentAvatarId == "google") MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "Dùng ảnh Google mặc định",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    if (currentAvatarId == "google") {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Text(
            text = "12 ảnh đại diện có sẵn",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 4
        ) {
            AvatarCatalog.presets.forEach { preset ->
                val selected = currentAvatarId == preset.id
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectPreset(preset.id) }
                        .padding(4.dp)
                ) {
                    Box {
                        UserAvatarView(
                            displayName = preset.label,
                            avatarId = preset.id,
                            size = 52.dp,
                            borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Đang chọn",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .align(Alignment.BottomEnd)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = preset.label.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
