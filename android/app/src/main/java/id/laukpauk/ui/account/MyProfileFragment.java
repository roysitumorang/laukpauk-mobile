package id.laukpauk.ui.account;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

import id.laukpauk.R;
import id.laukpauk.data.model.account.UserDetail;
import id.laukpauk.data.repository.AccountRepository;
import id.laukpauk.data.repository.UserRepository;
import id.laukpauk.databinding.DialogAccountDeleteBinding;
import id.laukpauk.databinding.FragmentMyProfileBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.AppBars;
import id.laukpauk.ui.common.AuthGate;
import id.laukpauk.ui.common.ImagePicker;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.ui.common.WhatsappCodePanel;
import id.laukpauk.util.ServerPath;

/**
 * ProfilSaya.dart: photo, profile data, phone number and password changes, and logout. A new number is confirmed by
 * sending a code from its WhatsApp ({@code POST buyer/users/mobile_phone/change}, then {@code change/confirm} polled).
 */
public class MyProfileFragment extends Fragment {

    private FragmentMyProfileBinding binding;
    private MyProfileViewModel viewModel;
    private ImagePicker imagePicker;
    private WhatsappCodePanel numberCode;
    private boolean started;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppContainer c = AppContainer.from(requireContext());
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new MyProfileViewModel(c.userRepository, c.accountRepository)))
                .get(MyProfileViewModel.class);
        imagePicker = new ImagePicker(this, file -> viewModel.setPhotoNew(file));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMyProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppBars.setup(this, binding.appBar, getString(R.string.account_my_profile_title));
        numberCode = new WhatsappCodePanel(this, binding.whatsappCode);
        binding.whatsappCode.whatsappCodeNote.setText(R.string.account_number_code_note);
        binding.appBar.toolbar.inflateMenu(R.menu.menu_account_profile);
        binding.appBar.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.actionLogout) {
                logout();
                return true;
            }
            if (item.getItemId() == R.id.actionDeleteAccount) {
                confirmDeleteAccount();
                return true;
            }
            return false;
        });
        started = false;
        AuthGate.require(this, this::start);
    }

    private void start() {
        if (binding == null || started) {
            return;
        }
        started = true;
        bindActions();
        observe();
        if (!viewModel.isLoaded()) {
            viewModel.load();
        }
    }

    private void logout() {
        viewModel.logout(result -> {
            if (isAdded() && result.isSuccess() && Boolean.TRUE.equals(result.data)) {
                AccountNav.toHome(this);
            }
        });
    }

    /**
     * "Hapus Akun": what deletion does and needs, then the password. Deleted: the session is cleared and Home opens;
     * a refusal (open order, pending payout, wallet not empty, wrong password) is explained and the dialog closes.
     * "Hapus lewat situs" opens the web page (an account without a password deletes itself there, with a WhatsApp
     * code).
     */
    private void confirmDeleteAccount() {
        if (!isAdded()) {
            return;
        }
        DialogAccountDeleteBinding b = DialogAccountDeleteBinding.inflate(getLayoutInflater());
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.account_delete)
                .setView(b.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.account_delete_web, (d, w) -> openDeletionPage())
                .setPositiveButton(R.string.account_delete_confirm, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            String password = text(b.password);
            if (password.isEmpty()) {
                b.passwordLayout.setError(getString(R.string.account_delete_password_required));
                return;
            }
            v.setEnabled(false);
            viewModel.deleteAccount(password, result -> {
                dialog.dismiss();
                if (!isAdded()) {
                    return;
                }
                if (result.isSuccess() && Boolean.TRUE.equals(result.data)) {
                    Messages.info(this, getString(R.string.account_delete), getString(R.string.account_delete_done),
                            () -> {
                                if (isAdded()) {
                                    AccountNav.toHome(this);
                                }
                            });
                    return;
                }
                Messages.info(this, getString(R.string.account_delete), getString(deleteRefusal(result.message)), null);
            });
        }));
        dialog.show();
    }

    private static int deleteRefusal(@Nullable String message) {
        if (AccountRepository.DELETE_WRONG_PASSWORD.equals(message)) {
            return R.string.account_delete_wrong_password;
        }
        if (AccountRepository.DELETE_NO_PASSWORD.equals(message)) {
            return R.string.account_delete_no_password;
        }
        if (AccountRepository.DELETE_OPEN_ORDER.equals(message)) {
            return R.string.account_delete_open_order;
        }
        if (AccountRepository.DELETE_PENDING_PAYOUT.equals(message)) {
            return R.string.account_delete_pending_payout;
        }
        if (AccountRepository.DELETE_WALLET_NOT_EMPTY.equals(message)) {
            return R.string.account_delete_wallet;
        }
        return R.string.account_delete_failed;
    }

    /** The backend's account deletion page: {@code <API host>/hapus-akun}. */
    private void openDeletionPage() {
        Uri api = Uri.parse(ServerPath.apiBaseURL);
        Uri page = new Uri.Builder().scheme(api.getScheme()).encodedAuthority(api.getEncodedAuthority())
                .path("/hapus-akun").build();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, page));
        } catch (RuntimeException e) {
            // no browser
        }
    }

    private abstract static class SimpleWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }
    }

    private void watch(android.widget.TextView field, Runnable onChange) {
        field.addTextChangedListener(new SimpleWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                onChange.run();
            }
        });
    }

    private static String text(android.widget.TextView v) {
        return v.getText() == null ? "" : v.getText().toString();
    }

    private void bindActions() {
        binding.changePhoto.setOnClickListener(v -> imagePicker.show());
        binding.photoSave.setOnClickListener(v -> viewModel.savePhoto(result -> {
            if (isAdded() && !result.isSuccess()) {
                Messages.info(this, getString(R.string.account_profile_title), getString(R.string.account_photo_failed), null);
            }
        }));
        binding.profileSave.setOnClickListener(v -> viewModel.saveProfile(text(binding.fullName), text(binding.username),
                result -> {
                    if (!isAdded() || result.isSuccess()) {
                        return;
                    }
                    Messages.info(this, getString(R.string.account_profile_title),
                            getString(UserRepository.TAKEN_USERNAME.equals(result.message)
                                    ? R.string.account_username_taken : R.string.account_profile_failed), null);
                }));

        // phone number: the new number and the password ask for a code, sent from the new number's WhatsApp
        watch(binding.newNumber, this::updateNumberButton);
        watch(binding.numberPassword, this::updateNumberButton);
        binding.numberSave.setOnClickListener(v -> changeNumber());
        binding.cancelNumber.setOnClickListener(v -> showNumberForm());

        // password
        Runnable pw = this::updatePasswordButton;
        watch(binding.newPassword, pw);
        watch(binding.repeatPassword, pw);
        binding.passwordSave.setOnClickListener(v -> {
            binding.passwordSave.setEnabled(false);
            viewModel.changePassword(text(binding.oldPassword), text(binding.newPassword), result -> {
                if (!isAdded()) {
                    return;
                }
                binding.passwordSave.setEnabled(true);
                final boolean ok = result.isSuccess() && Boolean.TRUE.equals(result.data);
                int message = ok ? R.string.account_password_success
                        : AccountRepository.WRONG_CURRENT_PASSWORD.equals(result.message) ? R.string.account_password_wrong
                        : AccountRepository.REUSED_PASSWORD.equals(result.message) ? R.string.account_password_reused
                        : R.string.account_password_failed;
                Messages.info(this, getString(R.string.account_password_title), getString(message), () -> {
                    if (ok && isAdded()) {
                        AccountNav.toLogin(this);
                    }
                });
            });
        });
    }

    private void updatePasswordButton() {
        String newPassword = text(binding.newPassword);
        String retry = text(binding.repeatPassword);
        boolean complete = newPassword.length() >= 8 && retry.length() >= 8 && newPassword.equals(retry);
        binding.passwordSave.setVisibility(complete ? View.VISIBLE : View.GONE);
    }

    private void updateNumberButton() {
        binding.numberSave.setEnabled(!text(binding.newNumber).trim().isEmpty() && !text(binding.numberPassword).isEmpty());
    }

    private void showNumberForm() {
        numberCode.hide();
        binding.numberPending.setVisibility(View.GONE);
        binding.newNumberBox.setVisibility(View.VISIBLE);
        updateNumberButton();
    }

    private void changeNumber() {
        String number = text(binding.newNumber).trim();
        binding.numberSave.setEnabled(false);
        viewModel.changeMobilePhone(number, text(binding.numberPassword), r -> {
            if (binding == null) {
                return;
            }
            if (!r.isSuccess() || r.data == null) {
                updateNumberButton();
                int message = r.isSuccess() ? R.string.account_number_failed
                        : AccountRepository.WRONG_PASSWORD.equals(r.message) ? R.string.account_number_wrong_password
                        : AccountRepository.INVALID_NUMBER.equals(r.message) ? R.string.account_number_invalid
                        : AccountRepository.SAME_NUMBER.equals(r.message) ? R.string.account_number_same
                        : AccountRepository.TAKEN_NUMBER.equals(r.message) ? R.string.account_number_taken
                        : R.string.account_number_failed;
                Messages.info(this, getString(R.string.account_number_title), getString(message), null);
                return;
            }
            binding.numberPassword.setText("");
            binding.newNumberBox.setVisibility(View.GONE);
            binding.pendingNumber.setText(getString(R.string.account_number_pending, number));
            binding.numberPending.setVisibility(View.VISIBLE);
            numberCode.show(r.data, cb -> viewModel.confirmMobilePhoneChange(r.data.challenge, cb),
                    new WhatsappCodePanel.Listener<Boolean>() {
                        @Override
                        public void onDone(Boolean value) {
                            binding.newNumber.setText("");
                            showNumberForm();
                            Messages.info(MyProfileFragment.this, getString(R.string.account_number_title),
                                    getString(R.string.account_number_success), null);
                        }

                        @Override
                        public void onExpired() {
                            showNumberForm();
                            Messages.info(MyProfileFragment.this, getString(R.string.account_number_title),
                                    getString(R.string.account_number_expired), null);
                        }

                        @Override
                        public void onRefused(String message) {
                            showNumberForm();
                            Messages.info(MyProfileFragment.this, getString(R.string.account_number_title),
                                    getString(AccountRepository.TAKEN_NUMBER.equals(message)
                                            ? R.string.account_number_taken : R.string.account_number_failed), null);
                        }
                    });
        });
    }

    private void observe() {
        viewModel.getProfile().observe(getViewLifecycleOwner(), res -> {
            if (res == null) {
                return;
            }
            boolean loading = res.isLoading();
            if (loading && binding.content.getVisibility() == View.VISIBLE) {
                return; // keep showing the form while it is reloaded
            }
            binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            if (loading) {
                return;
            }
            UserDetail user = res.isSuccess() ? res.data : null;
            binding.notFound.setVisibility(user == null ? View.VISIBLE : View.GONE);
            binding.content.setVisibility(user != null ? View.VISIBLE : View.GONE);
            if (user != null) {
                showUser(user);
            }
        });
        viewModel.getPhotoNew().observe(getViewLifecycleOwner(), file -> {
            binding.photoSave.setVisibility(file != null ? View.VISIBLE : View.GONE);
            if (file != null) {
                Images.circle(binding.photo, file.getAbsolutePath());
            } else {
                UserDetail current = currentUser();
                if (current != null) {
                    showPhoto(current);
                }
            }
        });
        viewModel.getSavingPhoto().observe(getViewLifecycleOwner(), busy -> {
            boolean b = Boolean.TRUE.equals(busy);
            binding.photoProgress.setVisibility(b ? View.VISIBLE : View.GONE);
            binding.photoSave.setEnabled(!b);
        });
        viewModel.getSavingProfile().observe(getViewLifecycleOwner(),
                busy -> binding.profileSave.setEnabled(!Boolean.TRUE.equals(busy)));
    }

    @Nullable
    private UserDetail currentUser() {
        return viewModel.getProfile().getValue() == null ? null : viewModel.getProfile().getValue().data;
    }

    private void showPhoto(UserDetail user) {
        Images.circle(binding.photo, Images.user(user.photo));
    }

    /** {@code created_at} (RFC 3339) as "24 November 2026"; the text as is when it is not a date. */
    static String joinDate(@Nullable String createdAt) {
        if (createdAt == null || createdAt.trim().isEmpty()) {
            return "";
        }
        try {
            return java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("id", "ID"))
                    .format(java.time.OffsetDateTime.parse(createdAt.trim()));
        } catch (java.time.format.DateTimeParseException e) {
            return createdAt.trim();
        }
    }

    private void showUser(UserDetail user) {
        if (viewModel.getPhotoNew().getValue() == null) {
            showPhoto(user);
        }
        String created = joinDate(user.createdAt).toUpperCase(Locale.ROOT);
        binding.name.setText(user.name == null ? "" : user.name.toUpperCase(Locale.ROOT));
        binding.referralCode.setText(user.referralCode);
        binding.join.setText(getString(R.string.account_join, created));
        binding.updated.setText(getString(R.string.account_updated, created));
        binding.currentNumber.setText(getString(R.string.account_current_number, user.phoneNumber == null ? "" : user.phoneNumber));
        if (viewModel.consumeRefillFields()) {
            binding.fullName.setText(user.name);
            binding.username.setText(user.username);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        numberCode.hide();
        binding = null;
    }
}
