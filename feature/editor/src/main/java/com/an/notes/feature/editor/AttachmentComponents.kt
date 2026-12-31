package com.an.notes.feature.editor

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.an.notes.core.common.model.AttachmentType
import com.an.notes.core.common.model.NoteAttachment
import com.an.notes.core.data.media.AttachmentStorage
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

private val PLAYBACK_SPEEDS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

/** Bộ thu âm offline (.m4a AAC) an toàn vòng đời, kèm thu mẫu biên độ sóng âm. */
class VoiceRecorderController(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentId: String = ""
    private var currentFile: File? = null
    private var startedAt: Long = 0L
    private val amplitudeSamples = ArrayList<Float>()

    val isRecording: Boolean get() = recorder != null

    fun sampleAmplitude(): Float {
        val rec = recorder ?: return 0f
        val norm = runCatching { (rec.maxAmplitude / 18_000f).coerceIn(0.08f, 1f) }.getOrDefault(0.15f)
        amplitudeSamples.add(norm)
        return norm
    }

    fun start(): Boolean = runCatching {
        stopAndDiscard()
        amplitudeSamples.clear()
        val (id, file) = AttachmentStorage.newAudioFile(context)
        currentId = id
        currentFile = file
        startedAt = System.currentTimeMillis()
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context.applicationContext)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        rec.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(96_000)
            setAudioSamplingRate(44_100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = rec
        true
    }.getOrElse {
        stopAndDiscard()
        false
    }

    fun stopAndSave(): NoteAttachment? {
        val rec = recorder ?: return null
        val file = currentFile
        val id = currentId
        val duration = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
        val wave = downsampleWaveform(amplitudeSamples, 36)
        recorder = null
        currentFile = null
        amplitudeSamples.clear()
        return runCatching {
            rec.stop()
            rec.release()
            if (file != null && file.exists() && file.length() > 0L) {
                NoteAttachment(
                    id = id,
                    type = AttachmentType.AUDIO,
                    path = file.absolutePath,
                    durationMs = duration,
                    createdAt = System.currentTimeMillis(),
                    waveform = wave,
                )
            } else {
                null
            }
        }.getOrElse {
            runCatching { rec.release() }
            if (file != null) runCatching { file.delete() }
            null
        }
    }

    fun stopAndDiscard() {
        val rec = recorder
        val file = currentFile
        recorder = null
        currentFile = null
        amplitudeSamples.clear()
        if (rec != null) {
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
        if (file != null && file.exists()) {
            runCatching { file.delete() }
        }
    }
}

private fun downsampleWaveform(samples: List<Float>, targetCount: Int): List<Float> {
    if (samples.isEmpty()) return emptyList()
    if (samples.size <= targetCount) return samples.map { it.coerceIn(0.1f, 1f) }
    val step = samples.size.toFloat() / targetCount.toFloat()
    return List(targetCount) { i ->
        val start = (i * step).toInt()
        val end = ((i + 1) * step).toInt().coerceAtLeast(start + 1).coerceAtMost(samples.size)
        var maxV = 0.1f
        for (j in start until end) {
            if (samples[j] > maxV) maxV = samples[j]
        }
        maxV.coerceIn(0.1f, 1f)
    }
}

private fun fallbackWaveformFor(id: String, count: Int = 34): List<Float> {
    val seed = id.hashCode()
    return List(count) { i ->
        val wave = abs(sin((i * 0.48 + seed * 0.03))).toFloat()
        (0.22f + wave * 0.7f).coerceIn(0.18f, 0.95f)
    }
}

/** Thanh trạng thái đang ghi âm giọng nói kèm sóng âm động trực tiếp. */
@Composable
fun ActiveRecordingBanner(
    recorder: VoiceRecorderController? = null,
    onStopSave: () -> Unit,
    onCancel: () -> Unit,
) {
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var liveBars by remember { mutableStateOf(List(16) { 0.2f }) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(160L)
            elapsedMs += 160L
            val amp = recorder?.sampleAmplitude() ?: (0.2f + abs(sin(elapsedMs / 250.0)).toFloat() * 0.65f)
            liveBars = (liveBars.drop(1) + amp)
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.editor_recording_label, formatDuration(elapsedMs)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(10.dp))
            val barColor = MaterialTheme.colorScheme.error
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp),
            ) {
                val count = liveBars.size
                val slot = size.width / count.coerceAtLeast(1)
                val barW = (slot * 0.55f).coerceAtLeast(2f)
                liveBars.forEachIndexed { idx, v ->
                    val bh = (size.height * v).coerceAtLeast(4f)
                    val x = idx * slot + (slot - barW) / 2f
                    drawRoundRect(
                        color = barColor.copy(alpha = 0.85f),
                        topLeft = Offset(x, (size.height - bh) / 2f),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW, barW),
                    )
                }
            }
            IconButton(onClick = onCancel) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.editor_drawing_cancel),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            IconButton(onClick = onStopSave) {
                Icon(
                    Icons.Default.Stop,
                    contentDescription = stringResource(R.string.editor_recording_stop),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Dải ảnh & bản vẽ đính kèm của ghi chú (cho phép mở lại chỉnh sửa bản vẽ vector). */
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

    var previewItem by remember { mutableStateOf<NoteAttachment?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        visuals.forEach { item ->
            val bitmap = remember(item.path, item.createdAt) {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                runCatching { BitmapFactory.decodeFile(item.path, opts) }.getOrNull()
            }
            Box(
                modifier = Modifier
                    .size(width = 140.dp, height = 106.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { previewItem = item },
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = stringResource(
                            if (item.type == AttachmentType.DRAWING) R.string.editor_attach_drawing else R.string.editor_attach_photo,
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
                            modifier = Modifier
                                .padding(4.dp)
                                .size(13.dp),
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

    previewItem?.let { item ->
        val fullBmp = remember(item.path, item.createdAt) {
            runCatching { BitmapFactory.decodeFile(item.path) }.getOrNull()
        }
        Dialog(
            onDismissRequest = { previewItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewItem = null },
                contentAlignment = Alignment.Center,
            ) {
                if (fullBmp != null) {
                    Image(
                        bitmap = fullBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                ) {
                    if (item.type == AttachmentType.DRAWING && onEditDrawing != null) {
                        IconButton(onClick = {
                            previewItem = null
                            onEditDrawing(item)
                        }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.editor_drawing_edit),
                                tint = Color.White,
                            )
                        }
                    }
                    IconButton(onClick = { previewItem = null }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.editor_drawing_cancel),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Danh sách bản ghi âm giọng nói kèm trình phát MediaPlayer offline:
 * - Biểu đồ sóng âm tương tác (chạm để tua seek tới vị trí bất kỳ).
 * - Đổi tốc độ phát: `0.75x`, `1x`, `1.25x`, `1.5x`, `2x`.
 */
@Composable
fun AudioAttachmentList(
    attachments: List<NoteAttachment>,
    onRemove: (NoteAttachment) -> Unit,
) {
    val audios = remember(attachments) {
        attachments.filter { it.type == AttachmentType.AUDIO }
    }
    if (audios.isEmpty()) return

    var playingId by remember { mutableStateOf<String?>(null) }
    var progressMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var speedIdx by remember { mutableIntStateOf(1) } // 1.0x default
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    val playbackSpeed = PLAYBACK_SPEEDS[speedIdx]

    fun stopPlayer() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playingId = null
        progressMs = 0L
    }

    fun applySpeed(mp: MediaPlayer, speed: Float) {
        runCatching {
            mp.playbackParams = mp.playbackParams.setSpeed(speed)
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPlayer() }
    }

    LaunchedEffect(playingId) {
        while (playingId != null) {
            val mp = player
            if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                progressMs = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
            }
            delay(100L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        audios.forEach { audio ->
            val isPlaying = playingId == audio.id
            val total = if (isPlaying && durationMs > 0L) durationMs else audio.durationMs.coerceAtLeast(1_000L)
            val ratio = if (isPlaying) (progressMs.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            val bars = remember(audio.id, audio.waveform) {
                audio.waveform.ifEmpty { fallbackWaveformFor(audio.id) }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            if (isPlaying) {
                                stopPlayer()
                            } else {
                                stopPlayer()
                                runCatching {
                                    val mp = MediaPlayer().apply {
                                        setDataSource(audio.path)
                                        prepare()
                                        setOnCompletionListener { stopPlayer() }
                                        start()
                                    }
                                    applySpeed(mp, playbackSpeed)
                                    player = mp
                                    durationMs = mp.duration.toLong().coerceAtLeast(audio.durationMs)
                                    playingId = audio.id
                                }
                            }
                        },
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.editor_audio_pause else R.string.editor_audio_play,
                            ),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(
                                    R.string.editor_audio_label,
                                    formatDuration(if (isPlaying) progressMs else audio.durationMs),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.weight(1f))
                            // Nút chuyển tốc độ phát
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                    .clickable {
                                        speedIdx = (speedIdx + 1) % PLAYBACK_SPEEDS.size
                                        player?.let { if (playingId == audio.id) applySpeed(it, PLAYBACK_SPEEDS[speedIdx]) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = formatSpeed(playbackSpeed),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        // Sóng âm tương tác: chạm vào vị trí bất kỳ để tua (seek)
                        val activeColor = MaterialTheme.colorScheme.primary
                        val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .pointerInput(audio.id, isPlaying, total) {
                                    detectTapGestures { offset ->
                                        val targetRatio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        if (isPlaying) {
                                            val seekMs = (targetRatio * total).toInt()
                                            runCatching {
                                                player?.seekTo(seekMs)
                                                progressMs = seekMs.toLong()
                                            }
                                        }
                                    }
                                },
                        ) {
                            val count = bars.size
                            val slot = size.width / count.coerceAtLeast(1)
                            val barW = (slot * 0.58f).coerceAtLeast(2f)
                            bars.forEachIndexed { idx, amp ->
                                val barRatio = idx.toFloat() / count.coerceAtLeast(1).toFloat()
                                val bh = (size.height * amp).coerceAtLeast(4f)
                                val x = idx * slot + (slot - barW) / 2f
                                drawRoundRect(
                                    color = if (barRatio <= ratio) activeColor else inactiveColor,
                                    topLeft = Offset(x, (size.height - bh) / 2f),
                                    size = Size(barW, bh),
                                    cornerRadius = CornerRadius(barW, barW),
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            if (isPlaying) stopPlayer()
                            onRemove(audio)
                        },
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.editor_attach_remove),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun formatSpeed(speed: Float): String =
    if (speed == 1.0f || speed == 2.0f) "${speed.toInt()}x" else "${speed}x"

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1_000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
