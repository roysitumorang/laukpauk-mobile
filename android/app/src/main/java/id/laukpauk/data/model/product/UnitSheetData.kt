package id.laukpauk.data.model.product

/** What the "Pilihan Satuan" sheet needs before it is shown: the product of `GET buyer/products/:id`. */
class UnitSheetData {
    /** The product with its variants (units and prices); null when it could not be loaded. */
    @JvmField var product: BuyerProduct? = null
}
