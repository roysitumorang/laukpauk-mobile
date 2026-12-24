package id.laukpauk.ui.location

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.model.delivery.PlaceSuggestion
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import kotlinx.coroutines.flow.drop

/** The [map] with an address search over it, and "Tetapkan Lokasi" once a place is picked. */
@Composable
fun PinGMAPSScreen(
    title: String,
    suggestions: List<PlaceSuggestion>?,
    canSet: Boolean,
    onSearch: (String) -> Unit,
    onSearchNow: (String) -> Unit,
    onHideSuggestions: () -> Unit,
    onSelect: (PlaceSuggestion) -> Unit,
    onSet: () -> Unit,
    onBack: () -> Unit,
    map: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(title, onBack)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            map()
            Column(Modifier.padding(start = 10.dp, top = 10.dp, end = 10.dp)) {
                AddressField(onSearch, onSearchNow, onHideSuggestions)
                if (suggestions != null) {
                    val focus = LocalFocusManager.current
                    Suggestions(suggestions) {
                        focus.clearFocus()
                        onSelect(it)
                    }
                }
            }
            if (canSet) {
                PrimaryButton(
                    stringResource(R.string.delivery_pin_set), onSet,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp), shape = CircleShape,
                )
            }
        }
    }
}

/** Shows suggestions while it has the focus: at once when it gets it, then a moment after each change. */
@Composable
private fun AddressField(onSearch: (String) -> Unit, onSearchNow: (String) -> Unit, onHide: () -> Unit) {
    val text = rememberTextFieldState()
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    LaunchedEffect(isFocused) {
        if (isFocused) {
            onSearchNow(text.text.toString())
            snapshotFlow { text.text.toString() }.drop(1).collect { onSearch(it) }
        } else {
            onHide()
        }
    }
    val style = MaterialTheme.typography.bodyLarge
    Surface(shape = CircleShape, shadowElevation = 5.dp) {
        BasicTextField(
            text,
            Modifier.fillMaxWidth(),
            textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactions,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorator = { field ->
                Box(Modifier.padding(start = 37.dp, top = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    if (text.text.isEmpty()) {
                        Text(
                            stringResource(R.string.delivery_pin_search_hint),
                            style = style,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    field()
                }
            },
        )
    }
}

@Composable
private fun Suggestions(suggestions: List<PlaceSuggestion>, onSelect: (PlaceSuggestion) -> Unit) {
    Surface(
        Modifier.padding(top = 5.dp).fillMaxWidth().heightIn(max = 300.dp),
        shape = RoundedCornerShape(4.dp),
        shadowElevation = 4.dp,
    ) {
        if (suggestions.isEmpty()) {
            Column(Modifier.padding(vertical = 25.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AssetImage("empty.png", null, Modifier.size(112.dp))
                Text(
                    stringResource(R.string.delivery_pin_not_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn {
                items(suggestions) { place ->
                    Column(
                        Modifier.fillMaxWidth().clickable { onSelect(place) }
                            .padding(start = 16.dp, top = 13.dp, end = 16.dp, bottom = 8.dp),
                    ) {
                        Text(
                            place.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(place.formattedAddress, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun PinGMAPSScreenPreview() = LaukpaukTheme {
    val places = listOf(PlaceSuggestion("Merdeka Walk", "Jl. Balai Kota, Medan", 3.58, 98.67))
    PinGMAPSScreen("Pilih Alamat Pengantaran", places, true, {}, {}, {}, {}, {}, {}) {}
}
