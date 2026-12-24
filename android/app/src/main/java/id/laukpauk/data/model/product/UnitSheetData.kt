package id.laukpauk.data.model.product;

import androidx.annotation.Nullable;

/** What the "Pilihan Satuan" sheet needs before it is shown: the product of {@code GET buyer/products/:id}. */
public class UnitSheetData {
    /** The product with its variants (units and prices); null when it could not be loaded. */
    @Nullable public BuyerProduct product;
}
