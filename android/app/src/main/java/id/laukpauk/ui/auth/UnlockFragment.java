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
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.ui.common.WhatsappCodePanel;

/**
 * Unlocks an account locked after too many failed sign-ins: "Minta Kode" asks {@code POST buyer/users/unlock/request}
 * for a code, which the user sends from the account's WhatsApp; the screen polls {@code POST buyer/users/unlock} until
 * it came, then goes back to the login screen. Opened from the login screen's locked alert with the number typed
 * there.
 */
public class UnlockFragment extends Fragment {

    private FragmentUnlockBinding binding;
    private AuthViewModel viewModel;
    private WhatsappCodePanel code;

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
        code = new WhatsappCodePanel(this, binding.whatsappCode);
        String login = getArguments() == null ? "" : getArguments().getString("login", "");
        if (savedInstanceState == null) {
            binding.login.setText(login);
        }
        binding.login.requestFocus();
        binding.unlockButton.setOnClickListener(v -> {
            String typed = binding.login.getText().toString().trim();
            if (viewModel.isBusy() || typed.isEmpty()) {
                return;
            }
            viewModel.requestUnlock(typed, r -> {
                if (binding == null) {
                    return;
                }
                if (!r.isSuccess() || r.data == null) {
                    Messages.snack(this, getString(R.string.auth_failed_connection));
                    return;
                }
                showRequest(false);
                code.show(r.data, cb -> viewModel.unlock(typed, r.data.challenge, cb),
                        new WhatsappCodePanel.Listener<Boolean>() {
                            @Override
                            public void onDone(Boolean value) {
                                Toast.makeText(requireContext(), R.string.auth_unlock_success, Toast.LENGTH_LONG).show();
                                NavHostFragment.findNavController(UnlockFragment.this).popBackStack();
                            }

                            @Override
                            public void onExpired() {
                                showRequest(true);
                                AuthFlow.alert(UnlockFragment.this, R.string.auth_unlock_title,
                                        getString(R.string.whatsapp_code_expired), R.string.auth_ok, null, 0, null);
                            }

                            @Override
                            public void onRefused(String message) {
                                showRequest(true);
                                Messages.snack(UnlockFragment.this, message);
                            }
                        });
            });
        });
    }

    /** Shows the number and "Minta Kode" (true) or hides them while the code is shown (false). */
    private void showRequest(boolean shown) {
        int visibility = shown ? View.VISIBLE : View.GONE;
        binding.loginPill.setVisibility(visibility);
        binding.requestGroup.setVisibility(visibility);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        code.hide();
        binding = null;
    }
}
