package com.huizhi.tongji_canvas.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.huizhi.tongji_canvas.data.SignStatus
import com.huizhi.tongji_canvas.ui.theme.semanticColors
import androidx.compose.foundation.isSystemInDarkTheme

data class SignStatusPresentation(
    val label: String,
    val tone: StatusTone,
    val icon: ImageVector,
    val priority: Int
)

fun signStatusPresentation(status: SignStatus): SignStatusPresentation = when (status) {
    SignStatus.SUCCESS -> SignStatusPresentation("签到成功", StatusTone.Success, Icons.Outlined.CheckCircle, 4)
    SignStatus.ALREADY_SIGNED -> SignStatusPresentation("已签到过", StatusTone.AlreadySigned, Icons.Outlined.CheckCircle, 5)
    SignStatus.QR_EXPIRED -> SignStatusPresentation("二维码已过期", StatusTone.Warning, Icons.Outlined.Schedule, 1)
    SignStatus.CREDENTIAL_EXPIRED -> SignStatusPresentation("凭据已失效", StatusTone.Danger, Icons.Outlined.WarningAmber, 0)
    SignStatus.NOT_ENROLLED -> SignStatusPresentation("未加入课程", StatusTone.Warning, Icons.Outlined.WarningAmber, 2)
    SignStatus.NETWORK_ERROR -> SignStatusPresentation("网络异常", StatusTone.Warning, Icons.Outlined.WarningAmber, 2)
    SignStatus.FAILED -> SignStatusPresentation("签到失败", StatusTone.Danger, Icons.Outlined.ErrorOutline, 3)
}

@Composable
fun SignProgressBar(
    successCount: Int,
    alreadyCount: Int,
    failedCount: Int,
    pendingCount: Int,
    modifier: Modifier = Modifier
) {
    val semantic = semanticColors(isSystemInDarkTheme())
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (successCount > 0) {
            Box(
                Modifier
                    .weight(successCount.toFloat())
                    .fillMaxHeight()
                    .background(semantic.success)
            )
        }
        if (alreadyCount > 0) {
            Box(
                Modifier
                    .weight(alreadyCount.toFloat())
                    .fillMaxHeight()
                    .background(semantic.info)
            )
        }
        if (failedCount > 0) {
            Box(
                Modifier
                    .weight(failedCount.toFloat())
                    .fillMaxHeight()
                    .background(semantic.danger)
            )
        }
        if (pendingCount > 0) {
            Box(
                Modifier
                    .weight(pendingCount.toFloat())
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}
