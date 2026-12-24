package id.laukpauk.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import id.laukpauk.R

/** A small text with an arrow that opens a menu of [options]. [title] is a first line that only closes the menu. */
@Composable
fun <T> MenuText(
    text: String,
    options: List<T>,
    label: @Composable (T) -> String,
    onPick: (T) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    style: TextStyle = MaterialTheme.typography.labelSmall,
) {
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(Modifier.clickable(role = Role.DropdownList) { isOpen = true }, verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = style)
            Icon(painterResource(R.drawable.ic_arrow_drop_down), null, tint = Color.Unspecified)
        }
        DropdownMenu(isOpen, { isOpen = false }) {
            if (title != null) {
                DropdownMenuItem({ Text(title) }, { isOpen = false })
            }
            options.forEach { option ->
                DropdownMenuItem(
                    { Text(label(option)) },
                    {
                        isOpen = false
                        onPick(option)
                    },
                )
            }
        }
    }
}
