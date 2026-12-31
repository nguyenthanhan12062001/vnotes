package com.an.notes.core.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Kết nối thẻ ghi chú ở màn hình danh sách với khung trình soạn thảo để tạo
 * hiệu ứng chuyển cảnh Container Transform mượt mà khi mở hoặc đóng ghi chú.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedNoteBounds(noteId: Long): Modifier {
    if (noteId <= 0L) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@sharedNoteBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "note_card_$noteId"),
            animatedVisibilityScope = animatedScope,
            boundsTransform = { _, _ ->
                spring(dampingRatio = 0.86f, stiffness = 360f)
            },
        )
    }
}
