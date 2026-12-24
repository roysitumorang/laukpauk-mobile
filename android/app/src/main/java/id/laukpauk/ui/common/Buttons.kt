package id.laukpauk.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.ui.theme.LaukpaukTheme

/** Dark green with white text (`Widget.Laukpauk.Button` in XML). */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(onClick, modifier.heightIn(min = 44.dp), enabled, shape = MaterialTheme.shapes.medium) { Text(text) }
}

/** White with a dark green outline (`Widget.Laukpauk.Button.Outlined` in XML). */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick,
        modifier.heightIn(min = 44.dp),
        enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        border = BorderStroke(1.dp, with(MaterialTheme.colorScheme) { if (enabled) primary else outline }),
    ) { Text(text) }
}

@Preview(showBackground = true)
@Composable
private fun ButtonsPreview() = LaukpaukTheme {
    Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
        PrimaryButton("Beli", {})
        SecondaryButton("Batal", {})
    }
}
