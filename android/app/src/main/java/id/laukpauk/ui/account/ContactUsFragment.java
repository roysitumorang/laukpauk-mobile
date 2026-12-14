package id.laukpauk.ui.account;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import id.laukpauk.R;
import id.laukpauk.data.model.setting.BuyerSetting;
import id.laukpauk.databinding.FragmentContactUsBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.AppBars;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.common.Messages;

/** HubungiKami.dart: chat with Laukpauk on WhatsApp. */
public class ContactUsFragment extends Fragment {

    private FragmentContactUsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentContactUsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppBars.setup(this, binding.appBar, getString(R.string.account_contact_title));
        Images.asset(binding.image, "hubungi-kami.png");
        AppContainer c = AppContainer.from(requireContext());
        ContactUsViewModel viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new ContactUsViewModel(c.settingRepository)))
                .get(ContactUsViewModel.class);

        viewModel.getLoaded().observe(getViewLifecycleOwner(), loaded -> {
            BuyerSetting.Contact contact = viewModel.getContact();
            binding.progress.setVisibility(loaded ? View.GONE : View.VISIBLE);
            binding.contact.setVisibility(contact != null ? View.VISIBLE : View.GONE);
            binding.failed.setVisibility(loaded && contact == null ? View.VISIBLE : View.GONE);
            if (contact == null) {
                return;
            }
            String url = contact.url;
            binding.chatWhatsapp.setText(getString(R.string.account_contact_chat,
                    getString(contact.telegram ? R.string.messaging_app_telegram : R.string.messaging_app_whatsapp)));
            binding.chatWhatsapp.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (RuntimeException e) {
                    Messages.info(this, getString(R.string.account_url_failed_title),
                            getString(R.string.account_url_failed_message, url), null);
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
