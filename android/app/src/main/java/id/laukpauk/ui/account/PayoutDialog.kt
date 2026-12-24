package id.laukpauk.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.ui.common.FormField
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

/** "Tarik Dana": the amount and the bank account, typed in for each payout. */
@Composable
fun PayoutDialog(form: PayoutForm, minimum: Long, onSend: (PayoutRequest) -> Unit, onClose: () -> Unit) {
    val amount = rememberTextFieldState()
    val bankName = rememberTextFieldState()
    val accountNumber = rememberTextFieldState()
    val accountHolder = rememberTextFieldState()
    val note = rememberTextFieldState()
    fun send() {
        fun TextFieldState.typed() = text.toString().trim()
        onSend(
            PayoutRequest(
                WalletHistoryViewModel.parseAmount(amount.typed()), bankName.typed(), accountNumber.typed(),
                accountHolder.typed(), note.typed(),
            ),
        )
    }
    AlertDialog(
        onClose,
        { TextButton(::send, enabled = !form.isSending) { Text(stringResource(R.string.account_payout_send)) } },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.account_payout_cancel)) } },
        title = { Text(stringResource(R.string.account_payout_title)) },
        text = {
            val required = stringResource(R.string.account_payout_required)
            val number = KeyboardOptions(keyboardType = KeyboardType.Number)
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                FormField(
                    amount,
                    label = stringResource(R.string.account_payout_amount),
                    error = form.amountError?.text(minimum),
                    helper = minimum.takeIf { it > 0 }?.let { atLeast(it) },
                    keyboard = number,
                )
                FormField(
                    bankName,
                    label = stringResource(R.string.account_payout_bank_name),
                    error = required.takeIf { form.isBankMissing },
                    keyboard = KeyboardOptions(KeyboardCapitalization.Characters),
                )
                FormField(
                    accountNumber,
                    label = stringResource(R.string.account_payout_account_number),
                    error = stringResource(R.string.account_payout_account_digits).takeIf { form.isNumberWrong },
                    keyboard = number,
                )
                FormField(
                    accountHolder,
                    label = stringResource(R.string.account_payout_account_holder),
                    error = required.takeIf { form.isHolderMissing },
                    keyboard = KeyboardOptions(KeyboardCapitalization.Words),
                )
                FormField(
                    note,
                    label = stringResource(R.string.account_payout_note),
                    keyboard = KeyboardOptions(KeyboardCapitalization.Sentences),
                )
            }
        },
    )
}

@Composable
private fun atLeast(amount: Long) =
    stringResource(R.string.account_payout_minimum, Currency.formatRupiah(amount.coerceAtLeast(1), 0))

@Composable
private fun AmountError.text(minimum: Long): String = when (this) {
    AmountError.BelowMinimum -> atLeast(minimum)
    AmountError.ExceedsWallet -> stringResource(R.string.account_payout_exceeds_wallet)
    is AmountError.Other -> message
}

@Preview
@Composable
private fun PayoutDialogPreview() = LaukpaukTheme { PayoutDialog(PayoutForm(isBankMissing = true), 50000, {}, {}) }
