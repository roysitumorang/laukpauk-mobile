package id.laukpauk.ui.auth;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import id.laukpauk.R;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.CodeBoxes;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.PhoneNumberHint;
import id.laukpauk.ui.common.Messages;

import id.laukpauk.databinding.FragmentLoginBinding;

/**
 * Sign-in with the phone number and password. When the backend also wants the code it sent over WhatsApp (setting
 * otp_required_for_login), the credentials hide and six code boxes show; the password stays in its field for the
 * sign-in with the code and for "Kirim ulang kode", which signs in again without one.
 */
public class LoginFragment extends Fragment {

    /** Seconds before another code can be asked for; the backend keeps a code younger than its own interval. */
    private static final int RESEND_SECONDS = 60;

    private FragmentLoginBinding binding;
    private final PhoneNumberHint phoneHint = new PhoneNumberHint(this);
    private AuthViewModel viewModel;
    private CodeBoxes code;
    private CountDownTimer countdown;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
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
        binding.registerLink.setOnClickListener(v -> AuthFlow.replaceWith(this, R.id.registerFragment));
        binding.forgotLink.setOnClickListener(v -> AuthFlow.replaceWith(this, R.id.forgotPasswordFragment));
        viewModel.getBusy().observe(getViewLifecycleOwner(), busy -> {
            AuthFlow.setBusy(binding.loginButton, binding.loginSpinner, busy);
            AuthFlow.setBusy(binding.otpButton, binding.otpSpinner, busy);
            binding.loadingOverlay.setVisibility(busy ? View.VISIBLE : View.GONE);
        });
        code = CodeBoxes.bind(binding.code1, binding.code2, binding.code3, binding.code4, binding.code5, binding.code6);
        binding.otpButton.setOnClickListener(v -> {
            if (viewModel.isBusy()) {
                return;
            }
            if (!code.isComplete()) {
                Messages.snack(this, getString(R.string.auth_unlock_incomplete));
                return;
            }
            signIn(code.code());
        });
        binding.resendOtp.setOnClickListener(v -> {
            if (!viewModel.isBusy() && countdown == null) {
                signIn(null);
            }
        });
        binding.changeAccount.setOnClickListener(v -> showCredentials());
        binding.loginButton.setOnClickListener(v -> {
            if (!viewModel.isBusy()) {
                signIn(null);
            }
        });
    }

    /**
     * Signs in with the typed number and password, and with the WhatsApp code when otp is given. A 202 shows the
     * code step (or, from it, restarts the resend countdown after a new code was sent).
     */
    private void signIn(@Nullable String otp) {
        boolean fromCode = binding.otpGroup.getVisibility() == View.VISIBLE;
        viewModel.login(binding.phoneNumber.getText().toString(), binding.password.getText().toString(), otp, r -> {
            if (binding == null) {
                return;
            }
            if (!r.isSuccess() || r.data == null) {
                Messages.snack(this, getString(R.string.auth_failed_connection));
            } else if (r.data.otpRequired) {
                if (fromCode) {
                    Messages.snack(this, getString(R.string.auth_reset_resent));
                }
                showCode();
            } else if (!r.data.authenticated && MESSAGE_LOCKED.equals(r.data.message)) {
                showCredentials();
                Bundle args = new Bundle();
                args.putString("login", binding.phoneNumber.getText().toString());
                AuthFlow.alert(this, R.string.auth_login_heading, getString(R.string.auth_login_locked),
                        R.string.auth_unlock_enter_code,
                        () -> NavHostFragment.findNavController(this).navigate(R.id.unlockFragment, args),
                        R.string.auth_close, null);
            } else if (!r.data.authenticated && fromCode && !MESSAGE_LOGIN_FAILED.equals(r.data.message)) {
                // a wrong, used or expired code; the password was right
                code.clear();
                AuthFlow.alert(this, R.string.auth_login_otp_title, getString(MESSAGE_LAST_ATTEMPT.equals(r.data.message)
                                ? R.string.auth_login_otp_last_attempt : R.string.auth_login_otp_failed),
                        R.string.auth_ok, null, 0, null);
            } else if (!r.data.authenticated) {
                showCredentials();
                Bundle args = new Bundle();
                args.putString("login", binding.phoneNumber.getText().toString());
                AuthFlow.alert(this, R.string.auth_login_heading, loginFailedText(r.data.message),
                        R.string.auth_forgot_password,
                        () -> NavHostFragment.findNavController(this).navigate(R.id.forgotPasswordFragment, args),
                        R.string.auth_close, null);
            } else if (!r.data.phoneConfirmed) {
                // the WhatsApp code of sign-up still has to be entered (it can be skipped there)
                AuthFlow.replaceWith(this, R.id.registrationOtpFragment);
            } else {
                AuthFlow.finish(this);
            }
        });
    }

    /** Hides the credentials and shows the code boxes, counting down to "Kirim ulang kode". */
    private void showCode() {
        binding.credentialsGroup.setVisibility(View.GONE);
        binding.otpGroup.setVisibility(View.VISIBLE);
        binding.otpNote.setText(getString(R.string.auth_login_otp_note, binding.phoneNumber.getText().toString()));
        code.clear();
        binding.code1.requestFocus();
        stopCountdown();
        binding.resendOtp.setEnabled(false);
        binding.resendOtp.setAlpha(0.5f);
        countdown = new CountDownTimer(RESEND_SECONDS * 1000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (binding != null) {
                    binding.resendOtp.setText(getString(R.string.auth_reset_resend_wait,
                            (int) Math.ceil(millisUntilFinished / 1000.0)));
                }
            }

            @Override
            public void onFinish() {
                countdown = null;
                if (binding != null) {
                    binding.resendOtp.setText(R.string.auth_reset_resend);
                    binding.resendOtp.setEnabled(true);
                    binding.resendOtp.setAlpha(1f);
                }
            }
        }.start();
    }

    /** Back to the number and password, e.g. to change them or after the account locked. */
    private void showCredentials() {
        stopCountdown();
        binding.otpGroup.setVisibility(View.GONE);
        binding.credentialsGroup.setVisibility(View.VISIBLE);
        binding.password.requestFocus();
    }

    private void stopCountdown() {
        if (countdown != null) {
            countdown.cancel();
            countdown = null;
        }
    }

    /** The backend's sign-in refusal for a locked account. */
    private static final String MESSAGE_LOCKED = "your account has been locked due to too many failed attempts";
    /** The backend's sign-in refusal for a wrong password (or a wrong code with a wrong password). */
    private static final String MESSAGE_LOGIN_FAILED = "login failed";
    /** The backend's sign-in refusal one wrong password before the account locks. */
    private static final String MESSAGE_LAST_ATTEMPT = "you have one more attempt before your account is locked";

    /**
     * The wrong-credentials text; one wrong password away from locking says so instead (matched on the backend's
     * message). A locked account gets its own alert, which offers the unlock screen.
     */
    private String loginFailedText(String message) {
        String failed = getString(R.string.auth_login_failed) + "\n\n";
        if (MESSAGE_LAST_ATTEMPT.equals(message)) {
            return failed + getString(R.string.auth_login_last_attempt);
        }
        return failed + getString(R.string.auth_login_failed_suggestion);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopCountdown();
        binding = null;
    }
}
