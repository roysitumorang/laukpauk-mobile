package id.laukpauk.ui.common;

import androidx.fragment.app.Fragment;

import id.laukpauk.MainActivity;

/**
 * Colours the area behind the status bar for the current screen. MainActivity resets it to white on every
 * navigation, which suits the white top bars; a screen with another colour at the top calls {@link #tint}.
 */
public final class StatusBar {
    private StatusBar() {}

    public static void tint(Fragment fragment, int color) {
        if (fragment.getActivity() instanceof MainActivity) {
            ((MainActivity) fragment.getActivity()).setStatusBarColor(color);
        }
    }
}
