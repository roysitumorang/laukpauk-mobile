package id.laukpauk.data.model.delivery

import id.laukpauk.util.Json

/**
 * One delivery schedule option: a delivery time of `GET buyer/delivery_plans/now`, built by [DeliveryPlans]. [raw] is
 * stored as the saved delivery schedule (SessionStore.KEY_SAVED_SCHEDULE); the expiry check reads its
 * [KEY_DELIVERY_TIME].
 */
class DeliverySchedule(@JvmField val raw: Map<String, Any?>) {

    @JvmField val code: String? = Json.strOrNull(raw, KEY_CODE)
    @JvmField val day: String = Json.str(raw, KEY_DAY)
    @JvmField val session: String = Json.str(raw, KEY_SESSION)
    @JvmField val timeRange: String = Json.str(raw, KEY_TIME_RANGE)
    @JvmField val isFull: Boolean = Json.bool(raw, KEY_IS_FULL)
    @JvmField val isOpened: Boolean = Json.bool(raw, KEY_IS_OPENED)

    /** Tappable only when neither full nor closed. */
    val isSelectable: Boolean
        get() = !isFull && isOpened

    /**
     * Identity used to mark the selected tile: the delivery time of a delivery plan option, otherwise "Besok Pagi"
     * style.
     */
    fun readable(): String = if (code != null && raw.containsKey(KEY_DELIVERY_TIME)) code else "$day $session"

    companion object {
        /** Key of the slot's start time (RFC 3339) in [raw] for the options of `GET buyer/delivery_plans/now`. */
        const val KEY_DELIVERY_TIME = "delivery_time"
        const val KEY_CODE = "code"
        const val KEY_DAY = "day"
        const val KEY_SESSION = "session"
        const val KEY_TIME_RANGE = "time_range"
        const val KEY_IS_FULL = "is_full"
        const val KEY_IS_OPENED = "is_opened"
        const val KEY_DELIVERY_PLAN_ID = "delivery_plan_id"
        const val KEY_DELIVERY_PLAN_NAME = "delivery_plan_name"

        /** The Indonesian field names of older versions. */
        private val OLD_FIELDS = mapOf(
            "kode" to KEY_CODE,
            "sessi" to KEY_SESSION,
            "rentangWaktu" to KEY_TIME_RANGE,
            "isFull" to KEY_IS_FULL,
            "isOpened" to KEY_IS_OPENED,
        )

        /**
         * A schedule saved by an older version, with its Indonesian field names ([OLD_FIELDS]; setOn is dropped),
         * renamed in place.
         */
        @JvmStatic
        fun renameOldFields(saved: MutableMap<String, Any?>): MutableMap<String, Any?> {
            for ((old, new) in OLD_FIELDS) {
                if (old in saved) {
                    val value = saved.remove(old)
                    if (saved[new] == null) {
                        saved[new] = value
                    }
                }
            }
            saved.remove("setOn")
            return saved
        }
    }
}
