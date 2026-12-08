package id.laukpauk.ui.auth;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import id.laukpauk.R;
import id.laukpauk.databinding.FragmentResetPasswordBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.CodeBoxes;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.Messages;

/**
 * Sets a new password with the 6-digit code the backend sent by WhatsApp ({@code POST
 * buyer/users/password_reset/confirm}). Opened from {@link ForgotPasswordFragment} with the login typed there; "Kirim
 * ulang kode" asks for a new code after {@link #RESEND_SECONDS}. On success it goes to the login screen.
 */
public class ResetPasswordFragment extends Fragment {

    /** Seconds before another code can be asked for; the backend ignores asks sooner than its own interval. */
    private static final int RESEND_SECONDS = 60;
    private static final int MIN_PASSWORD_LENGTH = 8;

    private FragmentResetPasswordBinding binding;
    private AuthViewModel viewModel;
    private CodeBoxes code;
    private CountDownTimer countdown;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentResetPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppContainer c = AppContainer.from(requireContext());
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new AuthViewModel(c.authRepository))).get(AuthViewModel.class);
        Images.asset(binding.logo, "laukpauk.png");
        AuthFlow.bindPasswordToggle(binding.password, binding.togglePassword);
        AuthFlow.bindPasswordToggle(binding.confirmPassword, binding.toggleConfirm);
        viewModel.getBusy().observe(getViewLifecycleOwner(),
                busy -> AuthFlow.setBusy(binding.resetButton, binding.resetSpinner, busy));
        code = CodeBoxes.bind(binding.code1, binding.code2, binding.code3, binding.code4, binding.code5, binding.code6);
        String login = getArguments() == null ? "" : getArguments().getString("login", "");
        binding.note.setText(getString(R.string.auth_reset_note, login));
        binding.code1.requestFocus();
        startCountdown();
        binding.resend.setOnClickListener(v -> {
            if (viewModel.isBusy() || countdown != null) {
                return;
            }
            viewModel.requestPasswordReset(login, r -> {
                if (binding == null) {
                    return;
                }
                if (!r.isSuccess()) {
                    Messages.snack(this, getString(R.string.auth_failed_connection));
                    return;
                }
                code.clear();
                Messages.snack(this, getString(R.string.auth_reset_resent));
                startCountdown();
            });
        });
        binding.resetButton.setOnClickListener(v -> {
            if (viewModel.isBusy()) {
                return;
            }
            String password = binding.password.getText().toString();
            if (!code.isComplete()) {
                Messages.snack(this, getString(R.string.auth_unlock_incomplete));
            } else if (password.codePointCount(0, password.length()) < MIN_PASSWORD_LENGTH) {
                binding.password.requestFocus();
                Messages.snack(this, getString(R.string.auth_reset_password_short));
            } else if (!password.equals(binding.confirmPassword.getText().toString())) {
                binding.confirmPassword.requestFocus();
                Messages.snack(this, getString(R.string.auth_reset_password_mismatch));
            } else {
                viewModel.resetPassword(login, code.code(), password, r -> {
                    if (binding == null) {
                        return;
                    }
                    if (!r.isSuccess()) {
                        Messages.snack(this, getString(R.string.auth_failed_connection));
                    } else if (Boolean.TRUE.equals(r.data)) {
                        Toast.makeText(requireContext(), R.string.auth_reset_success, Toast.LENGTH_LONG).show();
                        AuthFlow.replaceWith(this, R.id.loginFragment);
                    } else {
                        code.clear();
                        AuthFlow.alert(this, R.string.auth_reset_title, getString(R.string.auth_reset_failed),
                                R.string.auth_ok, null, 0, null);
                    }
                });
            }
        });
    }

    /** Disables "Kirim ulang kode" for RESEND_SECONDS, counting down on it. */
    private void startCountdown() {
        binding.resend.setEnabled(false);
        binding.resend.setAlpha(0.5f);
        countdown = new CountDownTimer(RESEND_SECONDS * 1000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (binding != null) {
                    binding.resend.setText(getString(R.string.auth_reset_resend_wait,
                            (int) Math.ceil(millisUntilFinished / 1000.0)));
                }
            }

            @Override
            public void onFinish() {
                countdown = null;
                if (binding != null) {
                    binding.resend.setText(R.string.auth_reset_resend);
                    binding.resend.setEnabled(true);
                    binding.resend.setAlpha(1f);
                }
            }
        }.start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (countdown != null) {
            countdown.cancel();
            countdown = null;
        }
        binding = null;
    }
}
