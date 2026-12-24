package id.laukpauk.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.laukpauk.ui.theme.LaukpaukTheme

/** Dark green with white text (`Widget.Laukpauk.Button` in XML). [isSmall]: 34dp high, for a card. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    shape: Shape = MaterialTheme.shapes.medium,
    isSmall: Boolean = false,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides touchSize(isSmall)) {
        Button(
            onClick,
            if (isSmall) modifier.height(34.dp) else modifier.heightIn(min = 44.dp),
            enabled,
            shape,
            ButtonDefaults.buttonColors(containerColor = color),
            contentPadding = padding(isSmall),
        ) { Label(text, isSmall) }
    }
}

/** Without the empty space around it to reach Material's 48dp: there is none on a card. */
@Composable
private fun touchSize(isSmall: Boolean) = if (isSmall) Dp.Unspecified else LocalMinimumInteractiveComponentSize.current

private fun padding(isSmall: Boolean) = if (isSmall) PaddingValues(horizontal = 8.dp) else ButtonDefaults.ContentPadding

@Composable
private fun Label(text: String, isSmall: Boolean) =
    Text(text, style = with(MaterialTheme.typography) { if (isSmall) labelMedium else labelLarge })

/** A small green pill, for "Beli" on a product card. */
@Composable
fun SmallButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    // no empty space around it to reach Material's 48dp: there is none on a card
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Button(
            onClick,
            modifier.heightIn(min = 26.dp),
            enabled,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        ) { Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) }
    }
}

/** White with a dark green outline (`Widget.Laukpauk.Button.Outlined` in XML). [isSmall]: 34dp high, for a card. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    isSmall: Boolean = false,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides touchSize(isSmall)) {
        OutlinedButton(
            onClick,
            if (isSmall) modifier.height(34.dp) else modifier.heightIn(min = 44.dp),
            enabled,
            shape = shape,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            border = BorderStroke(1.dp, with(MaterialTheme.colorScheme) { if (enabled) primary else outline }),
            contentPadding = padding(isSmall),
        ) { Label(text, isSmall) }
    }
}

@Preview(showBackground = true)
@Composable
private fun ButtonsPreview() = LaukpaukTheme {
    Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
        PrimaryButton("Beli", {})
        SecondaryButton("Batal", {})
        SmallButton("Beli", {})
    }
}
