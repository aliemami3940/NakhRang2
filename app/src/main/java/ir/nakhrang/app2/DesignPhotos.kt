package ir.nakhrang.app2

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.math.roundToInt

class DesignPhotoFileProvider : FileProvider()

private fun photoFile(context: Context, id: Long) = File(context.filesDir, "design_photo_$id.jpg")

@Composable
internal fun DesignPhoto(id: Long, modifier: Modifier, revision: Int, maxSide: Int) {
    val file = photoFile(LocalContext.current, id)
    // A fresh state on revision changes drops the old image immediately, including on deletion.
    key(id, revision, maxSide) {
        val bitmap by produceState<Bitmap?>(initialValue = null, key1 = file) {
            value = withContext(Dispatchers.IO) {
                try {
                    if (file.isFile) decodePhoto(maxSide) { file.inputStream() } else null
                } catch (_: IOException) {
                    null
                }
            }
        }
        bitmap?.let { Image(it.asImageBitmap(), "تصویر طرح", modifier, contentScale = ContentScale.Fit) }
    }
}

@Composable
internal fun DesignPhotoEditor(id: Long, revision: Int, onPhotoChanged: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = LocalLifecycleOwner.current.lifecycleScope
    val file = photoFile(context, id)
    var enlarged by rememberSaveable(id) { mutableStateOf(false) }
    var capturePending by rememberSaveable(id) { mutableStateOf(false) }
    var saving by remember(id) { mutableStateOf(false) }
    val capture = remember(id) { File(File(context.cacheDir, "captured_photos"), "capture_$id.jpg") }

    fun save(source: Uri, capturedFile: File? = null) {
        saving = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    try {
                        val photo = decodePhoto(2560, readOrientation = true) {
                            context.contentResolver.openInputStream(source)
                        }
                        checkNotNull(photo)
                        val temp = File.createTempFile("design_photo_", ".tmp", context.filesDir)
                        try {
                            temp.outputStream().use { check(photo.compress(Bitmap.CompressFormat.JPEG, 94, it)) }
                            check(temp.renameTo(file))
                        } finally {
                            temp.delete()
                        }
                    } finally {
                        capturedFile?.delete()
                    }
                }
                onPhotoChanged()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Toast.makeText(context, "ذخیرهٔ تصویر انجام نشد.", Toast.LENGTH_SHORT).show()
            } finally {
                saving = false
            }
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) save(uri)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        capturePending = false
        if (success) save(Uri.fromFile(capture), capture) else capture.delete()
    }
    val hasPhoto = remember(file, revision) { file.isFile }
    if (hasPhoto) {
        DesignPhoto(id, Modifier.fillMaxWidth().height(100.dp).clickable { enlarged = true }, revision, maxSide = 512)
        TextButton(
            enabled = !saving && !capturePending,
            onClick = {
                if (file.delete()) onPhotoChanged()
                else Toast.makeText(context, "حذف تصویر انجام نشد.", Toast.LENGTH_SHORT).show()
            }
        ) { Text("حذف تصویر") }
    }
    Row {
        TextButton(enabled = !saving && !capturePending, onClick = { gallery.launch("image/*") }) { Text("گالری") }
        TextButton(
            enabled = !saving && !capturePending,
            onClick = {
                try {
                    capture.parentFile?.mkdirs()
                    if (capture.exists()) check(capture.delete())
                    check(capture.createNewFile())
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.photos", capture)
                    capturePending = true
                    camera.launch(uri)
                } catch (error: Exception) {
                    capturePending = false
                    capture.delete()
                    Toast.makeText(context, "دوربین در دسترس نیست.", Toast.LENGTH_SHORT).show()
                }
            }
        ) { Text("دوربین") }
    }
    if (enlarged && hasPhoto) AlertDialog(
        onDismissRequest = { enlarged = false },
        title = { Text("تصویر طرح") },
        text = { DesignPhoto(id, Modifier.fillMaxWidth().height(320.dp), revision, maxSide = 1600) },
        confirmButton = { TextButton(onClick = { enlarged = false }) { Text("بستن") } }
    )
}

private fun decodePhoto(
    maxSide: Int,
    readOrientation: Boolean = false,
    openStream: () -> InputStream?
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val sourceSide = maxOf(bounds.outWidth, bounds.outHeight)
    if (sourceSide <= 0) return null

    var sample = 1
    while (sourceSide / (sample * 2) >= maxSide) sample *= 2
    val bitmap = openStream()?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return null

    val actualSide = maxOf(bitmap.width, bitmap.height)
    val scaled = if (actualSide > maxSide) {
        val ratio = maxSide.toFloat() / actualSide
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).roundToInt().coerceAtLeast(1),
            (bitmap.height * ratio).roundToInt().coerceAtLeast(1),
            true
        )
    } else bitmap
    if (!readOrientation) return scaled

    val orientation = runCatching {
        openStream()?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
    }.getOrNull()
    val transform = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> transform.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            transform.setRotate(90f)
            transform.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> transform.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            transform.setRotate(270f)
            transform.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> transform.setRotate(270f)
    }
    return if (transform.isIdentity) scaled
    else Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, transform, true)
}
