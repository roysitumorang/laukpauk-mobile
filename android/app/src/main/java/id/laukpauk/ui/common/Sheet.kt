package id.laukpauk.ui.common

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import com.google.android.material.bottomsheet.BottomSheetDialog
import id.laukpauk.ui.theme.LaukpaukTheme

/** Shows a bottom sheet over the screen; [content] gets the function that closes it. */
internal fun ComponentActivity.showSheet(content: @Composable (dismiss: () -> Unit) -> Unit) {
    val sheet = BottomSheetDialog(this)
    sheet.setContentView(
        ComposeView(this).apply { setContent { LaukpaukTheme { Surface { content(sheet::dismiss) } } } },
    )
    sheet.show()
}
