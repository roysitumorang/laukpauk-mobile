package id.laukpauk.ui.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.home.HomeProduct;
import id.laukpauk.data.repository.HomeRepository;

/**
 * The home page's blocks of the signed-in buyer: "Beli lagi" ({@code GET buyer/products/buy_again}), "Untuk Anda"
 * ({@code GET buyer/products/for_you}) and "Terakhir dilihat" ({@code GET buyer/products/recently_viewed}); all
 * empty when signed out. Reloaded when the
 * home page shows again (a product viewed or an order completed meanwhile) and on pull-to-refresh.
 */
public class HistoryViewModel extends ViewModel {

    private final HomeRepository home;
    private final MediatorLiveData<Resource<List<HomeProduct>>> buyAgain = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<List<HomeProduct>>> recentlyViewed = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<List<HomeProduct>>> forYou = new MediatorLiveData<>();
    private LiveData<Resource<List<HomeProduct>>> forYouSource;
    private LiveData<Resource<List<HomeProduct>>> buyAgainSource;
    private LiveData<Resource<List<HomeProduct>>> recentlyViewedSource;

    public HistoryViewModel(HomeRepository home) {
        this.home = home;
    }

    public LiveData<Resource<List<HomeProduct>>> getBuyAgain() {
        return buyAgain;
    }

    public LiveData<Resource<List<HomeProduct>>> getRecentlyViewed() {
        return recentlyViewed;
    }

    public LiveData<Resource<List<HomeProduct>>> getForYou() {
        return forYou;
    }

    public void reload() {
        if (buyAgainSource != null) {
            buyAgain.removeSource(buyAgainSource);
        }
        buyAgainSource = home.getBuyAgain();
        buyAgain.addSource(buyAgainSource, buyAgain::setValue);
        if (recentlyViewedSource != null) {
            recentlyViewed.removeSource(recentlyViewedSource);
        }
        recentlyViewedSource = home.getRecentlyViewed();
        recentlyViewed.addSource(recentlyViewedSource, recentlyViewed::setValue);
        if (forYouSource != null) {
            forYou.removeSource(forYouSource);
        }
        forYouSource = home.getForYou();
        forYou.addSource(forYouSource, forYou::setValue);
    }

    /** Forgets "Terakhir dilihat", then hides the block (or keeps it and reports the failure). */
    public void clearRecentlyViewed(Runnable onFailure) {
        home.clearRecentlyViewed(result -> {
            if (result.isSuccess()) {
                reload();
            } else {
                onFailure.run();
            }
        });
    }
}
