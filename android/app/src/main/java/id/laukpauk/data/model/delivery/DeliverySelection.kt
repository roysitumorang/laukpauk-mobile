package id.laukpauk.data.model.delivery

/**
 * The buyer's chosen delivery address + delivery schedule, as saved on the device by
 * [id.laukpauk.data.repository.DeliveryRepository]. Immutable. [NOT_SET] when the buyer has not chosen one yet.
 *
 * @property isSet True once both the address and the schedule are chosen.
 * @property deliveryScheduleCode Server code of the chosen delivery schedule (sent as `deliveryScheduleCode`).
 * @property dayDelivery The schedule's day label (sent as `dayDelivery`).
 */
class DeliverySelection(
    @JvmField val isSet: Boolean,
    @JvmField val latitude: String?,
    @JvmField val longitude: String?,
    @JvmField val address: String?,
    @JvmField val deliveryScheduleCode: String?,
    @JvmField val dayDelivery: String?,
) {
    companion object {
        @JvmField
        val NOT_SET = DeliverySelection(false, null, null, null, null, null)
    }
}
