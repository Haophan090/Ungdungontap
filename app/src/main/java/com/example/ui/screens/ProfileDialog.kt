package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.components.AvatarCatalog
import com.example.ui.components.AvatarPickerContent
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.UserAvatarView
import com.example.util.MediaAndVoiceUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileDialog(
    displayName: String,
    email: String?,
    isGuest: Boolean,
    avatarId: String = "google",
    googlePhotoUrl: String? = null,
    localPhotoPath: String? = null,
    savedSetsCount: Int,
    savedDecksCount: Int,
    examCount: Int,
    friendsCount: Int = 0,
    bestFriendName: String = "",
    bestStreakCount: Int = 0,
    bestIntimacyPoints: Int = 0,
    onSelectAvatar: (avatarId: String, localPath: String) -> Unit = { _, _ -> },
    onOpenFriends: () -> Unit = {},
    onUpgradeWithGoogle: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showAvatarEditor by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val saveUriAvatar: (Uri) -> Unit = { uri ->
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                AvatarCatalog.saveCustomAvatar(context, uri)
            }
            if (savedPath != null) {
                onSelectAvatar("photo", savedPath)
                Toast.makeText(context, "Đã cập nhật ảnh đại diện!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Không thể lưu ảnh đã chọn.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) saveUriAvatar(uri) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) saveUriAvatar(uri)
    }

    val launchCamera: () -> Unit = {
        val uri = MediaAndVoiceUtils.createCameraImageUri(context)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(context, "Cần quyền Camera để chụp ảnh đại diện.", Toast.LENGTH_SHORT).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatarView(
                    displayName = displayName,
                    avatarId = avatarId,
                    googlePhotoUrl = googlePhotoUrl,
                    localPhotoPath = localPhotoPath,
                    size = 44.dp,
                    showOnlineBadge = true,
                    isOnline = !isGuest
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (isGuest) "Chế độ Khách" else displayName,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showAvatarEditor) {
                    AvatarPickerContent(
                        displayName = displayName,
                        currentAvatarId = avatarId,
                        googlePhotoUrl = googlePhotoUrl,
                        localPhotoPath = localPhotoPath,
                        onSelectPreset = { id ->
                            onSelectAvatar(id, "")
                            Toast.makeText(context, "Đã đổi ảnh đại diện!", Toast.LENGTH_SHORT).show()
                        },
                        onUseGoogleDefault = {
                            onSelectAvatar("google", "")
                            Toast.makeText(context, "Đã dùng lại ảnh Google mặc định!", Toast.LENGTH_SHORT).show()
                        },
                        onPickFromGallery = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onTakePhoto = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) launchCamera() else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    )
                    OutlinedButton(
                        onClick = { showAvatarEditor = false },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Quay lại hồ sơ")
                    }
                } else {
                    SoftPillBadge(
                        text = if (isGuest) "Không lưu trữ đám mây" else "Đã đồng bộ Google",
                        containerColor = if (isGuest) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = if (isGuest) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                        icon = if (isGuest) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone
                    )
                    if (!email.isNullOrBlank()) {
                        Text(
                            email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$savedSetsCount", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text("Bộ đề", style = MaterialTheme.typography.labelSmall)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$savedDecksCount", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text("Bộ thẻ", style = MaterialTheme.typography.labelSmall)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$examCount", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text("Lượt thi", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (!isGuest && (bestIntimacyPoints > 0 || bestStreakCount > 0)) {
                        com.example.ui.components.IntimacyHeartsCard(
                            points = bestIntimacyPoints,
                            streakDays = bestStreakCount,
                            streakStatus = if (bestStreakCount > 0) "ACTIVE" else "NONE",
                            title = if (bestFriendName.isNotBlank()) "Thân mật nhất: $bestFriendName" else "Độ thân mật bạn bè"
                        )
                    }

                    Button(
                        onClick = { showAvatarEditor = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Đổi ảnh đại diện")
                    }

                    OutlinedButton(
                        onClick = onOpenFriends,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bạn bè & Trạng thái ($friendsCount)")
                    }

                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cài đặt, Giao diện & Phông chữ")
                    }

                    if (isGuest) {
                        Text(
                            "Đăng nhập Google để lưu lâu dài toàn bộ đề cương đã quét, Flashcard và lịch sử thi thử của bạn.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (authError != null) {
                            Text(
                                authError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = {
                                isSigningIn = true
                                authError = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onUpgradeWithGoogle()
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isSigningIn = false }
                                )
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Đăng nhập Google ngay")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Đăng xuất")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}
