package id.laukpauk.data

/**
 * A value with its loading status, as exposed by repositories and ViewModels through LiveData
 * (the "Resource" pattern from Android's app-architecture guide).
 *
 * ```
 * viewModel.items.observe(viewLifecycleOwner) { res ->
 *     binding.progress.isVisible = res.isLoading
 *     if (res.isSuccess) adapter.submitList(res.data)
 *     if (res.isError) showError(res.message)
 * }
 * ```
 *
 * @property code HTTP status code for errors that came from the server (0 = network failure / not an HTTP error).
 */
class Resource<T> private constructor(
    @JvmField val status: Status,
    @JvmField val data: T?,
    @JvmField val message: String?,
    @JvmField val code: Int,
) {

    enum class Status { LOADING, SUCCESS, ERROR }

    val isLoading: Boolean
        get() = status == Status.LOADING

    val isSuccess: Boolean
        get() = status == Status.SUCCESS

    val isError: Boolean
        get() = status == Status.ERROR

    companion object {

        @JvmStatic
        @JvmOverloads
        fun <T> loading(previous: T? = null): Resource<T> = Resource(Status.LOADING, previous, null, 0)

        @JvmStatic
        fun <T> success(data: T?): Resource<T> = Resource(Status.SUCCESS, data, null, 200)

        @JvmStatic
        @JvmOverloads
        fun <T> error(message: String?, code: Int, data: T? = null): Resource<T> =
            Resource(Status.ERROR, data, message, code)
    }
}
