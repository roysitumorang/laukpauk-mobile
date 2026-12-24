package id.laukpauk.ui.delivery

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.address.BuyerAddress
import id.laukpauk.data.model.delivery.DeliverySchedule
import id.laukpauk.ui.common.FormField
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.theme.LaukpaukTheme

// None of these close by tapping beside them or with Back: each has its button for that.

@Composable
internal fun Notice(@StringRes title: Int, message: String, onOk: () -> Unit) = AlertDialog(
    {},
    { TextButton(onOk) { Text(stringResource(R.string.delivery_ok)) } },
    title = { Text(stringResource(title)) },
    text = { Text(message) },
)

@Composable
internal fun ProgressDialog(@StringRes title: Int) = AlertDialog(
    {},
    {},
    title = { Text(stringResource(title)) },
    text = { Box(Modifier.fillMaxWidth(), Alignment.Center) { CircularProgressIndicator() } },
)

/** The buyer's addresses: tap = deliver there, "Ubah" = edit it, "Tambah Alamat Baru" = add one. */
@Composable
internal fun AddressesDialog(
    addresses: List<BuyerAddress>,
    onChoose: (BuyerAddress) -> Unit,
    onEdit: (BuyerAddress) -> Unit,
    onAdd: () -> Unit,
    onClose: () -> Unit,
) = AlertDialog(
    {},
    { TextButton(onClose) { Text(stringResource(R.string.address_close)) } },
    title = { Text(stringResource(R.string.address_list_title)) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.address_list_message), style = MaterialTheme.typography.bodySmall)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                for (address in addresses) {
                    AddressRow(address, { onChoose(address) }, { onEdit(address) })
                }
            }
            SecondaryButton(stringResource(R.string.address_add), onAdd, Modifier.fillMaxWidth())
        }
    },
)

@Composable
private fun AddressRow(address: BuyerAddress, onChoose: () -> Unit, onEdit: () -> Unit) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Surface(onChoose, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, border = BorderStroke(1.dp, colors.outline)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Text(address.label.orEmpty(), Modifier.weight(1f, fill = false), style = type.titleSmall)
                    if (address.main) {
                        Text(
                            stringResource(R.string.address_main),
                            style = type.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary,
                        )
                    }
                }
                Text(
                    stringResource(R.string.address_edit),
                    Modifier.clickable(role = Role.Button, onClick = onEdit).padding(4.dp),
                    style = type.labelMedium, color = colors.primary,
                )
            }
            Text(address.streetAddress.orEmpty(), style = type.bodySmall, color = colors.onSurfaceVariant)
            val note = address.streetAddressNote.orEmpty().trim()
            if (note.isNotEmpty()) {
                Text(note, style = type.labelSmall, fontStyle = FontStyle.Italic, color = colors.onSurfaceVariant)
            }
        }
    }
}

/** Is the detected [address] right? */
@Composable
internal fun ConfirmDialog(address: String, onYes: () -> Unit, onOther: () -> Unit, onClose: () -> Unit) = AlertDialog(
    {},
    { TextButton(onYes) { Text(stringResource(R.string.delivery_yes)) } },
    dismissButton = {
        TextButton(onClose) { Text(stringResource(R.string.delivery_close)) }
        TextButton(onOther) { Text(stringResource(R.string.delivery_other_address)) }
    },
    title = { Text(stringResource(R.string.delivery_address_title)) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.delivery_address_content))
            Text(address, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
        }
    },
)

/**
 * The address form after the location was detected (or picked on the map): the street comes from it; the other fields
 * from the edited address. After a failed save it has what was typed and the reason.
 */
