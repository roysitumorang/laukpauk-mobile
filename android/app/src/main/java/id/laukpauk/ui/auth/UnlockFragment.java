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
import androidx.navigation.fragment.NavHostFragment;

import id.laukpauk.R;
import id.laukpauk.databinding.FragmentUnlockBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.CodeBoxes;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.Messages;

/**
 * Unlocks an account locked after too many failed sign-ins with the 6-digit code the backend sent by WhatsApp
 * ({@code POST buyer/users/unlock}). Opened from the login screen's locked alert with the login typed there; on
 * success it goes back to the login screen.
 */
public class UnlockFragment extends Fragment {

    private FragmentUnlockBinding binding;
    private AuthViewModel viewModel;
    private CodeBoxes code;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentUnlockBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppContainer c = AppContainer.from(requireContext());
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new AuthViewModel(c.authRepository))).get(AuthViewModel.class);
        Images.asset(binding.logo, "laukpauk.png");
        viewModel.getBusy().observe(getViewLifecycleOwner(),
                busy -> AuthFlow.setBusy(binding.unlockButton, binding.unlockSpinner, busy));
        code = CodeBoxes.bind(binding.code1, binding.code2, binding.code3, binding.code4, binding.code5, binding.code6);
        String login = getArguments() == null ? "" : getArguments().getString("login", "");
        if (savedInstanceState == null) {
            binding.login.setText(login);
        }
        (login.isEmpty() ? binding.login : binding.code1).requestFocus();
        binding.unlockButton.setOnClickListener(v -> {
            if (viewModel.isBusy()) {
                return;
            }
            if (!code.isComplete()) {
                Messages.snack(this, getString(R.string.auth_unlock_incomplete));
                return;
            }
            viewModel.unlock(binding.login.getText().toString(), code.code(), r -> {
                if (binding == null) {
                    return;
                }
                if (!r.isSuccess()) {
                    Messages.snack(this, getString(R.string.auth_failed_connection));
                } else if (Boolean.TRUE.equals(r.data)) {
                    Toast.makeText(requireContext(), R.string.auth_unlock_success, Toast.LENGTH_LONG).show();
                    NavHostFragment.findNavController(this).popBackStack();
                } else {
                    code.clear();
                    AuthFlow.alert(this, R.string.auth_unlock_title, getString(R.string.auth_unlock_failed),
                            R.string.auth_ok, null, 0, null);
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
