package com.example.chat

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.util.TapSoundManager
import kotlinx.coroutines.launch
import java.io.File

/**
 * Reusable animated sticker image backed by the shared Coil GIF/WebP ImageLoader.
 * Reads from local cache when downloaded so it uses 0 KB mobile data.
 */
@Composable
fun AnimatedStickerView(
    sticker: StickerItem,
    modifier: Modifier = Modifier,
    allowRemoteFallback: Boolean = false
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { StickerDownloadManager.imageLoader(context) }
    val localFile = remember(sticker.id, sticker.localPath, sticker.packId) {
        StickerDownloadManager.localFileFor(context, sticker)
    }
    val modelData: Any? = when {
        localFile != null -> localFile
        allowRemoteFallback && sticker.remoteUrl.startsWith("https://") -> sticker.remoteUrl
        else -> null
    }

    if (modelData != null) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(modelData)
                .crossfade(true)
                .build(),
            imageLoader = imageLoader,
            contentDescription = sticker.label,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(text = sticker.fallbackEmoji, fontSize = 36.sp)
        }
    }
}

/**
 * Shared animated sticker picker panel for both Friend Chat and Chess Game.
 * Enforces on-demand pack download (data-saving) plus custom device/GIF sticker import.
 */
@Composable
fun StickerPackPickerPanel(
    initialPackId: String = "frog_meme",
    onSelectSticker: (StickerItem) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        StickerDownloadManager.ensureInitialized(context)
    }

    val downloadedPacks by StickerDownloadManager.downloadedPacks.collectAsStateWithLifecycle()
    val downloadProgress by StickerDownloadManager.downloadProgress.collectAsStateWithLifecycle()
    val customStickers by StickerDownloadManager.customStickers.collectAsStateWithLifecycle()

    var selectedPackId by remember { mutableStateOf(initialPackId) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var customUrlInput by remember { mutableStateOf("") }
    var customLabelInput by remember { mutableStateOf("") }
    var isImportingUrl by remember { mutableStateOf(false) }

    val pickCustomStickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StickerDownloadManager.importCustomFromUri(
                    context = context,
                    uri = uri,
                    label = "Sticker #${customStickers.size + 1}"
                )
                res.onSuccess {
                    Toast.makeText(context, "Đã thêm sticker vào bộ tự thêm!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Không thêm được sticker.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val allPacks = remember(customStickers) {
        StickerPackCatalog.builtInPacks + StickerPack(
            id = "custom_tiktok",
            title = "Tự thêm",
            subtitle = "Thêm ảnh/GIF từ máy, dán link ảnh GIF, hoặc chọn GIF trực tiếp từ bàn phím",
            coverEmoji = "✨",
            estimatedSizeLabel = "${customStickers.size} đã lưu",
            stickers = customStickers,
            isTikTokCustom = true
        )
    }

    val activePack = allPacks.firstOrNull { it.id == selectedPackId } ?: allPacks.first()
    val isDownloaded = activePack.isTikTokCustom || downloadedPacks.contains(activePack.id)
    val progress = downloadProgress[activePack.id]

    Surface(
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Pack Tabs Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(allPacks, key = { it.id }) { pack ->
                        val packReady = pack.isTikTokCustom || downloadedPacks.contains(pack.id)
                        FilterChip(
                            selected = selectedPackId == pack.id,
                            onClick = {
                                TapSoundManager.playCurrent()
                                selectedPackId = pack.id
                            },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(pack.coverEmoji, fontSize = 14.sp)
                                    Text(pack.title, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    if (packReady && !pack.isTikTokCustom) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Đã tải",
                                            tint = Color(0xFF16A34A),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("sticker_pack_tab_${pack.id}")
                        )
                    }
                }
                if (onClose != null) {
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng sticker")
                    }
                }
            }

            if (activePack.isTikTokCustom) {
                // Custom Sticker Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            TapSoundManager.playCurrent()
                            pickCustomStickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sticker_pick_from_device_btn")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Thêm ảnh/GIF", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            showUrlDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Link GIF", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (customStickers.isEmpty()) {
                    Text(
                        text = "Chọn ảnh/GIF từ thiết bị, dán link GIF trực tiếp, hoặc mở mục GIF ngay trên bàn phím (Gboard, Samsung Keyboard...) để gửi trực tiếp!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 8.dp)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 76.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 186.dp)
                    ) {
                        items(customStickers, key = { it.id }) { st ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable {
                                        TapSoundManager.playCurrent()
                                        onSelectSticker(st)
                                    }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AnimatedStickerView(
                                        sticker = st,
                                        modifier = Modifier.size(56.dp),
                                        allowRemoteFallback = false
                                    )
                                    Text(
                                        text = st.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .minimumInteractiveComponentSize()
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .clickable {
                                            scope.launch { StickerDownloadManager.deleteCustomSticker(context, st.id) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Xoá sticker",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (!isDownloaded) {
                // On-demand download gate (saves mobile data!)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            activePack.stickers.take(5).forEach { st ->
                                Text(st.fallbackEmoji, fontSize = 26.sp)
                            }
                        }
                        Text(
                            text = "${activePack.title} (${activePack.stickers.size} sticker động • ${activePack.estimatedSizeLabel})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = activePack.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = "Đang tải ${(progress * 100).toInt()}%...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Button(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    scope.launch {
                                        val res = StickerDownloadManager.downloadPack(context, activePack)
                                        res.onSuccess {
                                            Toast.makeText(context, "Đã tải bộ ${activePack.title}!", Toast.LENGTH_SHORT).show()
                                        }.onFailure { err ->
                                            Toast.makeText(context, err.message ?: "Tải thất bại.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("download_sticker_pack_${activePack.id}")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tải bộ sticker (${activePack.estimatedSizeLabel})", maxLines = 1)
                            }
                        }
                    }
                }
            } else {
                // Installed pack grid (reads directly from local storage -> 0 KB data!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${activePack.title} • Đã lưu máy (0 KB data)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF16A34A),
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = {
                            scope.launch {
                                StickerDownloadManager.deletePack(context, activePack.id)
                                Toast.makeText(context, "Đã xoá bộ ${activePack.title} để giải phóng bộ nhớ.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Xoá bộ sticker",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 76.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 186.dp)
                ) {
                    items(activePack.stickers, key = { it.id }) { st ->
                        Surface(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onSelectSticker(st)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.testTag("sticker_item_${st.id}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(6.dp)
                            ) {
                                AnimatedStickerView(
                                    sticker = st,
                                    modifier = Modifier.size(56.dp),
                                    allowRemoteFallback = false
                                )
                                Text(
                                    text = st.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { if (!isImportingUrl) showUrlDialog = false },
            title = { Text("Thêm sticker từ link GIF/WebP", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Dán đường dẫn trực tiếp (.gif, .webp, .png) hoặc chọn ảnh/GIF có sẵn từ thiết bị.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = customLabelInput,
                        onValueChange = { customLabelInput = it },
                        label = { Text("Tên sticker") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customUrlInput,
                        onValueChange = { customUrlInput = it },
                        label = { Text("https://...gif") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isImportingUrl && customUrlInput.trim().startsWith("https://"),
                    onClick = {
                        isImportingUrl = true
                        scope.launch {
                            val res = StickerDownloadManager.downloadCustomFromUrl(
                                context = context,
                                rawUrl = customUrlInput,
                                label = customLabelInput
                            )
                            isImportingUrl = false
                            res.onSuccess {
                                customUrlInput = ""
                                customLabelInput = ""
                                showUrlDialog = false
                                Toast.makeText(context, "Đã lưu sticker mới!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Không thêm được link.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    if (isImportingUrl) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Tải & Lưu")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isImportingUrl,
                    onClick = { showUrlDialog = false }
                ) {
                    Text("Huỷ")
                }
            }
        )
    }
}
