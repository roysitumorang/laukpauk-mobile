package id.laukpauk.ui.notification;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import id.laukpauk.R;
import id.laukpauk.data.Resource;
import id.laukpauk.data.model.notification.BuyerNotification;
import id.laukpauk.databinding.FragmentNotificationBinding;
import id.laukpauk.di.AppContainer;
import id.laukpauk.di.ViewModelFactory;
import id.laukpauk.ui.common.AuthGate;
import id.laukpauk.ui.startup.MainRouter;

/**
 * Notifikasi: the buyer's notifications (signed-in users only), newest first, with "Tandai semua dibaca". Tapping one
 * marks it read and opens its link (an order's Detail Transaksi), or its own detail when it has none.
 *
 * Reference implementation of the app's screen pattern: ViewBinding layout, a ViewModel built by
 * {@link ViewModelFactory} with its repository injected from {@link AppContainer}, LiveData observed with the
 * view's lifecycle, ListAdapters for lists, and navigation through the NavController.
 */
public class NotificationFragment extends Fragment {

    private FragmentNotificationBinding binding;
    private NotificationViewModel viewModel;
    private NotificationAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AppContainer c = AppContainer.from(requireContext());
        viewModel = new ViewModelProvider(this,
                ViewModelFactory.of(() -> new NotificationViewModel(c.notificationRepository)))
                .get(NotificationViewModel.class);
        adapter = new NotificationAdapter(item -> viewModel.open(item, result -> {
            if (!isAdded()) {
                return;
            }
            if (!result.isSuccess()) {
                Toast.makeText(requireContext(), R.string.notification_status_change_failed, Toast.LENGTH_SHORT).show();
                return;
            }
            openLinkOrDetail(item);
        }));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        binding.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 0 && !rv.canScrollVertically(1)) {
                    viewModel.loadMore();
                }
            }
        });
        binding.empty.emptyText.setText(R.string.notification_empty);
        binding.readAll.setOnClickListener(v -> {
            binding.readAll.setEnabled(false);
            viewModel.readAll(result -> {
                if (binding == null) {
                    return;
                }
                binding.readAll.setEnabled(true);
                if (!result.isSuccess()) {
                    Toast.makeText(requireContext(), R.string.notification_status_change_failed, Toast.LENGTH_SHORT).show();
                }
            });
        });
        binding.refresh.setOnRefreshListener(viewModel::load);
        AuthGate.require(this, this::observe);
    }

    /** An order's notification opens its Detail Transaksi; any other its own detail. */
    private void openLinkOrDetail(BuyerNotification item) {
        NavController nav = NavHostFragment.findNavController(this);
        String transactionId = MainRouter.transactionIdOf(item.link());
        Bundle args = new Bundle();
        if (transactionId != null) {
            args.putString("transactionId", transactionId);
            nav.navigate(R.id.transactionDetailFragment, args);
            return;
        }
        args.putString("notificationId", item.id);
        nav.navigate(R.id.globalNotificationDetailFragment, args);
    }

    private void observe() {
        viewModel.getNotifications().observe(getViewLifecycleOwner(), this::render);
        if (viewModel.getNotifications().getValue() == null) {
            viewModel.load();
        }
    }

    private void render(Resource<List<BuyerNotification>> res) {
        if (res == null) {
            return;
        }
        boolean loading = res.isLoading();
        binding.progress.setVisibility(loading && !binding.refresh.isRefreshing() ? View.VISIBLE : View.GONE);
        if (!loading) {
            binding.refresh.setRefreshing(false);
        }
        if (res.isSuccess()) {
            List<BuyerNotification> items = res.data;
            adapter.submitList(items);
            boolean empty = items == null || items.isEmpty();
            binding.empty.getRoot().setVisibility(empty ? View.VISIBLE : View.GONE);
            boolean anyUnread = false;
            if (items != null) {
                for (BuyerNotification n : items) {
                    anyUnread |= !n.isRead();
                }
            }
            binding.readAll.setVisibility(anyUnread ? View.VISIBLE : View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
