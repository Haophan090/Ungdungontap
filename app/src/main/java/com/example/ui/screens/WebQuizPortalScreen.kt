package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.WebPortalLink
import com.example.data.WebQuestionBankRepository
import com.example.ui.components.SoftPillBadge
import com.example.util.MediaAndVoiceUtils
import com.example.util.TapSoundManager

/**
 * Zero-storage in-app Web Portal that lets students browse and practice directly from
 * centralized online question-bank links (VietJack, Loigiaihay, Azota, Tuyensinh247, or custom URL)
 * without downloading or storing datasets on device storage.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebQuizPortalScreen(
    title: String,
    initialUrl: String,
    quickLinks: List<WebPortalLink>,
    isOnline: Boolean,
    onLoadJsonQuizFromUrl: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var currentUrl by remember(initialUrl) {
        mutableStateOf(
            if (WebQuestionBankRepository.isValidHttpsUrl(initialUrl)) initialUrl
            else quickLinks.firstOrNull()?.url ?: WebQuestionBankRepository.DEFAULT_CENTRAL_PORTAL_URL
        )
    }
    var urlBarInput by remember(currentUrl) { mutableStateOf(currentUrl) }
    var pageTitle by remember { mutableStateOf(title) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var webErrorText by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBackInWeb by remember { mutableStateOf(false) }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.apply {
                    stopLoading()
                    clearHistory()
                    clearCache(false)
                    destroy()
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            val wv = webViewRef
                            if (wv != null && wv.canGoBack()) wv.goBack() else onBack()
                        },
                        modifier = Modifier.testTag("web_portal_back_button")
                    ) {
                        Icon(
                            imageVector = if (canGoBackInWeb) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                            contentDescription = "Quay lại"
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pageTitle.ifBlank { title },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SoftPillBadge(
                                text = "Không tốn bộ nhớ",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = Uri.parse(currentUrl).host.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            webViewRef?.reload()
                        }
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Tải lại trang")
                    }

                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            MediaAndVoiceUtils.openUrl(context, currentUrl)
                        }
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Mở trình duyệt ngoài")
                    }
                }

                // Pasteable / editable link bar + "Nạp bộ đề JSON" option
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = urlBarInput,
                        onValueChange = { urlBarInput = it },
                        singleLine = true,
                        placeholder = { Text("Dán link đề web hoặc JSON (https://...)") },
                        leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("web_portal_url_input")
                    )
                    Button(
                        onClick = {
                            TapSoundManager.playCurrent()
                            val clean = urlBarInput.trim()
                            val normalized = if (clean.startsWith("https://", true)) clean
                            else "https://$clean"
                            if (normalized.endsWith(".json", ignoreCase = true) ||
                                normalized.contains("raw.githubusercontent", ignoreCase = true)
                            ) {
                                onLoadJsonQuizFromUrl(normalized)
                            } else if (WebQuestionBankRepository.isValidHttpsUrl(normalized)) {
                                currentUrl = normalized
                                webViewRef?.loadUrl(normalized)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("web_portal_go_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Vào", maxLines = 1)
                    }
                }

                // Quick source switcher pills
                if (quickLinks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickLinks.forEach { link ->
                            val selected = currentUrl == link.url
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    currentUrl = link.url
                                    urlBarInput = link.url
                                    webViewRef?.loadUrl(link.url)
                                },
                                label = { Text(link.label, maxLines = 1) }
                            )
                        }
                    }
                }

                if (isLoading && loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (!isOnline || webErrorText != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = webErrorText ?: "Thiết bị báo chưa có mạng — vẫn đang thử kết nối trang web.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        TapSoundManager.playCurrent()
                        webErrorText = null
                        webViewRef?.loadUrl(currentUrl)
                    }) {
                        Text("Tải lại")
                    }
                }
            }
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.loadsImagesAutomatically = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadProgress = newProgress
                            isLoading = newProgress < 100
                        }

                        override fun onReceivedTitle(view: WebView?, t: String?) {
                            if (!t.isNullOrBlank()) pageTitle = t
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val next = request?.url?.toString().orEmpty()
                            return !next.startsWith("https://", ignoreCase = true)
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoading = true
                            webErrorText = null
                            if (!url.isNullOrBlank()) {
                                currentUrl = url
                                urlBarInput = url
                            }
                            canGoBackInWeb = view?.canGoBack() == true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            canGoBackInWeb = view?.canGoBack() == true
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                isLoading = false
                                webErrorText = "Không tải được trang web (${error?.description ?: "Lỗi mạng"}). Bấm Tải lại nhé."
                            }
                        }
                    }

                    webViewRef = this
                    loadUrl(currentUrl)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
