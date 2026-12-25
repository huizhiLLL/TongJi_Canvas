package com.huizhi.tongji_canvas.ui

import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebSettings
import android.webkit.WebResourceRequest
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.huizhi.tongji_canvas.data.CredentialVerifier
import com.huizhi.tongji_canvas.data.OAuth2Tokens
import com.huizhi.tongji_canvas.data.SessionRepository
import com.huizhi.tongji_canvas.data.VerificationResult
import com.huizhi.tongji_canvas.ui.components.AppScaffold
import com.huizhi.tongji_canvas.ui.components.AppSecondaryButton
import com.huizhi.tongji_canvas.ui.components.AppTopBar
import com.huizhi.tongji_canvas.ui.components.StatusBadge
import com.huizhi.tongji_canvas.ui.components.StatusTone
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OAuth2LoginScreen(
    repository: SessionRepository,
    @Suppress("UNUSED_PARAMETER") initialUrl: String,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentUrl: MutableState<String> = remember { mutableStateOf("") }
    val webViewRef: MutableState<WebView?> = remember { mutableStateOf(null) }
    val isLoginDetected: MutableState<Boolean> = remember { mutableStateOf(false) }
    val isVerifying: MutableState<Boolean> = remember { mutableStateOf(false) }
    val errorMessage: MutableState<String?> = remember { mutableStateOf(null) }
    val countdown: MutableState<Int> = remember { mutableStateOf(0) }
    val isMobileUA: MutableState<Boolean> = remember { mutableStateOf(true) }
    val loginJob: MutableState<Job?> = remember { mutableStateOf(null) }

    val loginUrl = CredentialVerifier.PROBE_URL

    fun getUserAgent(): String {
        return if (isMobileUA.value) {
            // 手机UA - 包含Mobile标识，模拟真实Android设备
            "Mozilla/5.0 (Linux; Android 13; SM-G998B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/139.0.0.0 Mobile Safari/537.36"
        } else {
            // 电脑UA - 不包含Mobile标识，模拟Windows桌面Chrome
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/139.0.0.0 Safari/537.36"
        }
    }
    
    // 获取屏幕尺寸模拟的JavaScript代码
    fun getScreenSimulationJS(): String {
        return if (isMobileUA.value) {
            // 手机屏幕尺寸
            """
            (function() {
                // 设置viewport meta标签
                var viewport = document.querySelector('meta[name="viewport"]');
                if (!viewport) {
                    viewport = document.createElement('meta');
                    viewport.name = 'viewport';
                    document.head.appendChild(viewport);
                }
                viewport.content = 'width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no';
                
                // 模拟手机屏幕尺寸
                Object.defineProperty(screen, 'width', { value: 360, writable: false });
                Object.defineProperty(screen, 'height', { value: 640, writable: false });
                Object.defineProperty(screen, 'availWidth', { value: 360, writable: false });
                Object.defineProperty(screen, 'availHeight', { value: 640, writable: false });
                Object.defineProperty(window, 'innerWidth', { value: 360, writable: false });
                Object.defineProperty(window, 'innerHeight', { value: 640, writable: false });
                Object.defineProperty(window, 'outerWidth', { value: 360, writable: false });
                Object.defineProperty(window, 'outerHeight', { value: 640, writable: false });
                Object.defineProperty(document.documentElement, 'clientWidth', { value: 360, writable: false });
                Object.defineProperty(document.documentElement, 'clientHeight', { value: 640, writable: false });
                
                // 触发resize事件
                window.dispatchEvent(new Event('resize'));
            })();
            """
        } else {
            // 电脑屏幕尺寸 - 确保innerWidth > 900
            """
            (function() {
                // 设置viewport meta标签
                var viewport = document.querySelector('meta[name="viewport"]');
                if (!viewport) {
                    viewport = document.createElement('meta');
                    viewport.name = 'viewport';
                    document.head.appendChild(viewport);
                }
                viewport.content = 'width=1920, initial-scale=1.0';
                
                // 模拟电脑屏幕尺寸 - 确保宽度大于900
                Object.defineProperty(screen, 'width', { value: 1920, writable: false });
                Object.defineProperty(screen, 'height', { value: 1080, writable: false });
                Object.defineProperty(screen, 'availWidth', { value: 1920, writable: false });
                Object.defineProperty(screen, 'availHeight', { value: 1080, writable: false });
                Object.defineProperty(window, 'innerWidth', { value: 1920, writable: false });
                Object.defineProperty(window, 'innerHeight', { value: 1080, writable: false });
                Object.defineProperty(window, 'outerWidth', { value: 1920, writable: false });
                Object.defineProperty(window, 'outerHeight', { value: 1080, writable: false });
                Object.defineProperty(document.documentElement, 'clientWidth', { value: 1920, writable: false });
                Object.defineProperty(document.documentElement, 'clientHeight', { value: 1080, writable: false });
                
                // 强制覆盖检测函数
                var originalMatch = String.prototype.match;
                String.prototype.match = function(regex) {
                    if (this === navigator.userAgent.toLowerCase()) {
                        return null; // 返回null表示不是移动设备
                    }
                    return originalMatch.call(this, regex);
                };
                
                // 触发resize事件
                window.dispatchEvent(new Event('resize'));
            })();
            """
        }
    }
    
    // 获取检测覆盖的JavaScript代码
    fun getDetectionOverrideJS(): String {
        return if (isMobileUA.value) {
            // 手机模式 - 确保检测为移动设备
            """
            (function() {
                // 覆盖检测逻辑，确保被识别为移动设备
                var originalMatch = String.prototype.match;
                String.prototype.match = function(regex) {
                    if (this === navigator.userAgent.toLowerCase()) {
                        return ['android']; // 返回匹配结果表示是移动设备
                    }
                    return originalMatch.call(this, regex);
                };
            })();
            """
        } else {
            // 电脑模式 - 确保检测为桌面设备
            """
            (function() {
                // 覆盖检测逻辑，确保不被识别为移动设备
                var originalMatch = String.prototype.match;
                String.prototype.match = function(regex) {
                    if (this === navigator.userAgent.toLowerCase()) {
                        return null; // 返回null表示不是移动设备
                    }
                    return originalMatch.call(this, regex);
                };
                
                // 确保window.innerWidth > 900
                Object.defineProperty(window, 'innerWidth', { 
                    value: 1920, 
                    writable: false,
                    configurable: false
                });
            })();
            """
        }
    }
    
    // 获取早期覆盖的JavaScript代码（在页面开始加载时注入）
    fun getEarlyOverrideJS(): String {
        return if (isMobileUA.value) {
            // 手机模式
            """
            (function() {
                console.log('AndroidOverride: 开始手机模式覆盖');
                
                // 立即覆盖检测逻辑
                var originalMatch = String.prototype.match;
                String.prototype.match = function(regex) {
                    if (this === navigator.userAgent.toLowerCase()) {
                        console.log('AndroidOverride: 手机模式UA匹配');
                        return ['android']; // 返回匹配结果表示是移动设备
                    }
                    return originalMatch.call(this, regex);
                };
                
                // 设置移动设备屏幕尺寸
                try {
                    Object.defineProperty(window, 'innerWidth', { value: 360, writable: false, configurable: false });
                    Object.defineProperty(window, 'innerHeight', { value: 640, writable: false, configurable: false });
                    console.log('AndroidOverride: 设置手机屏幕尺寸 360x640');
                } catch(e) {
                    console.log('AndroidOverride: 设置屏幕尺寸失败', e);
                }
                
                // 通知Android端
                if (typeof AndroidOverride !== 'undefined') {
                    AndroidOverride.forceOverride();
                }
            })();
            """
        } else {
            // 电脑模式
            """
            (function() {
                console.log('AndroidOverride: 开始电脑模式覆盖');
                
                // 立即覆盖检测逻辑
                var originalMatch = String.prototype.match;
                String.prototype.match = function(regex) {
                    if (this === navigator.userAgent.toLowerCase()) {
                        console.log('AndroidOverride: 电脑模式UA匹配，返回null');
                        return null; // 返回null表示不是移动设备
                    }
                    return originalMatch.call(this, regex);
                };
                
                // 设置桌面设备屏幕尺寸，确保innerWidth > 900
                try {
                    Object.defineProperty(window, 'innerWidth', { value: 1920, writable: false, configurable: false });
                    Object.defineProperty(window, 'innerHeight', { value: 1080, writable: false, configurable: false });
                    console.log('AndroidOverride: 设置电脑屏幕尺寸 1920x1080');
                } catch(e) {
                    console.log('AndroidOverride: 设置屏幕尺寸失败', e);
                }
                
                // 通知Android端
                if (typeof AndroidOverride !== 'undefined') {
                    AndroidOverride.forceOverride();
                }
            })();
            """
        }
    }
    
    // 初始化WebView并清除残留数据
    fun initializeWebView() {
        webViewRef.value?.let { webView ->
            println("清除WebView残留数据...")
            // 清除cookies
            val cookieManager = android.webkit.CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
            
            // 清除WebView缓存
            webView.clearCache(true)
            webView.clearHistory()
            webView.clearFormData()
            
            // 重置状态
            loginJob.value?.cancel()
            loginJob.value = null
            isLoginDetected.value = false
            isVerifying.value = false
            errorMessage.value = null
            countdown.value = 0
            
            // 设置User-Agent
            webView.settings.userAgentString = getUserAgent()
            println("设置User-Agent: ${getUserAgent()}")
            
            // 强制刷新缓存以确保UA生效
            webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE
            
            // 加载登录URL
            webView.loadUrl(loginUrl)
            println("WebView初始化完成，加载URL: $loginUrl")
        }
    }
    
    fun verifyAndSaveNow(initialDelayMs: Long = 0L) {
        if (isVerifying.value) return
        loginJob.value?.cancel()
        loginJob.value = scope.launch {
            isLoginDetected.value = true
            isVerifying.value = true
            errorMessage.value = null
            var lastError = "未获取到有效的登录凭据，请重新登录"
            var attempt = 0
            val maxAttempts = 3
            while (attempt < maxAttempts) {
                val waitMs = if (attempt == 0) initialDelayMs else 2000L
                if (waitMs > 0) {
                    var remaining = (waitMs / 1000L).toInt().coerceAtLeast(1)
                    countdown.value = remaining
                    while (remaining > 0) {
                        delay(1000)
                        remaining--
                        countdown.value = remaining
                    }
                }
                countdown.value = 0
                val cookieManager = android.webkit.CookieManager.getInstance()
                cookieManager.flush()
                val canvasCookies = cookieManager.getCookie("https://canvas.tongji.edu.cn")
                if (canvasCookies.isNullOrBlank()) {
                    lastError = "未读取到 Canvas 登录凭据，请确认已完成登录"
                } else {
                    when (val result = CredentialVerifier.verifyDetailed(canvasCookies)) {
                        is VerificationResult.Verified -> {
                            val tokens = OAuth2Tokens(
                                accessToken = canvasCookies,
                                refreshToken = null,
                                expiresIn = 3600L
                            )
                            repository.addOrUpdateSession(result.account.displayName, tokens, result.account.studentId)
                            isVerifying.value = false
                            loginJob.value = null
                            onSaved()
                            return@launch
                        }
                        VerificationResult.Invalid -> {
                            lastError = if (canvasCookies.contains("_canvas_middle_session=")) {
                                "凭据已失效或未通过认证，请重新登录或重试"
                            } else {
                                "尚未获取到完整会话凭据，请重新登录或稍后重试"
                            }
                            // 回调刚结束时中间会话 Cookie 可能尚未写入，前两次失败自动短等待重试
                            if (!canvasCookies.contains("_canvas_middle_session=") && attempt < maxAttempts - 1) {
                                attempt++
                                continue
                            }
                            break
                        }
                        VerificationResult.NetworkError -> {
                            lastError = "网络异常导致验证失败，请检查网络后点击重试"
                            attempt++
                            if (attempt >= maxAttempts) break
                            continue
                        }
                    }
                }
                attempt++
            }
            countdown.value = 0
            isVerifying.value = false
            isLoginDetected.value = false
            errorMessage.value = lastError
        }
    }

    // 延迟提取cookies的函数
    fun delayedExtractCookies() {
        if (!isLoginDetected.value && !isVerifying.value) {
            val cookies = android.webkit.CookieManager.getInstance().getCookie("https://canvas.tongji.edu.cn")
            if (cookies != null && cookies.contains("_canvas_middle_session=")) {
                verifyAndSaveNow(initialDelayMs = 1500L)
            }
        }
    }

    fun resetForRelogin() {
        loginJob.value?.cancel()
        loginJob.value = null
        isLoginDetected.value = false
        isVerifying.value = false
        countdown.value = 0
        errorMessage.value = null
        val cookieManager = android.webkit.CookieManager.getInstance()
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
        webViewRef.value?.let { webView ->
            webView.clearCache(true)
            webView.loadUrl(loginUrl)
        }
    }

    fun applyUserAgentMode(targetMobile: Boolean) {
        if (isMobileUA.value == targetMobile) return
        isMobileUA.value = targetMobile
        webViewRef.value?.let { webView ->
            webView.clearCache(true)
            val cookieManager = android.webkit.CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            cookieManager.flush()

            webView.settings.userAgentString = getUserAgent()
            webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE
            println("切换User-Agent: ${getUserAgent()}")

            isLoginDetected.value = false
            countdown.value = 0

            webView.loadUrl(loginUrl)
            println("重新加载URL: $loginUrl")

            webView.postDelayed({
                val earlyOverrideJS = getEarlyOverrideJS()
                webView.evaluateJavascript(earlyOverrideJS, null)
                println("切换后立即注入覆盖JS: ${if (isMobileUA.value) "手机模式" else "电脑模式"}")
            }, 50)
        }
    }


    fun handleBack() {
        if (isVerifying.value) {
            loginJob.value?.cancel()
            loginJob.value = null
            isVerifying.value = false
            isLoginDetected.value = false
            countdown.value = 0
            return
        }
        val webView = webViewRef.value
        if (webView != null && webView.canGoBack()) webView.goBack() else onSaved()
    }

    BackHandler { handleBack() }

    AppScaffold(
        topBar = {
            AppTopBar(
                title = "添加账号",
                subtitle = "同济统一身份认证",
                onBack = { handleBack() }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = when {
                    errorMessage.value != null -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                    isLoginDetected.value -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    else -> MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (errorMessage.value != null) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                                )
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = when {
                                errorMessage.value != null -> "凭据验证未通过"
                                isVerifying.value -> {
                                    if (countdown.value > 0) "登录成功，${countdown.value} 秒后验证凭据…"
                                    else "正在提取并验证凭据…"
                                }
                                else -> "请在下方完成统一认证登录"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusBadge(
                            text = when {
                                errorMessage.value != null -> "待处理"
                                isVerifying.value -> "已捕获"
                                else -> "等待登录"
                            },
                            tone = when {
                                errorMessage.value != null -> StatusTone.Warning
                                isVerifying.value -> StatusTone.Success
                                else -> StatusTone.Neutral
                            }
                        )
                    }
                    if (errorMessage.value != null) {
                        Text(
                            text = errorMessage.value.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppSecondaryButton(
                                text = "重试验证",
                                onClick = { verifyAndSaveNow(initialDelayMs = 0L) },
                                modifier = Modifier.weight(1f),
                                minHeight = 40
                            )
                            AppSecondaryButton(
                                text = "重新登录",
                                onClick = { resetForRelogin() },
                                modifier = Modifier.weight(1f),
                                minHeight = 40
                            )
                        }
                    } else if (!isVerifying.value) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "登录成功后页面若显示跳转异常属正常现象，请稍候",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = isMobileUA.value,
                    onClick = { applyUserAgentMode(true) },
                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                    icon = { Icon(Icons.Outlined.PhoneIphone, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("移动端浏览器", maxLines = 1)
                }
                SegmentedButton(
                    selected = !isMobileUA.value,
                    onClick = { applyUserAgentMode(false) },
                    shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
                    icon = { Icon(Icons.Outlined.Computer, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("桌面端浏览器", maxLines = 1)
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Box(Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewRef.value = this
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                settings.loadsImagesAutomatically = true
                                settings.javaScriptCanOpenWindowsAutomatically = true
                                settings.setSupportMultipleWindows(true)
                                settings.userAgentString = getUserAgent()
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                addJavascriptInterface(object {
                                    @android.webkit.JavascriptInterface
                                    fun forceOverride() {}
                                }, "AndroidOverride")
                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        if (url != null) currentUrl.value = url
                                        view?.let { webView ->
                                            val earlyOverrideJS = getEarlyOverrideJS()
                                            webView.evaluateJavascript(earlyOverrideJS, null)
                                            webView.postDelayed({ webView.evaluateJavascript(earlyOverrideJS, null) }, 100)
                                        }
                                    }

                                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                        if (url == null) return false
                                        currentUrl.value = url
                                        if (isCanvasAuthenticatedUrl(url)) delayedExtractCookies()
                                        return !(url.startsWith("http://") || url.startsWith("https://"))
                                    }

                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                        val u = request?.url?.toString() ?: return false
                                        currentUrl.value = u
                                        if (request.isForMainFrame && isCanvasAuthenticatedUrl(u)) delayedExtractCookies()
                                        return !(u.startsWith("http://") || u.startsWith("https://"))
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        if (url != null) currentUrl.value = url
                                        view?.let { webView ->
                                            webView.evaluateJavascript(getScreenSimulationJS(), null)
                                            val detectionOverrideJS = getDetectionOverrideJS()
                                            val earlyOverrideJS = getEarlyOverrideJS()
                                            webView.evaluateJavascript(detectionOverrideJS, null)
                                            webView.evaluateJavascript(earlyOverrideJS, null)
                                            webView.postDelayed({
                                                webView.evaluateJavascript(earlyOverrideJS, null)
                                                webView.evaluateJavascript(detectionOverrideJS, null)
                                            }, 500)
                                        }
                                        if (url != null && isCanvasAuthenticatedUrl(url)) delayedExtractCookies()
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: android.webkit.WebResourceError?
                                    ) {
                                        super.onReceivedError(view, request, error)
                                        if (request?.isForMainFrame == true && !isVerifying.value && errorMessage.value == null) {
                                            errorMessage.value = "页面加载失败，请检查网络后重试，或点击下方重试"
                                        }
                                    }
                                }
                                initializeWebView()
                            }
                        },
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                    )
                }
            }

            Text(
                text = "需要微信扫码登录时，可切换到桌面端浏览器后刷新页面",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

private fun isCanvasAuthenticatedUrl(url: String): Boolean {
    return url.startsWith("https://canvas.tongji.edu.cn/") &&
        url.contains("/lms/mobile/forscan") &&
        !url.contains("login") &&
        !url.contains("oauth2") &&
        !url.contains("openid_connect")
}
