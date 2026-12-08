package id.laukpauk.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import id.laukpauk.R;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.PhoneNumberHint;
import id.laukpauk.ui.common.Messages;

import id.laukpauk.databinding.FragmentForgotPasswordBinding;

/**
 * Asks for a password reset code ({@code POST buyer/users/password_reset}) for the typed phone number, then opens
 * {@link ResetPasswordFragment} to enter it with the new password.
 */
public class ForgotPasswordFragment extends Fragment {

    private FragmentForgotPasswordBinding binding;
    private final PhoneNumberHint phoneHint = new PhoneNumberHint(this);
    private AuthViewModel viewModel;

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
            if (typed.isEmpty()) {
                binding.phoneNumber.requestFocus();
                return;
            }
            viewModel.requestPasswordReset(typed, r -> {
                if (binding == null) {
                    return;
                }
                if (!r.isSuccess()) {
                    Messages.snack(this, getString(R.string.auth_failed_connection));
                    return;
                }
                Bundle args = new Bundle();
                args.putString("login", typed);
                NavHostFragment.findNavController(this).navigate(R.id.resetPasswordFragment, args,
                        new NavOptions.Builder().setPopUpTo(R.id.forgotPasswordFragment, true).build());
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
