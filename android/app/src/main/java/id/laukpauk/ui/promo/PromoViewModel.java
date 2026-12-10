package id.laukpauk.ui.promo;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.promotion.BuyerPromotionItem;
import id.laukpauk.data.repository.PromoRepository;

/** State of the Promo screen: the items of the running product promotions and the search filter. */
public class PromoViewModel extends ViewModel {

    private final PromoRepository repository;

    private final MediatorLiveData<Resource<List<BuyerPromotionItem>>> state = new MediatorLiveData<>();
    private final MutableLiveData<String> query = new MutableLiveData<>("");
    private final MediatorLiveData<List<BuyerPromotionItem>> visible = new MediatorLiveData<>();
    private LiveData<Resource<List<BuyerPromotionItem>>> source;

    public PromoViewModel(PromoRepository repository) {
        this.repository = repository;
        visible.addSource(state, r -> filter());
        visible.addSource(query, q -> filter());
    }


    public LiveData<Resource<List<BuyerPromotionItem>>> getState() {
        return state;
    }

    /** The loaded promo products filtered by the search text (product name contains it). */
    public LiveData<List<BuyerPromotionItem>> getVisible() {
        return visible;
    }

    public String getQuery() {
        String q = query.getValue();
        return q == null ? "" : q;
    }

    public void search(String text) {
        query.setValue(text == null ? "" : text);
    }

    /** Loads once (first open); pull-to-refresh calls {@link #refresh()}. */
    public void loadIfNeeded() {
        if (source == null) {
            refresh();
        }
    }

    public void refresh() {
        if (source != null) {
            state.removeSource(source);
        }
        source = repository.getBuyerPromotionItem();
        state.addSource(source, state::setValue);
    }

    private void filter() {
        Resource<List<BuyerPromotionItem>> res = state.getValue();
        List<BuyerPromotionItem> all = res == null || res.data == null ? new ArrayList<BuyerPromotionItem>() : res.data;
        String q = getQuery().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            visible.setValue(all);
            return;
        }
        List<BuyerPromotionItem> out = new ArrayList<>();
        for (BuyerPromotionItem p : all) {
            String name = p.productName == null ? "" : p.productName;
            if (name.toLowerCase(Locale.ROOT).contains(q)) {
                out.add(p);
            }
        }
        visible.setValue(out);
    }
}
