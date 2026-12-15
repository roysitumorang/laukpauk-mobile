package id.laukpauk.ui.account;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.account.BuyerPoint;
import id.laukpauk.data.repository.PagedList;
import id.laukpauk.data.repository.UserRepository;

/** HistoriPoin: the points history ({@code GET buyer/points}) in tabs Semua / Referral / Belanja. */
public class PointsHistoryViewModel extends ViewModel {

    /** The tabs, in order: all, referral points, shopping points. */
    static final Integer[] TAB_TYPES = {null, BuyerPoint.TYPE_REFERRAL, BuyerPoint.TYPE_SHOPPING};

    private final UserRepository repository;
    private final MutableLiveData<Integer> tab = new MutableLiveData<>(0);
    private final MediatorLiveData<Resource<List<BuyerPoint>>> history = new MediatorLiveData<>();
    private PagedList<BuyerPoint> source;

    public PointsHistoryViewModel(UserRepository repository) {
        this.repository = repository;
    }

    public LiveData<Resource<List<BuyerPoint>>> getHistory() {
        return history;
    }

    public LiveData<Integer> getTab() {
        return tab;
    }

    public void selectTab(int value) {
        Integer current = tab.getValue();
        if (current == null || current != value) {
            tab.setValue(value);
            load();
        }
    }

    /** First open, a tab change and pull-to-refresh. */
    public void load() {
        if (source != null) {
            history.removeSource(source.rows());
        }
        Integer current = tab.getValue();
        source = repository.getPoints(TAB_TYPES[current == null ? 0 : current]);
        history.addSource(source.rows(), history::setValue);
    }

    /** The next page, when the buyer scrolls to the end of the list. */
    public void loadMore() {
        if (source != null) {
            source.loadMore();
        }
    }
}
