package com.an.notes.feature.editor

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.model.AttachmentType
import com.an.notes.core.common.model.NoteAttachment

/** Dải ảnh & bản vẽ đính kèm của ghi chú (mở Carousel phóng to/vuốt ngang khi chạm). */
@Composable
fun AttachmentGallery(
    attachments: List<NoteAttachment>,
    onRemove: (NoteAttachment) -> Unit,
    onEditDrawing: ((NoteAttachment) -> Unit)? = null,
) {
    val visuals = remember(attachments) {
        attachments.filter { it.type == AttachmentType.IMAGE || it.type == AttachmentType.DRAWING }
    }
    if (visuals.isEmpty()) return

    var previewIndex by remember { mutableStateOf<Int?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        visuals.forEachIndexed { idx, item ->
            val bitmap = remember(item.path, item.createdAt) {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                runCatching { BitmapFactory.decodeFile(item.path, opts) }.getOrNull()
            }
            Box(
                modifier = Modifier
                    .size(width = 140.dp, height = 106.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { previewIndex = idx },
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = stringResource(
                            if (item.type == AttachmentType.DRAWING) R.string.editor_attach_drawing
                            else R.string.editor_attach_photo,
                        ),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (item.type == AttachmentType.DRAWING) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.58f),
                    ) {
                        Icon(
                            Icons.Default.Draw,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(4.dp).size(13.dp),
                        )
                    }
                    if (onEditDrawing != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.62f))
                                .clickable { onEditDrawing(item) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.editor_drawing_edit),
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { onRemove(item) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.editor_attach_remove),
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }

    previewIndex?.let { index ->
        ImageCarouselDialog(
            items = visuals,
            initialIndex = index,
            onDismiss = { previewIndex = null },
            onEditDrawing = onEditDrawing,
        )
    }
}
