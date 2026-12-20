package id.laukpauk.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import id.laukpauk.R;
import id.laukpauk.databinding.FragmentForgotPasswordBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.ui.common.PhoneNumberHint;
import id.laukpauk.ui.common.WhatsappCodePanel;

/**
 * Resets a forgotten password: the number and the new password (twice) first, then "Minta Kode" asks
 * {@code POST buyer/users/password_reset} for a code, which the user sends from the account's WhatsApp; the screen
 * polls {@code POST buyer/users/password_reset/confirm} with the new password until it came, then opens the login
 * screen.
 */
public class ForgotPasswordFragment extends Fragment {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private FragmentForgotPasswordBinding binding;
    private final PhoneNumberHint phoneHint = new PhoneNumberHint(this);
    private AuthViewModel viewModel;
    private WhatsappCodePanel code;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        phoneHint.attach(binding.phoneNumber);
        AppContainer c = AppContainer.from(requireContext());
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new AuthViewModel(c.authRepository))).get(AuthViewModel.class);
        Images.asset(binding.logo, "laukpauk.png");
        AuthFlow.bindPasswordToggle(binding.password, binding.togglePassword);
        AuthFlow.bindPasswordToggle(binding.confirmPassword, binding.toggleConfirm);
        code = new WhatsappCodePanel(this, binding.whatsappCode);
        binding.registerLink.setOnClickListener(v -> AuthFlow.replaceWith(this, R.id.registerFragment));
        binding.loginLink.setOnClickListener(v -> AuthFlow.replaceWith(this, R.id.loginFragment));
        viewModel.getBusy().observe(getViewLifecycleOwner(),
                busy -> AuthFlow.setBusy(binding.resetButton, binding.resetSpinner, busy));
        String login = getArguments() == null ? "" : getArguments().getString("login", "");
        if (savedInstanceState == null && !login.isEmpty()) {
            binding.phoneNumber.setText(login);
        }
        binding.resetButton.setOnClickListener(v -> {
            if (viewModel.isBusy()) {
                return;
            }
            String typed = binding.phoneNumber.getText().toString().trim();
            String password = binding.password.getText().toString();
            if (typed.isEmpty()) {
                binding.phoneNumber.requestFocus();
            } else if (password.codePointCount(0, password.length()) < MIN_PASSWORD_LENGTH) {
                binding.password.requestFocus();
                Messages.snack(this, getString(R.string.auth_reset_password_short));
            } else if (!password.equals(binding.confirmPassword.getText().toString())) {
                binding.confirmPassword.requestFocus();
                Messages.snack(this, getString(R.string.auth_reset_password_mismatch));
            } else {
                requestCode(typed, password);
            }
        });
    }

    private void requestCode(String login, String password) {
        viewModel.requestPasswordReset(login, r -> {
            if (binding == null) {
                return;
            }
            if (!r.isSuccess() || r.data == null) {
                Messages.snack(this, getString(R.string.auth_failed_connection));
                return;
            }
            showForm(false);
            code.show(r.data, cb -> viewModel.resetPassword(login, r.data.challenge, password, cb),
                    new WhatsappCodePanel.Listener<Boolean>() {
                        @Override
                        public void onDone(Boolean value) {
                            Toast.makeText(requireContext(), R.string.auth_reset_success, Toast.LENGTH_LONG).show();
                            AuthFlow.replaceWith(ForgotPasswordFragment.this, R.id.loginFragment);
                        }

                        @Override
                        public void onExpired() {
                            showForm(true);
                            AuthFlow.alert(ForgotPasswordFragment.this, R.string.auth_forgot_password,
                                    getString(R.string.whatsapp_code_expired), R.string.auth_ok, null, 0, null);
                        }

                        @Override
                        public void onRefused(String message) {
                            showForm(true);
                            Messages.snack(ForgotPasswordFragment.this, message);
                        }
                    });
        });
    }

    /** Shows the number, the new password and "Minta Kode" (true) or hides them while the code is shown (false). */
    private void showForm(boolean shown) {
        int visibility = shown ? View.VISIBLE : View.GONE;
        binding.phonePill.setVisibility(visibility);
        binding.passwordPill.setVisibility(visibility);
        binding.confirmPill.setVisibility(visibility);
        binding.requestGroup.setVisibility(visibility);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        code.hide();
        binding = null;
    }
}
