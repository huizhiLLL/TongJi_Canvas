package com.huizhi.tongji_canvas.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huizhi.tongji_canvas.AboutActivity
import com.huizhi.tongji_canvas.data.Course
import com.huizhi.tongji_canvas.data.CredentialStatus
import com.huizhi.tongji_canvas.data.CredentialVerifier
import com.huizhi.tongji_canvas.data.OAuth2Tokens
import com.huizhi.tongji_canvas.data.SessionRepository
import com.huizhi.tongji_canvas.data.UserSession
import com.huizhi.tongji_canvas.data.VerificationResult
import com.huizhi.tongji_canvas.ui.components.AppPrimaryButton
import com.huizhi.tongji_canvas.ui.components.AppScaffold
import com.huizhi.tongji_canvas.ui.components.AppTopBar
import com.huizhi.tongji_canvas.ui.components.EmptyStatePanel
import com.huizhi.tongji_canvas.ui.components.StatusTone
import com.huizhi.tongji_canvas.ui.components.splitDisplayName
import com.huizhi.tongji_canvas.ui.components.statusToneColors
import com.huizhi.tongji_canvas.ui.theme.BrandColors
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun MainScreen(
    repository: SessionRepository,
    onAddUser: () -> Unit,
    onScanQr: (List<String>) -> Unit,
    onOpenHistory: () -> Unit,
    onTestSession: (UserSession) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    var sessions by remember { mutableStateOf<List<UserSession>>(emptyList()) }
    var courses by remember { mutableStateOf<List<Course>>(emptyList()) }
    var selectedUserIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var activeCourseId by remember { mutableStateOf<String?>(null) }
    var initialized by remember { mutableStateOf(false) }

    var showAddMenu by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var addingManual by remember { mutableStateOf(false) }
    var manualCookie by remember { mutableStateOf("") }
    var manualError by remember { mutableStateOf<String?>(null) }
    var manualSaving by remember { mutableStateOf(false) }

    var editingSession by remember { mutableStateOf<UserSession?>(null) }
    var confirmDeleteSession by remember { mutableStateOf<UserSession?>(null) }
    var showAddCourse by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var confirmDeleteCourse by remember { mutableStateOf<Course?>(null) }

    var busyImport by remember { mutableStateOf(false) }
    var busyVerifyIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    suspend fun refreshData() {
        sessions = repository.getAllSessions()
        courses = repository.getAllCourses()
        if (activeCourseId != null && courses.none { it.id == activeCourseId }) {
            activeCourseId = null
        }
    }

    suspend fun verifyOne(session: UserSession) {
        busyVerifyIds = busyVerifyIds + session.id
        try {
            when (val result = CredentialVerifier.verifyDetailed(session.accessToken.orEmpty())) {
                is VerificationResult.Verified -> {
                    repository.updateSession(
                        session.copy(
                            displayName = result.account.displayName,
                            studentId = result.account.studentId
                        )
                    )
                    repository.updateCredentialStatus(session.id, CredentialStatus.VALID)
                }
                VerificationResult.Invalid ->
                    repository.updateCredentialStatus(session.id, CredentialStatus.INVALID)
                VerificationResult.NetworkError ->
                    snackbarHostState.showSnackbar("${session.displayName}：网络异常，稍后再试")
            }
            refreshData()
        } finally {
            busyVerifyIds = busyVerifyIds - session.id
        }
    }

    fun verifyAll() {
        if (busyVerifyIds.isNotEmpty() || sessions.isEmpty()) return
        scope.launch {
            busyVerifyIds = sessions.map { it.id }.toSet()
            try {
                coroutineScope {
                    sessions.map { session ->
                        async {
                            when (val result = CredentialVerifier.verifyDetailed(session.accessToken.orEmpty())) {
                                is VerificationResult.Verified -> {
                                    repository.updateSession(
                                        session.copy(
                                            displayName = result.account.displayName,
                                            studentId = result.account.studentId
                                        )
                                    )
                                    repository.updateCredentialStatus(session.id, CredentialStatus.VALID)
                                }
                                VerificationResult.Invalid ->
                                    repository.updateCredentialStatus(session.id, CredentialStatus.INVALID)
                                VerificationResult.NetworkError -> Unit
                            }
                        }
                    }.awaitAll()
                }
                refreshData()
                val invalidCount = sessions.count { it.credentialStatus == CredentialStatus.INVALID }
                snackbarHostState.showSnackbar(
                    if (invalidCount > 0) "验证完成：有 $invalidCount 个账号凭据已失效"
                    else "验证完成，所有账号凭据状态正常"
                )
            } finally {
                busyVerifyIds = emptySet()
            }
        }
    }

    fun exportToClipboard() {
        scope.launch {
            if (sessions.isEmpty()) {
                snackbarHostState.showSnackbar("暂无可导出的账号")
                return@launch
            }
            val root = JSONObject()
            val usersArray = JSONArray()
            sessions.forEach { user ->
                val obj = JSONObject()
                obj.put("displayName", user.displayName)
                obj.put("accessToken", user.accessToken)
                usersArray.put(obj)
            }
            root.put("users", usersArray)
            if (courses.isNotEmpty()) {
                val coursesArray = JSONArray()
                courses.forEach { course ->
                    val cObj = JSONObject()
                    cObj.put("name", course.name)
                    val memberNames = JSONArray()
                    course.memberIds.mapNotNull { mid -> sessions.firstOrNull { it.id == mid } }
                        .forEach { memberNames.put(it.displayName) }
                    cObj.put("members", memberNames)
                    coursesArray.put(cObj)
                }
                root.put("courses", coursesArray)
            }
            clipboardManager.setText(AnnotatedString(root.toString()))
            snackbarHostState.showSnackbar("已导出 ${sessions.size} 个账号及课程分组到剪贴板")
        }
    }

    fun importFromClipboard() {
        if (busyImport) return
        scope.launch {
            val raw = clipboardManager.getText()?.text?.trim()
            if (raw.isNullOrEmpty()) {
                snackbarHostState.showSnackbar("剪贴板为空")
                return@launch
            }
            busyImport = true
            try {
                var imported = 0
                var failed = 0
                var coursesImported = 0
                val nameToId = sessions.associate { it.displayName to it.id }.toMutableMap()

                val rootObject = if (raw.startsWith("{")) JSONObject(raw) else null
                val usersArray = rootObject?.optJSONArray("users") ?: JSONArray(raw)
                val nameByAccount = mutableMapOf<String, String>()

                for (i in 0 until usersArray.length()) {
                    val obj = usersArray.optJSONObject(i) ?: continue
                    val name = obj.optString("displayName", obj.optString("name")).trim()
                    val token = obj.optString("accessToken", obj.optString("token")).trim()
                    if (token.isEmpty()) continue
                    val verified = CredentialVerifier.verify(token)
                    if (verified == null) {
                        failed++
                        continue
                    }
                    val saved = repository.addOrUpdateSession(
                        verified.displayName,
                        OAuth2Tokens(accessToken = token),
                        verified.studentId
                    )
                    repository.updateCredentialStatus(saved.id, CredentialStatus.VALID)
                    if (name.isNotEmpty()) nameByAccount[name] = saved.id
                    nameByAccount[verified.displayName] = saved.id
                    nameToId[saved.displayName] = saved.id
                    imported++
                }

                val coursesArray = rootObject?.optJSONArray("courses")
                if (coursesArray != null) {
                    val latestCourses = repository.getAllCourses()
                    for (i in 0 until coursesArray.length()) {
                        val cObj = coursesArray.optJSONObject(i) ?: continue
                        val courseName = cObj.optString("name").trim()
                        if (courseName.isEmpty()) continue
                        val membersArr = cObj.optJSONArray("members") ?: JSONArray()
                        val memberIds = mutableListOf<String>()
                        for (j in 0 until membersArr.length()) {
                            val memberName = membersArr.optString(j).trim()
                            (nameByAccount[memberName] ?: nameToId[memberName])?.let { memberIds.add(it) }
                        }
                        val existing = latestCourses.firstOrNull { it.name == courseName }
                        if (existing != null) {
                            repository.updateCourse(existing.copy(memberIds = (existing.memberIds + memberIds).distinct()))
                        } else {
                            val newCourse = repository.addCourse(courseName)
                            repository.updateCourse(newCourse.copy(memberIds = memberIds.distinct()))
                        }
                        coursesImported++
                    }
                }

                refreshData()
                when {
                    imported > 0 || coursesImported > 0 -> {
                        val msg = buildString {
                            append("成功导入 $imported 个账号")
                            if (coursesImported > 0) append("、$coursesImported 个课程分组")
                            if (failed > 0) append("，$failed 个账号验证失败未导入")
                        }
                        snackbarHostState.showSnackbar(msg)
                    }
                    failed > 0 -> snackbarHostState.showSnackbar("$failed 个账号凭据验证失败，未导入")
                    else -> snackbarHostState.showSnackbar("未识别到可导入的账号，请确认剪贴板内容")
                }
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("剪贴板内容格式有误，未导入")
            } finally {
                busyImport = false
            }
        }
    }

    LaunchedEffect(Unit) {
        selectedUserIds = repository.getSelectedUserIds()
        activeCourseId = repository.getActiveCourseId()
        refreshData()
        initialized = true
    }

    LaunchedEffect(sessions, initialized) {
        if (!initialized) return@LaunchedEffect
        val allIds = sessions.map { it.id }.toSet()
        val validSelected = selectedUserIds.filter { it in allIds }.toSet()
        if (validSelected != selectedUserIds) {
            selectedUserIds = validSelected
            repository.saveSelectedUserIds(validSelected)
        }
    }

    LaunchedEffect(selectedUserIds, initialized) {
        if (initialized) repository.saveSelectedUserIds(selectedUserIds)
    }
    LaunchedEffect(activeCourseId, initialized) {
        if (initialized) repository.saveActiveCourseId(activeCourseId)
    }

    val activeCourse = courses.firstOrNull { it.id == activeCourseId }
    val visibleSessions = if (activeCourse != null) {
        sessions.filter { it.id in activeCourse.memberIds }
    } else sessions
    val selectedVisibleCount = visibleSessions.count { it.id in selectedUserIds }
    val homeBackground = if (isSystemInDarkTheme()) BrandColors.RosterBgDark else BrandColors.RosterBgLight

    fun toggleSession(id: String) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        selectedUserIds = if (id in selectedUserIds) selectedUserIds - id else selectedUserIds + id
    }

    fun selectAllVisible() {
        val visibleIds = visibleSessions.map { it.id }.toSet()
        val allSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedUserIds }
        selectedUserIds = if (allSelected) selectedUserIds - visibleIds else selectedUserIds + visibleIds
    }

    AppScaffold(
        containerColor = homeBackground,
        snackbarHostState = snackbarHostState,
        topBar = {
            AppTopBar(
                title = "批量签到",
                containerColor = homeBackground,
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Outlined.History, contentDescription = "签到历史")
                    }
                    Box {
                        IconButton(onClick = { showTopMenu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "更多")
                        }
                        DropdownMenu(expanded = showTopMenu, onDismissRequest = { showTopMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("剪贴板导入") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                enabled = !busyImport,
                                onClick = { showTopMenu = false; importFromClipboard() }
                            )
                            DropdownMenuItem(
                                text = { Text("导出到剪贴板") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                onClick = { showTopMenu = false; exportToClipboard() }
                            )
                            DropdownMenuItem(
                                text = { Text("验证全部凭据") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                enabled = sessions.isNotEmpty() && busyVerifyIds.isEmpty(),
                                onClick = { showTopMenu = false; verifyAll() }
                            )
                            DropdownMenuItem(
                                text = { Text("新建课程分组") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                onClick = { showTopMenu = false; showAddCourse = true }
                            )
                            DropdownMenuItem(
                                text = { Text("编辑当前分组") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                enabled = activeCourse != null,
                                onClick = {
                                    showTopMenu = false
                                    activeCourse?.let { editingCourse = it }
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("关于应用") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                onClick = {
                                    showTopMenu = false
                                    context.startActivity(Intent(context, AboutActivity::class.java))
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(0.42f)) {
                    TextButton(
                        onClick = { showAddMenu = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("添加账号", style = MaterialTheme.typography.labelLarge)
                    }
                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("在线登录添加") },
                            leadingIcon = {
                                Icon(Icons.Outlined.PhoneIphone, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            onClick = { showAddMenu = false; onAddUser() }
                        )
                        DropdownMenuItem(
                            text = { Text("手动录入 Cookie") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Computer, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            onClick = { showAddMenu = false; addingManual = true }
                        )
                    }
                }
                AppPrimaryButton(
                    text = if (selectedUserIds.isEmpty()) "扫码签到" else "扫码签到 · ${selectedUserIds.size} 人",
                    onClick = {
                        if (selectedUserIds.isEmpty()) return@AppPrimaryButton
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onScanQr(sessions.filter { it.id in selectedUserIds }.map { it.id })
                    },
                    modifier = Modifier.weight(0.58f),
                    enabled = selectedUserIds.isNotEmpty(),
                    icon = Icons.Outlined.QrCodeScanner
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "filter_all") {
                    CourseFilterTab(
                        selected = activeCourseId == null,
                        label = "全部 ${sessions.size}",
                        onClick = { activeCourseId = null }
                    )
                }
                items(courses, key = { it.id }) { course ->
                    CourseFilterTab(
                        selected = activeCourseId == course.id,
                        label = "${course.name} ${course.memberIds.count { mid -> sessions.any { it.id == mid } }}",
                        onClick = { activeCourseId = course.id }
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (busyImport || busyVerifyIds.isNotEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                    Text(
                        text = if (busyImport) "正在验证并导入账号…" else "正在验证 ${busyVerifyIds.size} 个账号凭据…",
                        modifier = Modifier.weight(1f).padding(start = 8.dp, end = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "已选 $selectedVisibleCount / 当前 ${visibleSessions.size} 人",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (visibleSessions.isNotEmpty()) {
                    val visibleIds = visibleSessions.map { it.id }.toSet()
                    val allSelected = visibleIds.all { it in selectedUserIds }
                    TextButton(onClick = { selectAllVisible() }) {
                        Text(if (allSelected) "取消全选" else "全选", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            when {
                sessions.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.People,
                            title = "还没有账号",
                            subtitle = "扫一次课堂二维码即可批量签到\n所有凭据仅保存在本机",
                            primaryActionLabel = "在线登录添加",
                            onPrimaryAction = onAddUser,
                            secondaryActionLabel = "手动录入 Cookie",
                            onSecondaryAction = { addingManual = true }
                        )
                    }
                }
                visibleSessions.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.FilterAlt,
                            title = "该分组暂无成员",
                            subtitle = "编辑分组添加成员，或切换到「全部」选择账号",
                            primaryActionLabel = "编辑分组",
                            onPrimaryAction = { editingCourse = activeCourse },
                            secondaryActionLabel = "查看全部人员",
                            onSecondaryAction = { activeCourseId = null }
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    ) {
                        items(visibleSessions, key = { it.id }) { session ->
                            val isSelected = session.id in selectedUserIds
                            val (namePart, studentIdPart) = splitDisplayName(session.displayName)
                            val studentLabel = studentIdPart ?: session.studentId
                            val (tone, statusText) = when {
                                session.credentialStatus == CredentialStatus.VALID ->
                                    StatusTone.Success to "凭据已验证"
                                session.credentialStatus == CredentialStatus.INVALID ->
                                    StatusTone.Danger to "凭据已失效"
                                session.accessToken.isNullOrBlank() ->
                                    StatusTone.Warning to "缺少凭据"
                                                else -> StatusTone.Neutral to "未验证"
                            }
                            var itemMenu by remember(session.id) { mutableStateOf(false) }

                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
                                            else Color.Transparent
                                        )
                                        .clickable { toggleSession(session.id) }
                                        .padding(start = 2.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { toggleSession(session.id) }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = namePart,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (!studentLabel.isNullOrBlank()) {
                                                Text(
                                                    text = studentLabel,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.width(12.dp))
                                            }
                                            CredentialStatusIndicator(
                                                text = if (session.id in busyVerifyIds) "验证中" else statusText,
                                                tone = if (session.id in busyVerifyIds) StatusTone.Neutral else tone,
                                                loading = session.id in busyVerifyIds
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Box {
                                        IconButton(onClick = { itemMenu = true }) {
                                            Icon(
                                                Icons.Outlined.MoreVert,
                                                contentDescription = "账号操作",
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        DropdownMenu(expanded = itemMenu, onDismissRequest = { itemMenu = false }) {
                                            DropdownMenuItem(
                                                text = { Text("编辑资料") },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                                },
                                                onClick = { itemMenu = false; editingSession = session }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("验证凭据") },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                                },
                                                onClick = { itemMenu = false; scope.launch { verifyOne(session) } }
                                            )
                                            if (session.credentialStatus == CredentialStatus.INVALID || session.accessToken.isNullOrBlank()) {
                                                DropdownMenuItem(
                                                    text = { Text("重新登录获取凭据") },
                                                    leadingIcon = {
                                                        Icon(Icons.Outlined.PhoneIphone, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    },
                                                    onClick = { itemMenu = false; onAddUser() }
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 56.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (addingManual) {
        AlertDialog(
            onDismissRequest = { if (!manualSaving) addingManual = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("手动录入 Cookie") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "粘贴 Canvas 的 Cookie 字符串（需包含 _canvas_middle_session），保存前会自动联网验证。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = manualCookie,
                        onValueChange = { manualCookie = it; manualError = null },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        minLines = 3,
                        maxLines = 6,
                        placeholder = { Text("_canvas_middle_session=...") },
                        enabled = !manualSaving
                    )
                    if (manualError != null) {
                        Text(manualError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !manualSaving && manualCookie.isNotBlank(),
                    onClick = {
                        manualSaving = true
                        manualError = null
                        scope.launch {
                            try {
                                when (val result = CredentialVerifier.verifyDetailed(manualCookie)) {
                                    is VerificationResult.Verified -> {
                                        val saved = repository.addOrUpdateSession(
                                            result.account.displayName,
                                            OAuth2Tokens(accessToken = manualCookie.trim()),
                                            result.account.studentId
                                        )
                                        repository.updateCredentialStatus(saved.id, CredentialStatus.VALID)
                                        refreshData()
                                        addingManual = false
                                        manualCookie = ""
                                        snackbarHostState.showSnackbar("已添加并验证：${result.account.name}")
                                    }
                                    VerificationResult.Invalid ->
                                        manualError = "凭据无效或已过期，请检查 Cookie 内容"
                                    VerificationResult.NetworkError ->
                                        manualError = "网络请求失败，请检查网络后重试"
                                }
                            } finally {
                                manualSaving = false
                            }
                        }
                    }
                ) {
                    Text(if (manualSaving) "验证中…" else "验证并保存")
                }
            },
            dismissButton = {
                TextButton(enabled = !manualSaving, onClick = { addingManual = false }) { Text("取消") }
            }
        )
    }

    editingSession?.let { target ->
        SessionEditDialog(
            session = target,
            courses = courses,
            repository = repository,
            onDismiss = { editingSession = null },
            onRequestDelete = { confirmDeleteSession = target },
            onSaved = {
                scope.launch { refreshData() }
                editingSession = null
            }
        )
    }

    confirmDeleteSession?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteSession = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("删除账号？") },
            text = { Text("将删除「${target.displayName}」的本地凭据，并移出其所在的所有课程分组。此操作不可撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            repository.removeSession(target.id)
                            repository.getAllCourses().forEach { course ->
                                if (target.id in course.memberIds) {
                                    repository.updateCourse(course.copy(memberIds = course.memberIds - target.id))
                                }
                            }
                            selectedUserIds = selectedUserIds - target.id
                            refreshData()
                            confirmDeleteSession = null
                            editingSession = null
                            snackbarHostState.showSnackbar("已删除 ${target.displayName}")
                        }
                    }
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSession = null }) { Text("取消") }
            }
        )
    }

    if (showAddCourse) {
        CourseEditDialog(
            initialCourse = null,
            sessions = sessions,
            onDismiss = { showAddCourse = false },
            onConfirm = { name, members ->
                scope.launch {
                    val created = repository.addCourse(name)
                    if (members.isNotEmpty()) repository.updateCourse(created.copy(memberIds = members))
                    refreshData()
                    activeCourseId = created.id
                    showAddCourse = false
                }
            },
            onDelete = null
        )
    }

    editingCourse?.let { target ->
        CourseEditDialog(
            initialCourse = target,
            sessions = sessions,
            onDismiss = { editingCourse = null },
            onConfirm = { name, members ->
                scope.launch {
                    repository.updateCourse(target.copy(name = name, memberIds = members))
                    refreshData()
                    editingCourse = null
                }
            },
            onDelete = { confirmDeleteCourse = target }
        )
    }

    confirmDeleteCourse?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteCourse = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("删除课程分组？") },
            text = { Text("仅删除分组「${target.name}」，不会删除组内的账号。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            repository.removeCourse(target.id)
                            if (activeCourseId == target.id) activeCourseId = null
                            refreshData()
                            confirmDeleteCourse = null
                            editingCourse = null
                        }
                    }
                ) { Text("删除分组", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCourse = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun CourseFilterTab(selected: Boolean, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = 220.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(vertical = 13.dp),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.dp)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}

@Composable
private fun CredentialStatusIndicator(text: String, tone: StatusTone, loading: Boolean) {
    val statusColor = statusToneColors(tone).foreground
    val textColor = if (tone == StatusTone.Success || tone == StatusTone.Neutral) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        statusColor
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(11.dp), strokeWidth = 1.5.dp, color = statusColor)
        } else {
            Box(modifier = Modifier.size(5.dp).background(statusColor, CircleShape))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = textColor, maxLines = 1)
    }
}

@Composable
private fun SessionEditDialog(
    session: UserSession,
    courses: List<Course>,
    repository: SessionRepository,
    onDismiss: () -> Unit,
    onRequestDelete: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(session.displayName) }
    var cookie by remember { mutableStateOf(session.accessToken.orEmpty()) }
    var selectedCourses by remember { mutableStateOf(courses.filter { session.id in it.memberIds }.map { it.id }.toSet()) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        shape = RoundedCornerShape(24.dp),
        title = { Text("编辑账号") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("显示名称") },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving
                )
                OutlinedTextField(
                    value = cookie,
                    onValueChange = { cookie = it },
                    label = { Text("Cookie（修改后保存将重新验证）") },
                    shape = RoundedCornerShape(16.dp),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Text("所属课程分组", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                if (courses.isEmpty()) {
                    Text(
                        "暂无课程分组，可在主界面点击「+ 新建」创建",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    courses.forEach { course ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = course.id in selectedCourses,
                                onCheckedChange = { checked ->
                                    selectedCourses = if (checked) selectedCourses + course.id else selectedCourses - course.id
                                },
                                enabled = !saving
                            )
                            Text(course.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && name.isNotBlank(),
                onClick = {
                    scope.launch {
                        saving = true
                        error = null
                        try {
                            val newCookie = cookie.trim()
                            val cookieChanged = newCookie != session.accessToken.orEmpty().trim()
                            var finalName = name.trim()
                            var finalStudentId = session.studentId
                            var status = session.credentialStatus
                            if (cookieChanged) {
                                when (val result = CredentialVerifier.verifyDetailed(newCookie)) {
                                    is VerificationResult.Verified -> {
                                        status = CredentialStatus.VALID
                                        if (finalName == session.displayName) finalName = result.account.displayName
                                        finalStudentId = result.account.studentId
                                    }
                                    VerificationResult.Invalid -> {
                                        error = "新 Cookie 验证失败：凭据无效或已过期"
                                        return@launch
                                    }
                                    VerificationResult.NetworkError -> {
                                        error = "网络请求失败，无法验证新 Cookie，请稍后重试"
                                        return@launch
                                    }
                                }
                            }
                            repository.updateSession(
                                session.copy(
                                    displayName = finalName,
                                    studentId = finalStudentId,
                                    accessToken = newCookie.ifBlank { null }
                                )
                            )
                            repository.updateCredentialStatus(
                                session.id,
                                if (newCookie.isBlank()) CredentialStatus.UNVERIFIED else status
                            )
                            val allCourses = repository.getAllCourses()
                            allCourses.forEach { course ->
                                val shouldHave = course.id in selectedCourses
                                val has = session.id in course.memberIds
                                if (shouldHave != has) {
                                    val newMembers = if (shouldHave) course.memberIds + session.id else course.memberIds - session.id
                                    repository.updateCourse(course.copy(memberIds = newMembers.distinct()))
                                }
                            }
                            onSaved()
                        } finally {
                            saving = false
                        }
                    }
                }
            ) { Text(if (saving) "保存中…" else "保存") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(enabled = !saving, onClick = onRequestDelete) {
                    Text("删除账号", color = MaterialTheme.colorScheme.error)
                }
                TextButton(enabled = !saving, onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

@Composable
private fun CourseEditDialog(
    initialCourse: Course?,
    sessions: List<UserSession>,
    onDismiss: () -> Unit,
    onConfirm: (String, List<String>) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initialCourse?.name.orEmpty()) }
    var members by remember { mutableStateOf(initialCourse?.memberIds?.toSet().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (initialCourse == null) "新建课程分组" else "编辑课程分组") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("分组名称（如：高等数学）") },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("选择成员", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                if (sessions.isEmpty()) {
                    Text(
                        "还没有账号，可先保存分组再添加成员。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    sessions.forEach { session ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = session.id in members,
                                onCheckedChange = { checked ->
                                    members = if (checked) members + session.id else members - session.id
                                }
                            )
                            Text(
                                text = session.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name.trim(), members.toList()) }) {
                Text("保存")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("删除分组", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}
