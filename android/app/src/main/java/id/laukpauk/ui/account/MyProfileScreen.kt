package id.laukpauk.ui.account

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.account.UserDetail
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.ui.common.CodePanel
import id.laukpauk.ui.common.EmptyState
import id.laukpauk.ui.common.FormField
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.Loading
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.PasswordFormField
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import java.io.File
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private const val MIN_PASSWORD_LENGTH = 8

class ProfileActions(
    val onBack: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onPickPhoto: () -> Unit = {},
    val onSavePhoto: () -> Unit = {},
    val onSaveProfile: () -> Unit = {},
    val onChangeNumber: () -> Unit = {},
    val onSendCode: (WhatsappCode) -> Unit = {},
    val onCancelNumber: () -> Unit = {},
    val onChangePassword: () -> Unit = {},
)

/** Photo card, profile form, phone number change (its [code] while it is waited for) and password change. */
@Composable
fun MyProfileScreen(
    user: LoadState<UserDetail>,
    state: ProfileUiState,
    fields: ProfileFields,
    code: WhatsappCode?,
    actions: ProfileActions,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.account_my_profile_title), actions.onBack) {
            TextButton(actions.onSignOut) { Text(stringResource(R.string.account_logout)) }
            MoreMenu(actions.onDelete)
        }
        val detail = user.data
        when {
            detail != null -> Column(Modifier.verticalScroll(rememberScrollState()).padding(5.dp)) {
                PhotoCard(detail, state, actions)
                ProfileForm(fields, state.isSavingProfile, actions.onSaveProfile)
                HorizontalDivider(Modifier.padding(15.dp))
                NumberForm(detail, fields, state.isAskingCode, code, actions)
                HorizontalDivider(Modifier.padding(15.dp))
                PasswordForm(fields, state.isSavingPassword, actions.onChangePassword)
            }
            user.isLoading -> Loading()
            else -> EmptyState(stringResource(R.string.account_data_not_found))
        }
    }
}

@Composable
private fun MoreMenu(onDelete: () -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        IconButton({ isOpen = true }) {
            Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.account_more))
        }
        DropdownMenu(isOpen, { isOpen = false }) {
            DropdownMenuItem(
                { Text(stringResource(R.string.account_delete)) },
                {
                    isOpen = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun PhotoCard(user: UserDetail, state: ProfileUiState, actions: ProfileActions) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    AccountCard(Modifier.padding(4.dp)) {
        Column(Modifier.padding(15.dp)) {
            SectionTitle(R.string.account_photo_title, R.string.account_photo_desc)
            Row(Modifier.padding(top = 15.dp), Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(102.dp)) {
                    NetworkImage(
                        state.newPhoto?.let { "file://${it.path}" } ?: Images.user(user.photo), null,
                        Modifier.size(94.dp).clip(CircleShape),
                    )
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(45.dp).clip(CircleShape).background(colors.primary)
                            .clickable(role = Role.Button, onClick = actions.onPickPhoto),
                        Alignment.Center,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_camera_alt), stringResource(R.string.account_photo_change),
                            Modifier.size(20.dp), colors.onPrimary,
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        user.name.orEmpty().uppercase(Locale.ROOT),
                        style = type.titleLarge, fontWeight = FontWeight.Bold, color = colors.primary,
                    )
                    Text(user.referralCode.orEmpty(), style = type.bodyMedium, fontWeight = FontWeight.Bold)
                    val joined = joinDate(user.createdAt).uppercase(Locale.ROOT)
                    Text(
                        stringResource(R.string.account_join, joined), Modifier.padding(top = 7.dp),
                        style = type.labelSmall, color = colors.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.account_updated, joined), Modifier.padding(top = 2.dp),
                        style = type.labelSmall, color = colors.onSurfaceVariant,
                    )
                }
            }
            if (state.newPhoto != null) {
                SecondaryButton(
                    stringResource(R.string.account_photo_save), actions.onSavePhoto,
                    Modifier.fillMaxWidth().padding(top = 15.dp), enabled = !state.isSavingPhoto,
                )
            }
            if (state.isSavingPhoto) {
                CircularProgressIndicator(
                    Modifier.align(Alignment.CenterHorizontally).padding(top = 15.dp).size(25.dp), strokeWidth = 3.dp,
                )
            }
        }
    }
}

/** `created_at` (RFC 3339) as "24 November 2026"; the text as is when it is not a date. */
private fun joinDate(createdAt: String?): String {
    val text = createdAt.orEmpty().trim()
    return try {
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID")).format(OffsetDateTime.parse(text))
    } catch (e: DateTimeParseException) {
        text
    }
}

@Composable
private fun SectionTitle(@StringRes title: Int, @StringRes note: Int) {
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Text(stringResource(note), Modifier.padding(top = 5.dp), style = MaterialTheme.typography.labelSmall)
}

@Composable
private fun Form(@StringRes title: Int, @StringRes note: Int, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.padding(15.dp)) {
        SectionTitle(title, note)
        content()
    }

