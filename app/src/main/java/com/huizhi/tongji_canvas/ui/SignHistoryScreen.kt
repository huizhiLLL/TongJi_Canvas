package com.huizhi.tongji_canvas.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huizhi.tongji_canvas.data.AccountSignRecord
import com.huizhi.tongji_canvas.data.SignHistoryStore
import com.huizhi.tongji_canvas.data.SignRun
import com.huizhi.tongji_canvas.data.SignStatus
import com.huizhi.tongji_canvas.ui.components.AppCard
import com.huizhi.tongji_canvas.ui.components.AppScaffold
import com.huizhi.tongji_canvas.ui.components.AppTopBar
import com.huizhi.tongji_canvas.ui.components.EmptyStatePanel
import com.huizhi.tongji_canvas.ui.components.SignProgressBar
import com.huizhi.tongji_canvas.ui.components.StatusBadge
import com.huizhi.tongji_canvas.ui.components.signStatusPresentation
import com.huizhi.tongji_canvas.ui.components.splitDisplayName
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun SignHistoryScreen(store: SignHistoryStore, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    val snackbarHostState = remember { SnackbarHostState() }
    var runs by remember { mutableStateOf<List<SignRun>>(emptyList()) }
    var showClear by remember { mutableStateOf(false) }
    var selectedRun by remember { mutableStateOf<SignRun?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { runs = store.list() }

    BackHandler {
        if (selectedRun != null) selectedRun = null else onBack()
    }

    AppScaffold(
        snackbarHostState = snackbarHostState,
        topBar = {
            AppTopBar(
                title = if (selectedRun == null) "签到历史" else "签到详情",
                onBack = {
                    if (selectedRun != null) selectedRun = null else onBack()
                },
                actions = {
                    if (selectedRun == null) {
                        TextButton(onClick = { showClear = true }, enabled = runs.isNotEmpty()) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("清空", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        val run = selectedRun!!
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(run.summary()))
                            scope.launch { snackbarHostState.showSnackbar("已复制签到结果") }
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("复制", style = MaterialTheme.typography.labelLarge)
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "更多")
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("复制诊断信息") },
                                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        clipboard.setText(AnnotatedString(run.diagnostics()))
                                        showMenu = false
                                        scope.launch { snackbarHostState.showSnackbar("已复制诊断信息") }
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val run = selectedRun
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                run != null -> {
                    val success = run.accounts.count { it.status == SignStatus.SUCCESS }
                    val already = run.accounts.count { it.status == SignStatus.ALREADY_SIGNED }
                    val failed = run.accounts.size - success - already
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = run.courseName ?: if (run.courseCode.isNotBlank()) "课程 ${run.courseCode}" else "课堂签到",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                dateFormat.format(Date(run.timeMs)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "已签到 ${run.signedCount} / ${run.accounts.size}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "失败 $failed",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SignProgressBar(success, already, failed, 0)
                        }
                    }
                    val sorted = run.accounts.sortedBy { signStatusPresentation(it.status).priority }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(sorted, key = { "${it.name}_${it.httpCode}_${it.elapsedMs}" }) { account ->
                            HistoryAccountCard(account)
                        }
                    }
                }
                runs.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.History,
                            title = "暂无签到记录",
                            subtitle = "完成一次课堂扫码签到后，结果会自动保存在这里"
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp)
                    ) {
                        items(runs, key = { it.timeMs }) { historyRun ->
                            val s = historyRun.accounts.count { it.status == SignStatus.SUCCESS }
                            val a = historyRun.accounts.count { it.status == SignStatus.ALREADY_SIGNED }
                            val f = historyRun.accounts.size - s - a
                            AppCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { selectedRun = historyRun }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = historyRun.courseName ?: if (historyRun.courseCode.isNotBlank()) "课程 ${historyRun.courseCode}" else "课堂签到",
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                dateFormat.format(Date(historyRun.timeMs)),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(
                                            text = "${historyRun.signedCount}/${historyRun.accounts.size} 已签",
                                            tone = if (f == 0) com.huizhi.tongji_canvas.ui.components.StatusTone.Success else com.huizhi.tongji_canvas.ui.components.StatusTone.Warning
                                        )
                                        Icon(
                                            Icons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                    SignProgressBar(s, a, f, 0)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("清空签到历史？") },
            text = { Text("此操作会删除本机保存的全部签到记录，不影响账号凭据。") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { store.clear(); runs = emptyList(); showClear = false }
                }) { Text("清空", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showClear = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun HistoryAccountCard(account: AccountSignRecord) {
    val presentation = signStatusPresentation(account.status)
    val (namePart, studentIdPart) = splitDisplayName(account.name)
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(namePart, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!studentIdPart.isNullOrBlank()) {
                        Text("学号 $studentIdPart", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                StatusBadge(text = presentation.label, tone = presentation.tone, icon = presentation.icon)
            }
            Text(
                account.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "HTTP ${account.httpCode ?: "-"} · ${account.elapsedMs} ms",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
