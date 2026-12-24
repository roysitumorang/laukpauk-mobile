package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.data.remote.NotificationApi
import id.laukpauk.data.remote.UserApi

/**
 * The buyer's notifications (`buyer/notifications`): the list, one notification (which marks it read), marking all
 * read, and the unread counter shown as the bell badge in the header, read from the profile's `unread_notifications`.
 */
class NotificationRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: NotificationApi = api(NotificationApi::class.java)
    private val userApi: UserApi = api(UserApi::class.java)
    private val unreadCount = MutableLiveData(0)

    /** The buyer's notifications, newest first, [PAGE_LIMIT] at a time. */
    fun getNotifications(): PagedList<BuyerNotification> = PagedList { next, callback ->
        enqueue(
            if (next == null) api.notifications(PAGE_LIMIT) else api.notificationsPage(next),
            { Paged(it?.data?.rows.orEmpty().filterNotNull(), it?.data?.links?.next) },
            callback,
        )
    }

    /** One notification, marked read by the backend; the badge is reloaded. SUCCESS with null data: not found. */
    fun open(id: String?, callback: ResultCallback<BuyerNotification>) {
        if (id.isNullOrEmpty()) {
            callback.onResult(Resource.error(null, 0))
            return
        }
        enqueue(api.notification(id), { it?.data }) { r ->
            if (r.isSuccess) {
                refreshUnreadCount()
            }
            callback.onResult(r)
        }
    }

    /** One notification (marked read), as LiveData. */
    fun getNotification(id: String?): LiveData<Resource<BuyerNotification>> {
        val live = MutableLiveData<Resource<BuyerNotification>>(Resource.loading())
        open(id) { live.value = it }
        return live
    }

    /** Marks all notifications read; the badge is reloaded. The result is how many were marked. */
    fun readAll(callback: ResultCallback<Long>) {
        enqueue(api.readAll(), { it?.data?.read ?: 0L }) { r ->
            if (r.isSuccess) {
                refreshUnreadCount()
            }
            callback.onResult(r)
        }
    }

    /** The unread notifications (0 when signed out). Observed by the header's bell badge. */
    fun unreadCount(): LiveData<Int> = unreadCount

    /** Sets the badge from a push's `unread_notifications`; safe from any thread. */
    fun setUnreadCount(count: Int) {
        unreadCount.postValue(count.coerceAtLeast(0))
    }

    /** Reloads [unreadCount] from the profile's `unread_notifications`. Signed out: 0, no request. */
    fun refreshUnreadCount() {
        if (authToken().isEmpty()) {
            unreadCount.value = 0
            return
        }
        enqueue(userApi.me(), { it?.data?.unreadNotifications ?: 0L }) { r ->
            val count = r.data
            if (r.isSuccess && count != null) {
                unreadCount.value = count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            }
        }
    }

    companion object {
        /** Rows per page of the buyer's history lists. */
        const val PAGE_LIMIT = 25
    }
}
