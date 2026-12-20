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
import id.laukpauk.databinding.FragmentRegistrationOtpBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.Messages;
import id.laukpauk.ui.common.WhatsappCodePanel;

/**
 * Confirms the signed-in buyer's mobile phone: it asks {@code POST buyer/users/mobile_phone/confirmation} for a code
 * right away, which the buyer sends from that phone's WhatsApp, and polls {@code POST buyer/users/mobile_phone/confirm}
 * until it came. Shown after registering, after a login while the phone is not confirmed yet, and before checkout.
 * "Lewati" keeps the buyer signed in; an expired code offers "Minta Kode" again.
 */
public class RegistrationOtpFragment extends Fragment {

    private FragmentRegistrationOtpBinding binding;
    private AuthViewModel viewModel;
    private WhatsappCodePanel code;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegistrationOtpBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppContainer c = AppContainer.from(requireContext());
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new AuthViewModel(c.authRepository))).get(AuthViewModel.class);
        Images.asset(binding.logo, "laukpauk.png");
        code = new WhatsappCodePanel(this, binding.whatsappCode);
        viewModel.getBusy().observe(getViewLifecycleOwner(),
                busy -> AuthFlow.setBusy(binding.requestButton, binding.requestSpinner, busy));
        // "Lewati": stay signed in without confirming now; the next login asks again.
        binding.skipButton.setOnClickListener(v -> {
            AppContainer.from(requireContext()).session.skipRegistrationOtp();
            AuthFlow.finish(this);
        });
        binding.requestButton.setOnClickListener(v -> {
            if (!viewModel.isBusy()) {
                requestCode();
            }
        });
        requestCode();
    }

    private void requestCode() {
        viewModel.requestMobilePhoneConfirmation(r -> {
            if (binding == null) {
                return;
            }
            if (!r.isSuccess()) {
                binding.requestGroup.setVisibility(View.VISIBLE);
                Messages.snack(this, getString(R.string.auth_failed_connection));
                return;
            }
            if (r.data == null) {
                // already confirmed
                AuthFlow.finish(this);
                return;
            }
            binding.requestGroup.setVisibility(View.GONE);
            code.show(r.data, cb -> viewModel.confirmMobilePhone(r.data.challenge, cb),
                    new WhatsappCodePanel.Listener<Boolean>() {
                        @Override
                        public void onDone(Boolean value) {
                            // confirmed: close this screen and go on with what the buyer was doing (e.g. the next
                            // checkout step, the delivery address)
                            Toast.makeText(requireContext(), R.string.auth_otp_success, Toast.LENGTH_SHORT).show();
                            AuthFlow.finish(RegistrationOtpFragment.this);
                        }

                        @Override
                        public void onExpired() {
                            binding.requestGroup.setVisibility(View.VISIBLE);
                            AuthFlow.alert(RegistrationOtpFragment.this, R.string.auth_confirm_phone_title,
                                    getString(R.string.whatsapp_code_expired), R.string.auth_ok, null, 0, null);
                        }

                        @Override
                        public void onRefused(String message) {
                            binding.requestGroup.setVisibility(View.VISIBLE);
                            Messages.snack(RegistrationOtpFragment.this, message);
                        }
                    });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        code.hide();
        binding = null;
    }
}
