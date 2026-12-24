package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.data.remote.NotificationApi
import id.laukpauk.data.remote.UserApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/**
 * The buyer's notifications (`buyer/notifications`): the list, one notification (which marks it read), marking all
 * read, and the unread counter shown as the bell badge in the header, read from the profile's `unread_notifications`.
 */
class NotificationRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: NotificationApi = api(NotificationApi::class.java)
    private val userApi: UserApi = api(UserApi::class.java)
    private val unreadCount = MutableLiveData(0)

    /** The buyer's notifications, newest first: the page at [next], null for the first [PAGE_LIMIT]. */
    suspend fun getNotifications(next: String? = null): Resource<Paged<BuyerNotification>> =
        load({ if (next == null) api.notifications(PAGE_LIMIT) else api.notificationsPage(next) }) {
            Paged(it?.data?.rows.orEmpty().filterNotNull(), it?.data?.links?.next)
        }

    /** One notification, marked read by the backend; the badge is reloaded. SUCCESS with null data: not found. */
    suspend fun open(id: String?): Resource<BuyerNotification> {
        if (id.isNullOrEmpty()) {
            return Resource.error(null, 0)
        }
        return send({ api.notification(id) }) {
            refreshUnreadCount()
            it?.data
        }
    }

    /** Marks all notifications read; the badge is reloaded. The result is how many were marked. */
    suspend fun readAll(): Resource<Long> = send({ api.readAll() }) {
        refreshUnreadCount()
        it?.data?.read ?: 0L
    }

    /** The unread notifications (0 when signed out). Observed by the header's bell badge. */
    fun unreadCount(): LiveData<Int> = unreadCount

    /** Sets the badge from a push's `unread_notifications`; safe from any thread. */
    fun setUnreadCount(count: Int) {
        unreadCount.postValue(count.coerceAtLeast(0))
    }

    /** Reloads [unreadCount] from the profile (0 when signed out, without asking); safe from any thread. */
    fun refreshUnreadCount() {
        scope.launch {
            if (authToken().isEmpty()) {
                unreadCount.value = 0
                return@launch
            }
            val count = load({ userApi.me() }) { it?.data?.unreadNotifications ?: 0L }.data
            if (count != null) {
                unreadCount.value = count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            }
        }
    }

    companion object {
        /** Rows per page of the buyer's history lists. */
        const val PAGE_LIMIT = 25
    }
}
