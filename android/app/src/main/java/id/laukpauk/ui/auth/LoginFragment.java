package id.laukpauk.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import id.laukpauk.R;
import id.laukpauk.data.repository.AuthRepository;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.PhoneNumberHint;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.ui.common.WhatsappCodePanel;

import id.laukpauk.databinding.FragmentLoginBinding;

/**
 * Sign-in with the phone number and password. When the backend also wants a code sent from the account's WhatsApp
 * (setting otp_required_for_login), the credentials hide and the code shows with a button that opens WhatsApp; the
 * screen polls until it came, and an expired code offers a new one (signing in again).
 */
public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private final PhoneNumberHint phoneHint = new PhoneNumberHint(this);
    private AuthViewModel viewModel;
    private WhatsappCodePanel code;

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
            AuthFlow.setBusy(binding.newOtpButton, binding.newOtpSpinner, busy);
            binding.loadingOverlay.setVisibility(busy ? View.VISIBLE : View.GONE);
        });
        code = new WhatsappCodePanel(this, binding.whatsappCode);
        binding.changeAccount.setOnClickListener(v -> showCredentials());
        binding.newOtpButton.setOnClickListener(v -> {
            if (!viewModel.isBusy()) {
                signIn();
            }
        });
        binding.loginButton.setOnClickListener(v -> {
            if (!viewModel.isBusy()) {
                signIn();
            }
        });
    }

    /** Signs in with the typed number and password; a 202 shows the code to send from the account's WhatsApp. */
    private void signIn() {
        String login = binding.phoneNumber.getText().toString();
        viewModel.login(login, binding.password.getText().toString(), r -> {
            if (binding == null) {
                return;
            }
            if (!r.isSuccess() || r.data == null) {
                Messages.snack(this, getString(R.string.auth_failed_connection));
            } else if (r.data.otp != null) {
                showCode();
                code.show(r.data.otp, cb -> viewModel.signInWhatsapp(login, r.data.otp.challenge, cb),
                        new WhatsappCodePanel.Listener<AuthRepository.LoginResult>() {
                            @Override
                            public void onDone(AuthRepository.LoginResult result) {
                                signedIn(result);
                            }

                            @Override
                            public void onExpired() {
                                binding.newOtp.setVisibility(View.VISIBLE);
                                AuthFlow.alert(LoginFragment.this, R.string.auth_login_otp_title,
                                        getString(R.string.whatsapp_code_expired), R.string.auth_ok, null, 0, null);
                            }

                            @Override
                            public void onRefused(String message) {
                                showCredentials();
                                refused(message);
                            }
                        });
            } else if (!r.data.authenticated) {
                showCredentials();
                refused(r.data.message);
            } else {
                signedIn(r.data);
            }
        });
    }

    private void signedIn(AuthRepository.LoginResult result) {
        if (result != null && !result.phoneConfirmed) {
            // the phone still has to be confirmed (it can be skipped there)
            AuthFlow.replaceWith(this, R.id.registrationOtpFragment);
        } else {
            AuthFlow.finish(this);
        }
    }

    /** The alert for a refused sign-in: a locked account offers the unlock screen, a wrong password the reset. */
    private void refused(String message) {
        Bundle args = new Bundle();
        args.putString("login", binding.phoneNumber.getText().toString());
        if (MESSAGE_LOCKED.equals(message)) {
            AuthFlow.alert(this, R.string.auth_login_heading, getString(R.string.auth_login_locked),
                    R.string.auth_unlock_open,
                    () -> NavHostFragment.findNavController(this).navigate(R.id.unlockFragment, args),
                    R.string.auth_close, null);
        } else {
            AuthFlow.alert(this, R.string.auth_login_heading, loginFailedText(message),
                    R.string.auth_forgot_password,
                    () -> NavHostFragment.findNavController(this).navigate(R.id.forgotPasswordFragment, args),
                    R.string.auth_close, null);
        }
    }

    /** Hides the credentials for the code step. */
    private void showCode() {
        binding.credentialsGroup.setVisibility(View.GONE);
        binding.newOtp.setVisibility(View.GONE);
        binding.otpGroup.setVisibility(View.VISIBLE);
    }

    /** Back to the number and password, e.g. to change them or after the account locked. */
    private void showCredentials() {
        code.hide();
        binding.otpGroup.setVisibility(View.GONE);
        binding.credentialsGroup.setVisibility(View.VISIBLE);
        binding.password.requestFocus();
    }

    /** The backend's sign-in refusal for a locked account. */
    private static final String MESSAGE_LOCKED = "your account has been locked due to too many failed attempts";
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
        code.hide();
        binding = null;
    }
}
