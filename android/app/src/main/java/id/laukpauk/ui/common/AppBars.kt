package id.laukpauk.ui.common

import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import id.laukpauk.databinding.ViewAppBarBinding

/** Sets up the shared top bar of the XML screens (`@layout/view_app_bar`): title and back arrow. */
object AppBars {

    @JvmStatic
    fun setup(fragment: Fragment, appBar: ViewAppBarBinding, title: CharSequence?) {
        appBar.toolbar.title = title
        appBar.toolbar.setNavigationOnClickListener { fragment.findNavController().navigateUp() }
    }
}
