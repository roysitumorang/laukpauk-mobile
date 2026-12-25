package id.laukpauk.ui.common

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable

/** A bottom sheet, as high as its content. [isLocked]: neither Back nor tapping beside it closes it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Sheet(onClose: () -> Unit, isLocked: Boolean = false, content: @Composable () -> Unit) = ModalBottomSheet(
    { if (!isLocked) onClose() },
    sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
    sheetGesturesEnabled = !isLocked,
    containerColor = MaterialTheme.colorScheme.surface,
    properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !isLocked),
    dragHandle = null,
) { content() }