@Composable
internal fun AddressFormDialog(state: DeliveryState, onSave: (BuyerAddress) -> Unit, onCancel: () -> Unit) {
    val known = state.draft ?: state.editing
    val label = rememberTextFieldState(if (known == null) stringResource(R.string.address_default_label) else known.label.orEmpty())
    val street = rememberTextFieldState((state.draft?.streetAddress ?: state.place?.address).orEmpty())
    val note = rememberTextFieldState(known?.streetAddressNote.orEmpty())
    var isMain by rememberSaveable { mutableStateOf(known?.main ?: state.addresses.isEmpty()) }
    var isChecked by rememberSaveable { mutableStateOf(false) }
    fun TextFieldState.typed() = text.toString().trim()
    val required = stringResource(R.string.address_required)
    fun TextFieldState.error() = required.takeIf { isChecked && text.isBlank() }
    AlertDialog(
        {},
        {
            TextButton({
                isChecked = true
                if (label.text.isNotBlank() && street.text.isNotBlank()) {
                    onSave(
                        BuyerAddress().apply {
                            this.label = label.typed()
                            streetAddress = street.typed()
                            streetAddressNote = note.typed()
                            main = isMain
                        },
                    )
                }
            }) { Text(stringResource(R.string.address_save)) }
        },
        dismissButton = { TextButton(onCancel) { Text(stringResource(R.string.address_cancel)) } },
        title = {
            Text(stringResource(if (state.editing != null) R.string.address_form_edit else R.string.address_form_new))
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                val sentences = KeyboardOptions(KeyboardCapitalization.Sentences)
                val lines = TextFieldLineLimits.MultiLine(maxHeightInLines = 4)
                FormField(
                    label, label = stringResource(R.string.address_label), error = label.error(),
                    keyboard = KeyboardOptions(KeyboardCapitalization.Words),
                )
                FormField(
                    street, label = stringResource(R.string.address_street), error = street.error(),
                    keyboard = sentences, lineLimits = lines,
                )
                FormField(
                    note, label = stringResource(R.string.address_street_address_note),
                    keyboard = sentences, lineLimits = lines,
                )
                Row(
                    Modifier.toggleable(isMain, role = Role.Checkbox) { isMain = it }.padding(vertical = 8.dp),
                    Arrangement.spacedBy(8.dp),
                    Alignment.CenterVertically,
                ) {
                    Checkbox(isMain, null)
                    Text(stringResource(R.string.address_set_main))
                }
                if (!state.error.isNullOrBlank()) {
                    Text(state.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
    )
}

/** The delivery times as tiles; "OK" once one is [selected]. [onClose] gets false for "Nanti Saja". */
@Composable
internal fun ScheduleDialog(
    address: String,
    schedules: Resource<List<DeliverySchedule>>,
    selected: DeliverySchedule?,
    onSelect: (DeliverySchedule) -> Unit,
    onClose: (Boolean) -> Unit,
) = AlertDialog(
    {},
    {
        if (selected != null) {
            TextButton({ onClose(true) }) { Text(stringResource(R.string.delivery_ok)) }
        }
    },
    dismissButton = { TextButton({ onClose(false) }) { Text(stringResource(R.string.delivery_schedule_later)) } },
    title = { Text(stringResource(R.string.delivery_schedule_title)) },
    text = {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp),
            Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.delivery_schedule_subtitle), Modifier.padding(bottom = 4.dp))
            val items = schedules.data.orEmpty()
            if (schedules.isLoading) {
                CircularProgressIndicator(Modifier.padding(vertical = 20.dp))
            } else if (items.isEmpty()) {
                Text(stringResource(R.string.delivery_schedule_none), color = MaterialTheme.colorScheme.onSurface)
            }
            for (pair in items.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (schedule in pair) {
                        val isSelected = schedule.readable() == selected?.readable()
                        ScheduleTile(schedule, isSelected, { onSelect(schedule) }, Modifier.weight(1f))
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            Text(
                stringResource(R.string.delivery_schedule_delivered_to), Modifier.padding(top = 9.dp),
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                address, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center,
            )
        }
    },
)

@Composable
private fun ScheduleTile(schedule: DeliverySchedule, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    val background = when {
        !schedule.isSelectable -> colors.surfaceVariant
        isSelected -> colors.primary
        else -> colors.surface
    }
    val content = when {
        !schedule.isSelectable -> colors.onSurfaceVariant
        isSelected -> colors.onPrimary
        else -> colors.primary
    }
    Surface(
        isSelected, onClick, modifier, schedule.isSelectable, MaterialTheme.shapes.medium, background, content,
        border = BorderStroke(1.dp, if (schedule.isSelectable) colors.primary else background),
    ) {
        Column(Modifier.padding(horizontal = 5.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(schedule.day, style = type.bodyMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.delivery_delivery_schedule, schedule.session), style = type.labelSmall)
            Text(
                stringResource(R.string.delivery_schedule_hour, schedule.timeRange),
                Modifier.padding(vertical = 5.dp), style = type.labelSmall, fontSize = 10.sp,
            )
            Text(
                stringResource(if (schedule.isSelectable) R.string.delivery_open else R.string.delivery_full),
                style = type.bodySmall,
                color = when {
                    !schedule.isSelectable -> colors.error
                    isSelected -> Color.Unspecified
                    else -> colorResource(R.color.text_success)
                },
            )
        }
    }
}

private fun previewAddress() = BuyerAddress().apply {
    label = "Rumah"
    streetAddress = "Jl. Melati 1, Medan"
    streetAddressNote = "Pagar hijau"
    main = true
}

@Preview
@Composable
private fun AddressesDialogPreview() = LaukpaukTheme { AddressesDialog(listOf(previewAddress()), {}, {}, {}, {}) }

@Preview
@Composable
private fun AddressFormDialogPreview() = LaukpaukTheme {
    AddressFormDialog(DeliveryState(editing = previewAddress()), {}, {})
}

@Preview
@Composable
private fun ScheduleDialogPreview() = LaukpaukTheme {
    val schedule = DeliverySchedule(
        mapOf(
            DeliverySchedule.KEY_DAY to "Besok", DeliverySchedule.KEY_SESSION to "Pagi",
            DeliverySchedule.KEY_TIME_RANGE to "07:00 - 09:00", DeliverySchedule.KEY_IS_OPENED to true,
        ),
    )
    ScheduleDialog("Jl. Melati 1", Resource.success(listOf(schedule)), null, {}, {})
}
