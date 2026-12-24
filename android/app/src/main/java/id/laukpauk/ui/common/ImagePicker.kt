package id.laukpauk.ui.common

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import id.laukpauk.R
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.theme.LaukpaukTheme
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Camera / gallery picker: the returned function opens a small sheet "Dari Kamera" / "Dari Galery Handphone", then the
 * system photo picker (no storage permission) or the camera, which writes into the FileProvider cache dir and needs the
 * CAMERA permission. [onPicked] gets the image as a file in the app cache.
 */
@Composable
fun ScreenHost.rememberImagePicker(onPicked: (File) -> Unit): () -> Unit {
    val copying = rememberCoroutineScope()
    /** The file the camera is currently writing to. */
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            copying.launch { copyToCache(activity.applicationContext, uri)?.let(onPicked) }
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { isTaken ->
        val image = target?.let(::File)
        target = null
        if (isTaken && image != null && image.length() > 0) {
            onPicked(image)
        }
    }
    fun launchCamera() {
        try {
            val image = File(imagesDir(activity), "IMG_${System.currentTimeMillis()}.jpg")
            target = image.path
            camera.launch(FileProvider.getUriForFile(activity, activity.packageName + ".fileprovider", image))
        } catch (e: RuntimeException) {
            target = null
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            launchCamera()
        }
    }
    return {
        sheet { dismiss ->
            ImageSources(
                onCamera = {
                    dismiss()
                    val granted = ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA)
                    if (granted == PackageManager.PERMISSION_GRANTED) {
                        launchCamera()
                    } else {
                        permission.launch(Manifest.permission.CAMERA)
                    }
                },
                onGallery = {
                    dismiss()
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            )
        }
    }
}

private fun imagesDir(context: Context): File = File(context.cacheDir, "images").apply { mkdirs() }

/** A copy of the picked content [uri] in the cache (uploads need a File); null when it fails. */
private suspend fun copyToCache(context: Context, uri: Uri): File? = withContext(Dispatchers.IO) {
    try {
        val extension = if (context.contentResolver.getType(uri) == "image/png") ".png" else ".jpg"
        val copy = File(imagesDir(context), "PICK_${System.currentTimeMillis()}$extension")
        context.contentResolver.openInputStream(uri)?.use { from ->
            copy.outputStream().use { to -> from.copyTo(to) }
            copy
        }
    } catch (e: IOException) {
        null
    }
}

@Composable
private fun ImageSources(onCamera: () -> Unit, onGallery: () -> Unit) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Source(R.drawable.ic_camera_alt, stringResource(R.string.account_image_from_camera), onCamera)
        Source(R.drawable.ic_photo_library, stringResource(R.string.account_image_from_gallery), onGallery)
    }
}

@Composable
private fun Source(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).height(56.dp).padding(horizontal = 16.dp),
        Arrangement.spacedBy(32.dp),
        Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, Modifier.size(24.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun ImageSourcesPreview() = LaukpaukTheme { ImageSources({}, {}) }
