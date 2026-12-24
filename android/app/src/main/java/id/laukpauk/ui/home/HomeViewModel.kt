package id.laukpauk.ui.home;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.home.ProductCategory;
import id.laukpauk.data.model.home.Banner;
import id.laukpauk.data.model.home.Content;
import id.laukpauk.data.model.home.WalletInfo;
import id.laukpauk.data.repository.HomeRepository;

/** State of the home page besides the products: hero banners, wallet summary and konten blocks. */
public class HomeViewModel extends ViewModel {

    private final HomeRepository home;

    private final MediatorLiveData<Resource<List<Banner>>> banners = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<WalletInfo>> wallet = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<List<ContentSection>>> content = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> loggedIn = new MutableLiveData<>(false);

    private LiveData<Resource<List<Banner>>> bannerSource;
    private LiveData<Resource<WalletInfo>> walletSource;
    private LiveData<Resource<List<Content>>> contentSource;
    private boolean started;
    private int contentGeneration;

    private final int contentScreen;
    private final Integer itemLimit;

    public HomeViewModel(HomeRepository home) {
        this(home, HomeRepository.SCREEN_HOME, 8);
    }

    /** @param contentScreen the screen whose sections to show; @param itemLimit items per section (null = all) */
    public HomeViewModel(HomeRepository home, int contentScreen, Integer itemLimit) {
        this.home = home;
        this.contentScreen = contentScreen;
        this.itemLimit = itemLimit;
    }

    /** Loads only the konten blocks (the search screen). */
    public void startContent() {
        if (!started) {
            started = true;
            loadContent();
        }
    }

    @Nullable private LiveData<Resource<List<ProductCategory>>> categories;

    /** Every category, for the home screen's row (loaded once; a rotation keeps it). */
    public LiveData<Resource<List<ProductCategory>>> getCategories() {
        if (categories == null) {
            categories = home.getProductCategory();
        }
        return categories;
    }

    public LiveData<Resource<List<Banner>>> getBanners() {
        return banners;
    }


    /** Dompet / voucher / poin; only loaded while {@link #getLoggedIn()} is true. */
    public LiveData<Resource<WalletInfo>> getWallet() {
        return wallet;
    }

    public LiveData<Boolean> getLoggedIn() {
        return loggedIn;
    }

    public LiveData<Resource<List<ContentSection>>> getContent() {
        return content;
    }

    /** First open: loads everything once (a rotation keeps the loaded data). */
    public void start() {
        if (!started) {
            started = true;
            refresh();
        }
    }

    /** Pull-to-refresh. */
    public void refresh() {
        home.clearPriceCache();
        loadBanners();
        loadWallet();
        loadContent();
    }

    /** The user may have signed in or out meanwhile: reload the wallet when that changed. */
    public void checkLogin() {
        if (started && home.isLoggedIn() != Boolean.TRUE.equals(loggedIn.getValue())) {
            loadWallet();
        }
    }

    private void loadBanners() {
        if (bannerSource != null) {
            banners.removeSource(bannerSource);
        }
        bannerSource = home.getBanner();
        banners.addSource(bannerSource, banners::setValue);
    }


    private void loadWallet() {
        if (walletSource != null) {
            wallet.removeSource(walletSource);
            walletSource = null;
        }
        boolean login = home.isLoggedIn();
        loggedIn.setValue(login);
        if (login) {
            walletSource = home.getWallet();
            wallet.addSource(walletSource, wallet::setValue);
        }
    }

    private void loadContent() {
        final int mine = ++contentGeneration;
        if (contentSource != null) {
            content.removeSource(contentSource);
        }
        contentSource = home.getContents(contentScreen, itemLimit);
        final LiveData<Resource<List<Content>>> source = contentSource;
        content.addSource(source, res -> {
            if (mine != contentGeneration) {
                return;
            }
            if (res.isLoading()) {
                content.setValue(Resource.<List<ContentSection>>loading());
                return;
            }
            content.removeSource(source);
            List<ContentSection> sections = new ArrayList<>();
            if (res.isSuccess() && res.data != null) {
                for (Content k : res.data) {
                    sections.add(new ContentSection(k, k.items));
                }
            }
            content.setValue(Resource.success(sections));
        });
    }
}
