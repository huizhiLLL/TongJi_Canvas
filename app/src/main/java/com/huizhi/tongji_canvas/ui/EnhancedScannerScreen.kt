package com.huizhi.tongji_canvas.ui

import android.Manifest
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.huizhi.tongji_canvas.ui.components.AppScaffold
import com.huizhi.tongji_canvas.ui.components.AppTopBar
import com.huizhi.tongji_canvas.ui.components.EmptyStatePanel
import com.huizhi.tongji_canvas.ui.qr.rememberQrScannerController

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun EnhancedScannerScreen(
    onBack: (() -> Unit)? = null,
    title: String = "扫码签到",
    subtitle: String = "对准课堂二维码自动识别",
    onDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val permissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val scannerController = rememberQrScannerController(onDetected)
    var isTorchEnabled by remember { mutableStateOf(false) }

    val cameraController = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        }
    }

    val barcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE, Barcode.FORMAT_AZTEC, Barcode.FORMAT_DATA_MATRIX)
                .build()
        )
    }

    DisposableEffect(Unit) {
        onDispose { barcodeScanner.close() }
    }

    DisposableEffect(lifecycleOwner) {
        cameraController.bindToLifecycle(lifecycleOwner)
        onDispose { cameraController.unbind() }
    }

    LaunchedEffect(permissionState.status) {
        if (permissionState.status is PermissionStatus.Granted) {
            val executor = ContextCompat.getMainExecutor(context)
            cameraController.setImageAnalysisAnalyzer(
                executor,
                MlKitAnalyzer(
                    listOf(barcodeScanner),
                    ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
                    executor,
                    androidx.core.util.Consumer { result ->
                        val matches = result.getValue(barcodeScanner).orEmpty()
                        val value = matches.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                        if (!value.isNullOrBlank()) {
                            scannerController.handleDetected(value)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                )
            )
        }
    }

    LaunchedEffect(isTorchEnabled) {
        if (permissionState.status is PermissionStatus.Granted) {
            try {
                cameraController.enableTorch(isTorchEnabled)
            } catch (e: Exception) {
                isTorchEnabled = false
            }
        }
    }

    if (permissionState.status !is PermissionStatus.Granted) {
        AppScaffold(
            topBar = {
                AppTopBar(title = title, onBack = onBack)
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    icon = Icons.Outlined.QrCodeScanner,
                    title = "需要相机权限",
                    subtitle = "扫码签到需要使用相机识别课堂二维码。\n照片与画面不会上传或保存。",
                    primaryActionLabel = "授予相机权限",
                    onPrimaryAction = { permissionState.launchPermissionRequest() }
                )
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    controller = cameraController
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        ScannerOverlay(paused = scannerController.isPaused)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = Color.White)
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f))
                }
                IconButton(onClick = { isTorchEnabled = !isTorchEnabled }) {
                    Icon(
                        imageVector = if (isTorchEnabled) Icons.Outlined.FlashlightOff else Icons.Outlined.FlashlightOn,
                        contentDescription = if (isTorchEnabled) "关闭手电筒" else "开启手电筒",
                        tint = Color.White
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xCC1A1F2B)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (scannerController.isPaused) Color(0xFF4ADE80) else Color(0xFF7BA7FF))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (scannerController.isPaused) "已识别二维码" else "将二维码放入取景框中央",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                    }
                    val last = scannerController.lastResult
                    if (scannerController.isPaused && !last.isNullOrBlank()) {
                        Text(
                            text = last,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Surface(
                                onClick = {
                                    scannerController.resume()
                                    isTorchEnabled = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF25314A)
                            ) {
                                Text(
                                    text = "重新扫描",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF7BA7FF)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerOverlay(paused: Boolean) {
    val transition = rememberInfiniteTransition(label = "scan_line")
    val lineProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "line_progress"
    )
    val progress = if (paused) 0.5f else lineProgress
    val accent = Color(0xFF5B93FF)

    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val frameSize = size.minDimension * 0.68f
        val left = (size.width - frameSize) / 2f
        val top = (size.height - frameSize) / 2.25f
        val right = left + frameSize
        val bottom = top + frameSize
        val corner = 22.dp.toPx()

        drawRect(color = Color.Black.copy(alpha = 0.45f), size = Size(size.width, top))
        drawRect(color = Color.Black.copy(alpha = 0.45f), topLeft = Offset(0f, bottom), size = Size(size.width, size.height - bottom))
        drawRect(color = Color.Black.copy(alpha = 0.45f), topLeft = Offset(0f, top), size = Size(left, frameSize))
        drawRect(color = Color.Black.copy(alpha = 0.45f), topLeft = Offset(right, top), size = Size(size.width - right, frameSize))

        drawRoundRect(
            color = Color.White.copy(alpha = 0.12f),
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(24.dp.toPx())
        )

        val strokeWidth = 4.dp.toPx()
        drawLine(accent, Offset(left, top + corner), Offset(left, top), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(accent, Offset(left, top), Offset(left + corner, top), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(accent, Offset(right - corner, top), Offset(right, top), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(accent, Offset(right, top), Offset(right, top + corner), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(accent, Offset(left, bottom - corner), Offset(left, bottom), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(accent, Offset(left, bottom), Offset(left + corner, bottom), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(accent, Offset(right - corner, bottom), Offset(right, bottom), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(accent, Offset(right, bottom - corner), Offset(right, bottom), strokeWidth = strokeWidth, cap = StrokeCap.Round)

        val lineY = top + 24.dp.toPx() + (frameSize - 48.dp.toPx()) * progress
        drawLine(
            color = accent,
            start = Offset(left + 20.dp.toPx(), lineY),
            end = Offset(right - 20.dp.toPx(), lineY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
