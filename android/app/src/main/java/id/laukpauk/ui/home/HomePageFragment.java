package id.laukpauk.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.tabs.TabLayoutMediator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;


import java.util.ArrayList;

import id.laukpauk.R;
import id.laukpauk.data.model.home.WalletInfo;
import id.laukpauk.databinding.FragmentHomePageBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.Images;
import id.laukpauk.ui.delivery.DeliveryFlow;
import id.laukpauk.util.Currency;

/** Header, hero slider, wallet, "Beli lagi", "Untuk Anda", the first products, "Terakhir dilihat" and konten blocks. */
public class HomePageFragment extends Fragment {
    /** True while a category's products load (a second tap waits). */
    private boolean openingCategory;

    private FragmentHomePageBinding binding;
    private HomeViewModel viewModel;
    private ProductSectionViewModel productViewModel;
    private HistoryViewModel historyViewModel;
    private AppContainer c;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomePageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        c = AppContainer.from(requireContext());
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new HomeViewModel(c.homeRepository))).get(HomeViewModel.class);
        productViewModel = new ViewModelProvider(this, ViewModelFactory.of(
                () -> new ProductSectionViewModel(c.homeRepository, c.deliveryRepository)))
                .get("products", ProductSectionViewModel.class);
        historyViewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new HistoryViewModel(c.homeRepository))).get(HistoryViewModel.class);

        binding.header.bind(this);

        binding.refresh.setColorSchemeColors(requireContext().getColor(R.color.brand_dark));
        binding.refresh.setOnRefreshListener(() -> {
            viewModel.refresh();
            productViewModel.reload();
            historyViewModel.reload();
            binding.refresh.setRefreshing(false);
        });

        setupHero();
        setupWallet();
        new ProductSection(this, binding.product, productViewModel);
        new HistorySection(this, binding.buyAgain, R.string.home_buy_again_title, historyViewModel.getBuyAgain(),
                0, null);
        new HistorySection(this, binding.forYou, R.string.home_for_you_title, historyViewModel.getForYou(), 0, null,
                true);
        new HistorySection(this, binding.recentlyViewed, R.string.home_recently_viewed_title,
                historyViewModel.getRecentlyViewed(), R.string.home_recently_viewed_clear,
                v -> historyViewModel.clearRecentlyViewed(() -> {
                    if (isAdded()) {
                        android.widget.Toast.makeText(requireContext(), R.string.home_recently_viewed_clear_failed,
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                }));
        setupContent();
        viewModel.start();
        GiftAlert.maybeShow(this);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.checkLogin();
        }
        // a product viewed, an order completed or a sign-in/out since the page last showed
        if (historyViewModel != null) {
            historyViewModel.reload();
        }
    }

    private void setupHero() {
        HeroAdapter hero = new HeroAdapter();
        binding.heroPager.setAdapter(hero);
        AutoPager.attach(binding.heroPager);
        // a dot per banner under the pager
        new TabLayoutMediator(binding.heroDots, binding.heroPager, (tab, position) -> { }).attach();

        CategoryRowAdapter categories = new CategoryRowAdapter(k -> {
            if (!openingCategory) {
                openingCategory = true;
                HomeNav.openCategory(this, AppContainer.from(requireContext()), k, () -> openingCategory = false);
            }
        });
        binding.categoryRow.setAdapter(categories);
        viewModel.getCategories().observe(getViewLifecycleOwner(), res -> {
            boolean has = res != null && res.isSuccess() && res.data != null && !res.data.isEmpty();
            categories.submitList(has ? res.data : null);
            binding.categoryRow.setVisibility(has ? View.VISIBLE : View.GONE);
        });
        viewModel.getBanners().observe(getViewLifecycleOwner(), res -> {
            if (res == null) {
                return;
            }
            binding.heroProgress.setVisibility(res.isLoading() ? View.VISIBLE : View.GONE);
            if (!res.isLoading()) {
                hero.submit(res.isSuccess() && res.data != null ? res.data : new ArrayList<>());
            }
        });
    }

    private void setupWallet() {
        Images.asset(binding.wallet.walletIcon, "icons/buyer/wallet.png");
        Images.asset(binding.wallet.voucherIcon, "icons/buyer/voucher.png");
        Images.asset(binding.wallet.pointsIcon, "points.png");
        Images.asset(binding.wallet.referralIcon, "referral.png");
        binding.wallet.wallet.setOnClickListener(v -> go(R.id.walletHistoryFragment));
        binding.wallet.voucher.setOnClickListener(v -> go(R.id.voucherFragment));
        binding.wallet.points.setOnClickListener(v -> go(R.id.pointsHistoryFragment));
        binding.wallet.referral.setOnClickListener(v -> go(R.id.referralCodeFragment));
        viewModel.getLoggedIn().observe(getViewLifecycleOwner(), login -> {
            int vis = Boolean.TRUE.equals(login) ? View.VISIBLE : View.GONE;
            binding.wallet.walletValue.setVisibility(vis);
            binding.wallet.voucherValue.setVisibility(vis);
            binding.wallet.pointsValue.setVisibility(vis);
            if (vis == View.VISIBLE) {
                binding.wallet.walletValue.setText(R.string.home_wallet_fetching);
                binding.wallet.voucherValue.setText(R.string.home_wallet_fetching);
                binding.wallet.pointsValue.setText(R.string.home_wallet_fetching);
            }
        });
        viewModel.getWallet().observe(getViewLifecycleOwner(), res -> {
            if (res == null || !res.isSuccess() || res.data == null) {
                return;
            }
            WalletInfo w = res.data;
            binding.wallet.walletValue.setText(Currency.formatRupiah(w.walletTotal, 0));
            binding.wallet.voucherValue.setText(w.voucherCount >= 1
                    ? getString(R.string.home_wallet_voucher_count, Currency.formatUnit(w.voucherCount))
                    : getString(R.string.home_wallet_no_voucher));
            binding.wallet.pointsValue.setText(Currency.formatRupiah(w.points, 0));
        });
    }

    private void go(int destination) {
        NavHostFragment.findNavController(this).navigate(destination);
    }

    private void setupContent() {
        ContentAdapter adapter = new ContentAdapter(c.homeRepository::getLowestPrice, ProductListener.navigating(this),
                new ContentAdapter.Listener() {
                    @Override
                    public void onViewAll(id.laukpauk.data.model.home.Content content) {
                        HomeNav.openContentAll(HomePageFragment.this, content);
                    }

                    @Override
                    public void onBanner(id.laukpauk.data.model.home.Content content,
                                         id.laukpauk.data.model.home.ContentItem item) {
                        HomeNav.openBanner(HomePageFragment.this, content, item);
                    }
                });
        binding.contentList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.contentList.setAdapter(adapter);
        viewModel.getContent().observe(getViewLifecycleOwner(), res -> {
            if (res == null) {
                return;
            }
            binding.contentProgress.setVisibility(res.isLoading() ? View.VISIBLE : View.GONE);
            if (!res.isLoading()) {
                adapter.submitList(res.data);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
