package id.laukpauk.ui.common

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.ui.theme.LaukpaukTheme
import java.io.File
import java.io.IOException

/**
 * Camera / gallery picker: a small sheet "Dari Kamera" / "Dari Galery Handphone", the system photo picker (no storage
 * permission) or the camera into the FileProvider cache dir with the CAMERA permission. Create it in the fragment's
 * `onCreate` (it registers activity-result launchers, which must happen before the fragment is STARTED) and call
 * [show] from a click.
 */
class ImagePicker(private val fragment: Fragment, private val callback: Callback) {

    fun interface Callback {
        /** The picked image as a file in the app cache (copied from the content URI). */
        fun onPicked(image: File)
    }

    /** The file the camera is currently writing to. */
    private var cameraTarget: File? = null

    private val pickLauncher =
        fragment.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { onGalleryResult(it) }

    private val takeLauncher = fragment.registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val target = cameraTarget
        cameraTarget = null
        if (ok && target != null && target.exists() && target.length() > 0) {
            callback.onPicked(target)
        }
    }

    private val permissionLauncher =
        fragment.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                launchCamera()
            }
        }

    /** Shows the source chooser. */
    fun show() {
        if (!fragment.isAdded) {
            return
        }
        fragment.showSheet { dismiss ->
            ImageSources(
                onCamera = {
                    dismiss()
                    openCamera()
                },
                onGallery = {
                    dismiss()
                    openGallery()
                },
            )
        }
    }

    private fun openCamera() {
        val granted = ContextCompat.checkSelfPermission(fragment.requireContext(), Manifest.permission.CAMERA)
        if (granted == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        if (!fragment.isAdded) {
            return
        }
        try {
            val context = fragment.requireContext()
            val target = File(imagesDir(context), "IMG_${System.currentTimeMillis()}.jpg")
            cameraTarget = target
            takeLauncher.launch(FileProvider.getUriForFile(context, context.packageName + ".fileprovider", target))
        } catch (e: RuntimeException) {
            cameraTarget = null
        }
    }

    private fun openGallery() {
        pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private fun onGalleryResult(uri: Uri?) {
        if (uri == null || !fragment.isAdded) {
            return
        }
        val context = fragment.requireContext().applicationContext
        val executors = AppContainer.from(context).executors
        executors.diskIO().execute {
            val copy = try {
                copyToCache(context, uri)
            } catch (e: IOException) {
                null
            }
            if (copy != null) {
                executors.mainThread().execute { callback.onPicked(copy) }
            }
        }
    }

    private companion object {

        fun imagesDir(context: Context): File = File(context.cacheDir, "images").apply { mkdirs() }

        /** Copies the picked content Uri into cacheDir/images (uploads need a File). Runs on a background thread. */
        fun copyToCache(context: Context, uri: Uri): File? {
            val extension = if (context.contentResolver.getType(uri) == "image/png") ".png" else ".jpg"
            val target = File(imagesDir(context), "PICK_${System.currentTimeMillis()}$extension")
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { from -> target.outputStream().use { to -> from.copyTo(to) } }
            return target
        }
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
