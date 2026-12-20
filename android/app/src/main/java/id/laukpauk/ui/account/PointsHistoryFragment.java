package id.laukpauk.ui.account;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.List;

import com.google.android.material.tabs.TabLayout;

import id.laukpauk.R;
import id.laukpauk.data.model.account.BuyerPoint;
import id.laukpauk.databinding.FragmentPointsHistoryBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.AppBars;
import id.laukpauk.ui.common.AuthGate;

/** The points history of the signed-in user. */
public class PointsHistoryFragment extends Fragment {

    private FragmentPointsHistoryBinding binding;
    private PointsHistoryViewModel viewModel;
    private boolean started;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPointsHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppBars.setup(this, binding.appBar, getString(R.string.account_points_title));
        AppContainer c = AppContainer.from(requireContext());
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new PointsHistoryViewModel(c.userRepository)))
                .get(PointsHistoryViewModel.class);
        PointsHistoryAdapter adapter = new PointsHistoryAdapter();
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        // the list sits in the scroll view: its end is the scroll view's end
        binding.scroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener)
                (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                    if (scrollY > oldScrollY && !v.canScrollVertically(1)) {
                        viewModel.loadMore();
                    }
                });

        int[] labels = {R.string.account_wallet_tab_all, R.string.account_wallet_tab_referral,
                R.string.account_points_tab_shopping};
        for (int label : labels) {
            binding.tabs.addTab(binding.tabs.newTab().setText(getString(label)));
        }
        TabLayout.Tab selected = binding.tabs.getTabAt(viewModel.getTab().getValue() == null ? 0
                : viewModel.getTab().getValue());
        if (selected != null) {
            selected.select();
        }
        binding.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.selectTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        binding.refresh.setOnRefreshListener(viewModel::load);
        started = false;
        AuthGate.require(this, () -> start(adapter));
    }

    private void start(PointsHistoryAdapter adapter) {
        if (binding == null || started) {
            return;
        }
        started = true;
        viewModel.getHistory().observe(getViewLifecycleOwner(), res -> {
            if (res == null) {
                return;
            }
            boolean loading = res.isLoading();
            binding.progress.setVisibility(loading && !binding.refresh.isRefreshing() ? View.VISIBLE : View.GONE);
            if (loading) {
                adapter.submitList(null);
                binding.empty.setVisibility(View.GONE);
            } else {
                binding.refresh.setRefreshing(false);
                List<BuyerPoint> items = res.data;
                adapter.submitList(items);
                boolean empty = items == null || items.isEmpty();
                binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
            }
        });
        if (viewModel.getHistory().getValue() == null) {
            viewModel.load();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
