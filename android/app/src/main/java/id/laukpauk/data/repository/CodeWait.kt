package id.laukpauk.data.repository

/** Where a poll for a code sent from the account's WhatsApp stands, with the flow's result once it came. */
class CodeWait<T> private constructor(
    val state: State,
    val value: T?,
    val message: String,
) {

    enum class State {
        /** not received yet: poll again */
        WAITING,

        /** received: [value] is the flow's result */
        DONE,

        /** expired or replaced by a newer code: ask for a new one */
        EXPIRED,

        /** refused for another reason, e.g. the account locked: [message] is the backend's */
        REFUSED,
    }

    companion object {
        fun <T> waiting(): CodeWait<T> = CodeWait(State.WAITING, null, "")

        fun <T> done(value: T?): CodeWait<T> = CodeWait(State.DONE, value, "")

        fun <T> expired(): CodeWait<T> = CodeWait(State.EXPIRED, null, "")

        fun <T> refused(message: String?): CodeWait<T> = CodeWait(State.REFUSED, null, message ?: "")
    }
}
