package id.laukpauk.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme

/** One of several choices: light green when chosen, a grey outline otherwise (`Widget.Laukpauk.Chip.Choice` in XML). */
@Composable
fun ChoiceChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
    shape: Shape = CircleShape,
) {
    FilterChip(
        isSelected,
        onClick,
        { Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal) },
        modifier.height(height),
        shape = shape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = LaukpaukColors.Surface,
            labelColor = LaukpaukColors.Ink,
            selectedContainerColor = LaukpaukColors.BrandTint,
            selectedLabelColor = LaukpaukColors.BrandDark,
        ),
        border = BorderStroke(1.dp, if (isSelected) LaukpaukColors.Brand else LaukpaukColors.Outline),
    )
}

@Preview(showBackground = true)
@Composable
private fun ChoiceChipPreview() = LaukpaukTheme { ChoiceChip("Terlaris", true, {}) }
