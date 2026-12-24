package id.laukpauk.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.notification.BuyerNotification
import id.laukpauk.data.repository.NotificationRepository
import id.laukpauk.data.repository.PagedList
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the Notifikasi screen shows. [items] is null until the first page came. */
data class NotificationUiState(
    val items: List<BuyerNotification>? = null,
    val isLoading: Boolean = true,
    /** Loading because the buyer pulled the list down, which shows its own spinner. */
    val isRefreshing: Boolean = false,
    val isMarkingAllRead: Boolean = false,
) {
    val hasUnread: Boolean
        get() = items.orEmpty().any { !it.isRead }
}

/** Something the screen does once; kept until the screen is visible, and not repeated after rotation. */
sealed interface NotificationEvent {
    data class Open(val notification: BuyerNotification) : NotificationEvent
    data object StatusChangeFailed : NotificationEvent
}

/** State of the Notifikasi screen: the buyer's notifications. Survives rotation. */
class NotificationViewModel(private val repository: NotificationRepository) : ViewModel() {

    private val _state = MutableStateFlow(NotificationUiState())
    val state: StateFlow<NotificationUiState> = _state.asStateFlow()

    private val _events = Channel<NotificationEvent>(Channel.BUFFERED)
    val events: Flow<NotificationEvent> = _events.receiveAsFlow()

    private var source: PagedList<BuyerNotification>? = null
    private var rows: Job? = null

    /** Loads the list the first time the screen is shown (to a signed-in user). */
    fun start() {
        if (source == null) {
            load()
        }
    }

    /** Pull-to-refresh. */
    fun refresh() {
        _state.update { it.copy(isRefreshing = true) }
        load()
    }

    /** Loads the list and the unread counter. The rows already shown stay until the new ones come. */
    private fun load() {
        repository.refreshUnreadCount()
        rows?.cancel()
        val source = repository.getNotifications().also { source = it }
        rows = viewModelScope.launch {
            source.rows().asFlow().collect { rows ->
                _state.update {
                    it.copy(
                        items = if (rows.isSuccess) rows.data.orEmpty() else it.items,
                        isLoading = rows.isLoading,
                        isRefreshing = it.isRefreshing && rows.isLoading,
                    )
                }
            }
        }
    }

    /**
     * Tapping a notification: an unread one is opened on the backend first (which marks it read), then the list and
     * the badge are reloaded. The screen then opens its link or its detail.
     */
    fun open(notification: BuyerNotification) {
        if (notification.isRead) {
            _events.trySend(NotificationEvent.Open(notification))
            return
        }
        repository.open(notification.id) { result ->
            if (result.isSuccess) {
                load()
                _events.trySend(NotificationEvent.Open(notification))
            } else {
                _events.trySend(NotificationEvent.StatusChangeFailed)
            }
        }
    }

    /** "Tandai semua dibaca": marks all read, then reloads the list and the badge. */
    fun readAll() {
        _state.update { it.copy(isMarkingAllRead = true) }
        repository.readAll { result ->
            _state.update { it.copy(isMarkingAllRead = false) }
            if (result.isSuccess) {
                load()
            } else {
                _events.trySend(NotificationEvent.StatusChangeFailed)
            }
        }
    }

    /** The next page, when the buyer scrolls to the end of the list. */
    fun loadMore() {
        source?.loadMore()
    }
}
