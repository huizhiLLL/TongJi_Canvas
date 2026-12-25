package com.huizhi.tongji_canvas.ui

import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.huizhi.tongji_canvas.data.CredentialStatus
import com.huizhi.tongji_canvas.data.SessionRepository
import com.huizhi.tongji_canvas.data.SignHistoryStore
import com.huizhi.tongji_canvas.data.SignInClient
import com.huizhi.tongji_canvas.data.SignResult
import com.huizhi.tongji_canvas.data.SignStatus
import com.huizhi.tongji_canvas.data.UserSession
import com.huizhi.tongji_canvas.ui.components.AppCard
import com.huizhi.tongji_canvas.ui.components.AppPrimaryButton
import com.huizhi.tongji_canvas.ui.components.AppScaffold
import com.huizhi.tongji_canvas.ui.components.AppSecondaryButton
import com.huizhi.tongji_canvas.ui.components.AppTopBar
import com.huizhi.tongji_canvas.ui.components.SignProgressBar
import com.huizhi.tongji_canvas.ui.components.StatusBadge
import com.huizhi.tongji_canvas.ui.components.StatusTone
import com.huizhi.tongji_canvas.ui.components.signStatusPresentation
import com.huizhi.tongji_canvas.ui.components.splitDisplayName
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

@Composable
fun BatchSignScreen(
    repository: SessionRepository,
    targetUrl: String,
    selectedUserIds: Set<String> = emptySet(),
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val history = remember { SignHistoryStore(context) }
    val results = remember { mutableStateMapOf<String, SignResult>() }
    val snackbarHostState = remember { SnackbarHostState() }
    var accounts by remember { mutableStateOf<List<UserSession>>(emptyList()) }
    var running by remember { mutableStateOf(false) }
    var scanningAgain by remember { mutableStateOf(false) }
    var requestUrl by remember(targetUrl) { mutableStateOf(targetUrl) }

    suspend fun sign(url: String, targets: List<UserSession>) {
        if (targets.isEmpty()) return
        running = true
        requestUrl = url
        targets.forEach { results.remove(it.id) }
        coroutineScope {
            targets.map { account ->
                launch {
                    val result = SignInClient.sign(account, url)
                    results[account.id] = result
                    if (result.status == SignStatus.CREDENTIAL_EXPIRED) {
                        repository.updateCredentialStatus(account.id, CredentialStatus.INVALID)
                    }
                }
            }.joinAll()
        }
        history.add(url, targets.mapNotNull { account ->
            results[account.id]?.let { account to it }
        })
        running = false
    }

    LaunchedEffect(targetUrl, selectedUserIds) {
        val all = repository.getAllSessions()
        val selected = if (selectedUserIds.isEmpty()) all else all.filter { it.id in selectedUserIds }
        accounts = selected
        sign(targetUrl, selected)
    }

    BackHandler { onBack() }

    if (scanningAgain) {
        val retryTargets = accounts.filter { results[it.id]?.retryable == true }
        Box(modifier = Modifier.fillMaxSize()) {
            EnhancedScannerScreen(
                onBack = { scanningAgain = false },
                title = "扫描新二维码补签",
                subtitle = "将只为失败的 ${retryTargets.size} 个账号重新签到",
                onDetected = { freshUrl ->
                    if (SignInClient.validTarget(freshUrl)) {
                        scanningAgain = false
                        scope.launch { sign(freshUrl, retryTargets) }
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("这不是同济 Canvas 签到码，请重新扫描")
                        }
                    }
                }
            )
            androidx.compose.material3.SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            )
        }
        return
    }

    val successOnly = accounts.count { results[it.id]?.status == SignStatus.SUCCESS }
    val alreadySigned = accounts.count { results[it.id]?.status == SignStatus.ALREADY_SIGNED }
    val completed = accounts.count { results[it.id] != null }
    val failedCount = completed - successOnly - alreadySigned
    val pendingCount = (accounts.size - completed).coerceAtLeast(0)
    val signedTotal = successOnly + alreadySigned
    val retryable = accounts.filter { results[it.id]?.retryable == true }

    val sortedAccounts = remember(accounts, results.toMap()) {
        accounts.sortedBy { account ->
            val r = results[account.id]
            val group = if (r == null) 0 else 1
            val priority = if (r != null) signStatusPresentation(r.status).priority else 0
            "$group-$priority-${account.displayName}"
        }
    }

    AppScaffold(
        snackbarHostState = snackbarHostState,
        topBar = {
            AppTopBar(
                title = "签到结果",
                subtitle = if (running) "正在并发请求…" else "本次共 ${accounts.size} 人",
                onBack = onBack
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                when {
                    running -> AppPrimaryButton(
                        text = "正在签到…",
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                        loading = true
                    )
                    retryable.isNotEmpty() -> AppPrimaryButton(
                        text = "重新扫码补签 (${retryable.size}人)",
                        onClick = { scanningAgain = true },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Outlined.QrCodeScanner
                    )
                    else -> AppPrimaryButton(
                        text = "完成",
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "已签到 $signedTotal / ${accounts.size}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = buildString {
                                if (successOnly > 0) append("成功 $successOnly  ")
                                if (alreadySigned > 0) append("已签过 $alreadySigned  ")
                                if (failedCount > 0) append("失败 $failedCount")
                            }.ifBlank { "准备就绪" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SignProgressBar(
                        successCount = successOnly,
                        alreadyCount = alreadySigned,
                        failedCount = failedCount,
                        pendingCount = pendingCount
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppSecondaryButton(
                            text = "复制链接",
                            onClick = { clipboard.setText(AnnotatedString(requestUrl)) },
                            modifier = Modifier.weight(1f),
                            minHeight = 40,
                            icon = Icons.Outlined.ContentCopy
                        )
                        AppSecondaryButton(
                            text = "复制结果",
                            onClick = {
                                val summary = buildString {
                                    append("已签到 $signedTotal / ${accounts.size}")
                                    sortedAccounts.forEach { account ->
                                        append("\n${account.displayName}：${results[account.id]?.message ?: "未完成"}")
                                    }
                                }
                                clipboard.setText(AnnotatedString(summary))
                            },
                            modifier = Modifier.weight(1f),
                            minHeight = 40,
                            icon = Icons.Outlined.ContentCopy
                        )
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(sortedAccounts, key = { it.id }) { account ->
                    SignResultAccountCard(account = account, result = results[account.id])
                }
            }
        }
    }
}

@Composable
private fun SignResultAccountCard(account: UserSession, result: SignResult?) {
    var expanded by remember(result?.html) { mutableStateOf(false) }
    val (namePart, studentIdPart) = splitDisplayName(account.displayName)
    val studentLabel = studentIdPart ?: account.studentId

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = namePart, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!studentLabel.isNullOrBlank()) {
                        Text(
                            text = "学号 $studentLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (result == null) {
                    StatusBadge(text = "签到中", tone = StatusTone.Neutral, showLoading = true)
                } else {
                    val presentation = signStatusPresentation(result.status)
                    StatusBadge(text = presentation.label, tone = presentation.tone, icon = presentation.icon)
                }
            }
            if (result != null) {
                if (!result.signed || result.status != SignStatus.SUCCESS) {
                    Text(
                        text = result.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            result.courseName?.let { append(it).append(" · ") }
                            append("HTTP ${result.httpCode ?: "-"} · ${result.elapsedMs} ms")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!result.html.isNullOrBlank()) {
                        TextButton(onClick = { expanded = !expanded }) {
                            Text(if (expanded) "收起" else "网页详情", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                if (expanded && !result.html.isNullOrBlank()) {
                    val html = result.html
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = false
                                settings.blockNetworkLoads = true
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        onRelease = { it.destroy() },
                        update = { webView ->
                            if (webView.tag != html) {
                                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                                webView.tag = html
                            }
                        }
                    )
                }
            }
        }
    }
}
