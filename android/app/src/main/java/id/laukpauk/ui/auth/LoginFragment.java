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
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.PhoneNumberHint;
import id.laukpauk.ui.common.Messages;

import id.laukpauk.databinding.FragmentLoginBinding;

public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private final PhoneNumberHint phoneHint = new PhoneNumberHint(this);
    private AuthViewModel viewModel;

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
            binding.loadingOverlay.setVisibility(busy ? View.VISIBLE : View.GONE);
        });
        binding.loginButton.setOnClickListener(v -> {
            if (viewModel.isBusy()) {
                return;
            }
            viewModel.login(binding.phoneNumber.getText().toString(), binding.password.getText().toString(), r -> {
                if (binding == null) {
                    return;
                }
                if (!r.isSuccess() || r.data == null) {
                    Messages.snack(this, getString(R.string.auth_failed_connection));
                } else if (!r.data.authenticated && MESSAGE_LOCKED.equals(r.data.message)) {
                    Bundle args = new Bundle();
                    args.putString("login", binding.phoneNumber.getText().toString());
                    AuthFlow.alert(this, R.string.auth_login_heading, getString(R.string.auth_login_locked),
                            R.string.auth_unlock_enter_code,
                            () -> NavHostFragment.findNavController(this).navigate(R.id.unlockFragment, args),
                            R.string.auth_close, null);
                } else if (!r.data.authenticated) {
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
        });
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
        binding = null;
    }
}
