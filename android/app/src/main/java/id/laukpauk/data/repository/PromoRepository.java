package id.laukpauk.data.repository;

import androidx.lifecycle.LiveData;

import java.util.ArrayList;
import java.util.List;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.promotion.BuyerPromotion;
import id.laukpauk.data.model.promotion.BuyerPromotionItem;
import id.laukpauk.data.remote.PromoApi;

/** The Promo tab: the product promotions running now ({@code GET buyer/promotions}) and one of them. */
public class PromoRepository extends BaseRepository {

    private final PromoApi api;

    public PromoRepository(RepositoryDeps deps) {
        super(deps);
        this.api = api(PromoApi.class);
    }

    /** Every item of the running product promotions, for the Promo grid, each with its promotion's name. */
    public LiveData<Resource<List<BuyerPromotionItem>>> getPromotionItems() {
        return load(api.promotions(), body -> items(body == null ? null : body.data));
    }

    /** One product promotion with its items; SUCCESS with null data when it has ended or doesn't exist. */
    public LiveData<Resource<BuyerPromotion>> getPromotion(String id) {
        return load(api.promotion(id), body -> {
            BuyerPromotion promotion = body == null ? null : body.data;
            return promotion == null || promotion.promotionType != BuyerPromotion.TYPE_PRODUCT ? null : promotion;
        });
    }

    static List<BuyerPromotionItem> items(List<BuyerPromotion> promotions) {
        List<BuyerPromotionItem> all = new ArrayList<>();
        if (promotions == null) {
            return all;
        }
        for (BuyerPromotion promotion : promotions) {
            if (promotion == null || promotion.items == null) {
                continue;
            }
            for (BuyerPromotionItem item : promotion.items) {
                if (item != null) {
                    item.promotionName = promotion.name;
                    all.add(item);
                }
            }
        }
        return all;
    }
}
