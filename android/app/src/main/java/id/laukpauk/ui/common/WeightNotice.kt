package id.laukpauk.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.ui.theme.LaukpaukTheme

/** "Yuhuuu…": the shop calls when the weighed goods differ from the order. */
@Composable
fun WeightNotice(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(colorResource(R.color.promo_yuhu_bg), MaterialTheme.shapes.small)
            .padding(horizontal = 25.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssetImage("icons/scale.png", null, Modifier.width(38.dp), ContentScale.FillWidth)
        Column(Modifier.padding(start = 20.dp)) {
            Text(
                stringResource(R.string.promo_yuhu_title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.promo_yuhu_text),
                Modifier.padding(top = 3.dp),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WeightNoticePreview() = LaukpaukTheme { WeightNotice() }