/** The name of a field, above it. */
@Composable
private fun FieldLabel(@StringRes text: Int) = Text(
    stringResource(text).uppercase(Locale.ROOT),
    Modifier.padding(top = 15.dp, bottom = 4.dp),
    style = MaterialTheme.typography.labelSmall,
)

@Composable
private fun ProfileForm(fields: ProfileFields, isSaving: Boolean, onSave: () -> Unit) =
    Form(R.string.account_profile_title, R.string.account_profile_desc) {
        FieldLabel(R.string.account_full_name)
        FormField(
            fields.fullName, hint = stringResource(R.string.account_full_name),
            keyboard = KeyboardOptions(KeyboardCapitalization.Words),
        )
        FieldLabel(R.string.account_username)
        FormField(fields.username, hint = stringResource(R.string.account_username_hint))
        PrimaryButton(
            stringResource(R.string.account_profile_save), onSave, Modifier.fillMaxWidth().padding(top = 15.dp),
            enabled = !isSaving,
        )
    }

/** The new number and the password ask for a [code], sent from the new number's WhatsApp. */
@Composable
private fun NumberForm(
    user: UserDetail,
    fields: ProfileFields,
    isAsking: Boolean,
    code: WhatsappCode?,
    actions: ProfileActions,
) = Form(R.string.account_number_title, R.string.account_number_desc) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Text(
        stringResource(R.string.account_current_number, user.phoneNumber.orEmpty()),
        Modifier.padding(top = 15.dp).background(colors.primary, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
        style = type.labelSmall,
        color = colors.onPrimary,
    )
    if (code == null) {
        FieldLabel(R.string.account_new_number)
        FormField(
            fields.newNumber, hint = stringResource(R.string.account_new_number_hint),
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone),
        )
        FieldLabel(R.string.account_number_password)
        PasswordFormField(fields.numberPassword, hint = stringResource(R.string.account_number_password))
        SecondaryButton(
            stringResource(R.string.account_number_save),
            actions.onChangeNumber,
            Modifier.fillMaxWidth().padding(top = 10.dp),
            enabled = !isAsking && fields.newNumber.text.isNotBlank() && fields.numberPassword.text.isNotEmpty(),
        )
    } else {
        Row(Modifier.padding(vertical = 15.dp)) {
            Text(
                stringResource(R.string.account_number_pending, fields.newNumber.text.trim()), Modifier.weight(1f),
                style = type.bodyMedium,
            )
            Text(
                stringResource(R.string.account_cancel),
                Modifier.clickable(role = Role.Button, onClick = actions.onCancelNumber),
                style = type.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = colors.error,
            )
        }
        CodePanel(code, { actions.onSendCode(code) }, note = R.string.account_number_code_note)
    }
}

/** The button shows once the new password is long enough and typed twice. */
@Composable
private fun PasswordForm(fields: ProfileFields, isSaving: Boolean, onSave: () -> Unit) =
    Form(R.string.account_password_title, R.string.account_password_desc) {
        FieldLabel(R.string.account_old_password)
        PasswordFormField(fields.oldPassword, hint = stringResource(R.string.account_old_password_hint))
        FieldLabel(R.string.account_new_password)
        PasswordFormField(fields.newPassword, hint = stringResource(R.string.account_new_password_hint))
        FieldLabel(R.string.account_password_confirmation)
        PasswordFormField(fields.repeatedPassword, hint = stringResource(R.string.account_repeat_password_hint))
        val new = fields.newPassword.text
        if (new.length >= MIN_PASSWORD_LENGTH && new.contentEquals(fields.repeatedPassword.text)) {
            SecondaryButton(
                stringResource(R.string.account_password_save), onSave, Modifier.fillMaxWidth().padding(top = 15.dp),
                enabled = !isSaving,
            )
        }
    }

/** "Hapus Akun": what deletion does and needs, then the password; or the web page. */
@Composable
fun DeletionDialog(state: DeletionState, onDelete: (String) -> Unit, onWeb: () -> Unit, onClose: () -> Unit) {
    val password = rememberTextFieldState()
    AlertDialog(
        onClose,
        {
            TextButton({ onDelete(password.text.toString()) }, enabled = !state.isDeleting) {
                Text(stringResource(R.string.account_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(onWeb) { Text(stringResource(R.string.account_delete_web)) }
            TextButton(onClose) { Text(stringResource(R.string.cancel)) }
        },
        title = { Text(stringResource(R.string.account_delete)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.account_delete_message), style = MaterialTheme.typography.bodyMedium)
                PasswordFormField(
                    password,
                    Modifier.padding(top = 12.dp),
                    label = stringResource(R.string.account_delete_password_hint),
                    error = stringResource(R.string.account_delete_password_required).takeIf { state.isPasswordMissing },
                )
            }
        },
    )
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun MyProfileScreenPreview() = LaukpaukTheme {
    MyProfileScreen(
        LoadState(Resource.success(previewUser()), isLoading = false), ProfileUiState(newPhoto = File("photo.jpg")),
        ProfileFields(), null, ProfileActions(),
    )
}

@Preview
@Composable
private fun DeletionDialogPreview() = LaukpaukTheme { DeletionDialog(DeletionState(), {}, {}, {}) }
