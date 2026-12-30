package com.an.notes.core.ui.security

import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.an.notes.core.ui.locale.LocalHostActivity

/**
 * Bật cờ FLAG_SECURE khi một ghi chú đã mở khoá đang được hiển thị.
 *
 * Tác dụng:
 *  - Chặn chụp màn hình và quay màn hình (Android trả về ảnh đen).
 *  - Nội dung không xuất hiện trong ảnh thumbnail của Recents (API 33+ dùng
 *    thêm setRecentsScreenshotEnabled(false); các bản cũ FLAG_SECURE đã che sẵn).
 *
 * Cờ được gỡ khi màn hình soạn thảo bị huỷ, nên không ảnh hưởng các màn hình khác.
 * Nếu không lấy được Activity (ví dụ cây Compose không có Activity host) thì
 * không làm gì — im lặng bỏ qua, không ném lỗi.
 */
@Composable
fun SecureScreenEffect(enabled: Boolean) {
    val activity = LocalHostActivity.current
    DisposableEffect(enabled, activity) {
        val window = activity?.window
        if (enabled && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.setRecentsScreenshotEnabled(false)
            }
        }
        onDispose {
            if (enabled && window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    activity.setRecentsScreenshotEnabled(true)
                }
            }
        }
    }
}
