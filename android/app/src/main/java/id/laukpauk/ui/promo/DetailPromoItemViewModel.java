package id.laukpauk.ui.promo;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.promotion.BuyerPromotion;
import id.laukpauk.data.repository.PromoRepository;

/** State of the promo detail: the product promotion ({@code GET buyer/promotions/:id}) with its items. */
public class DetailPromoItemViewModel extends ViewModel {

    private final PromoRepository repository;
    private final String promotionId;
    private final MediatorLiveData<Resource<BuyerPromotion>> detail = new MediatorLiveData<>();
    private LiveData<Resource<BuyerPromotion>> source;

    public DetailPromoItemViewModel(PromoRepository repository, String promotionId) {
        this.repository = repository;
        this.promotionId = promotionId;
    }

    public LiveData<Resource<BuyerPromotion>> getDetail() {
        return detail;
    }

    /** Loads the promotion (first open and pull-to-refresh). */
    public void load() {
        if (source != null) {
            detail.removeSource(source);
            source = null;
        }
        detail.setValue(Resource.<BuyerPromotion>loading());
        source = repository.getPromotion(promotionId);
        detail.addSource(source, detail::setValue);
    }
}
