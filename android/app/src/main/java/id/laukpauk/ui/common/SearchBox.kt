package id.laukpauk.ui.common

import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import id.laukpauk.databinding.ViewSearchBoxBinding

/**
 * Binds `layout/view_search_box.xml` (include it with an id, e.g. `binding.search`): the IME search action and the
 * search button call `onSearch`; the clear button (visible while there is text) empties the field and calls `onClear`.
 * [SearchField] is its Compose version.
 */
object SearchBox {

    fun interface OnSearch {
        fun onSearch(query: String)
    }

    @JvmStatic
    fun bind(
        b: ViewSearchBoxBinding,
        hint: CharSequence?,
        initialText: String?,
        onSearch: OnSearch,
        onClear: Runnable?,
    ) {
        if (hint != null) {
            b.field.hint = hint
        }
        b.field.doAfterTextChanged { b.clearButton.isVisible = !it.isNullOrEmpty() }
        setText(b, initialText)
        b.field.setOnEditorActionListener { _, _, _ ->
            onSearch.onSearch(b.field.text.toString())
            true
        }
        b.searchButton.setOnClickListener { onSearch.onSearch(b.field.text.toString()) }
        b.clearButton.setOnClickListener {
            setText(b, "")
            onClear?.run()
        }
    }

    @JvmStatic
    fun setText(b: ViewSearchBoxBinding, text: String?) {
        b.field.setText(text.orEmpty())
        b.field.setSelection(text.orEmpty().length)
    }
}
