package id.laukpauk.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.data.Paged;
import id.laukpauk.data.Resource;

/**
 * A list loaded a page at a time: the first page as soon as it is made, the next one on {@link #loadMore()} (the
 * screen calls it when the buyer scrolls to the end). {@link #rows()} holds every row loaded so far.
 */
public final class PagedList<T> {

    /** Loads the first page ({@code next} null) or the page at {@code next} ({@code data.links.next}). */
    public interface PageLoader<T> {
        void load(@Nullable String next, BaseRepository.ResultCallback<Paged<T>> callback);
    }

    private final PageLoader<T> loader;
    private final MutableLiveData<Resource<List<T>>> rows = new MutableLiveData<>(Resource.loading());
    private final List<T> loaded = new ArrayList<>();
    @Nullable
    private String next;
    private boolean loading = true;

    public PagedList(PageLoader<T> loader) {
        this.loader = loader;
        loader.load(null, this::take);
    }

    public LiveData<Resource<List<T>>> rows() {
        return rows;
    }

    /** The next page, when there is one and none is loading. A failed page can be asked for again. */
    public void loadMore() {
        if (next == null || loading) {
            return;
        }
        loading = true;
        loader.load(next, this::take);
    }

    private void take(Resource<Paged<T>> r) {
        loading = false;
        if (!r.isSuccess() || r.data == null) {
            // a failed first page is the list's error; a failed later page keeps the rows already shown
            if (loaded.isEmpty()) {
                rows.setValue(Resource.error(r.message, r.code));
            }
            return;
        }
        loaded.addAll(r.data.items);
        next = r.data.items.isEmpty() ? null : r.data.next;
        rows.setValue(Resource.success(new ArrayList<>(loaded)));
    }
}
