package id.laukpauk.data.repository;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.gift.Gift;
import id.laukpauk.data.model.gift.GiftResponses;
import id.laukpauk.data.remote.GiftApi;

/** The gifts valid now ({@code GET buyer/gifts}), for the home page's gift alert. */
public class GiftRepository extends BaseRepository {

    private final GiftApi api;

    public GiftRepository(RepositoryDeps deps) {
        super(deps);
        this.api = api(GiftApi.class);
    }

    /** The gifts valid now; empty when signed out, while gifts are off, or when the request failed. */
    public void getGifts(ResultCallback<List<Gift>> callback) {
        String token = authToken();
        if (token == null || token.isEmpty()) {
            callback.onResult(Resource.success(new ArrayList<>()));
            return;
        }
        enqueue(api.buyerGifts(), (GiftResponses.Gifts body) -> body == null || body.data == null
                ? new ArrayList<Gift>() : body.data, r -> callback.onResult(r.isSuccess() ? r
                : Resource.success(new ArrayList<>())));
    }
}
