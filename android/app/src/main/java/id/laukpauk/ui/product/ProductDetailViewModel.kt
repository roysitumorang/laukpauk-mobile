package id.laukpauk.ui.product;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import id.laukpauk.data.Resource;
import id.laukpauk.data.model.product.BuyerProduct;
import id.laukpauk.data.repository.ProductRepository;

/** State of ProductDetail: the product ({@code GET buyer/products/:id}), with "Produk Serupa" in it. */
public class ProductDetailViewModel extends ViewModel {

    private final ProductRepository repository;
    private final String productId;
    private final MediatorLiveData<Resource<BuyerProduct>> detail = new MediatorLiveData<>();
    private LiveData<Resource<BuyerProduct>> detailSource;

    public ProductDetailViewModel(ProductRepository repository, String productId) {
        this.repository = repository;
        this.productId = productId;
        load();
        // once per opening of the detail (not on reloads or rotation)
        repository.recordView(productId);
    }

    /** The variant "Beli" was tapped for while signed out; added to the cart once the login succeeds. */
    @Nullable public String pendingVariantId;
    /** True while a variant is being added to the cart ("Beli" disabled). */
    public boolean adding;

    public LiveData<Resource<BuyerProduct>> getDetail() {
        return detail;
    }

    public void load() {
        if (detailSource != null) {
            detail.removeSource(detailSource);
        }
        detailSource = repository.getBuyerProduct(productId);
        detail.addSource(detailSource, detail::setValue);
    }
}
