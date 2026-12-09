package id.laukpauk.ui.account;

import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import id.laukpauk.R;

/** Navigation helpers of the account screens. */
final class AccountNav {
    private AccountNav() {}

    /** Login on top of home, with nothing else behind it: after a password change signed the buyer out. */
    static void toLogin(Fragment fragment) {
        NavController nav = NavHostFragment.findNavController(fragment);
        nav.navigate(R.id.homePageFragment, null,
                new NavOptions.Builder().setPopUpTo(nav.getGraph().getId(), true).build());
        nav.navigate(R.id.loginFragment);
    }

    /** Legacy pushAndRemoveUntil to the start screen: home with an empty back stack behind it. */
    static void toHome(Fragment fragment) {
        NavController nav = NavHostFragment.findNavController(fragment);
        nav.navigate(R.id.homePageFragment, null,
                new NavOptions.Builder().setPopUpTo(R.id.homePageFragment, true).build());
    }
}
