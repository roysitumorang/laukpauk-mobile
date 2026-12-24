package id.laukpauk.ui.startup;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;


import java.util.Map;

import id.laukpauk.MainActivity;
import id.laukpauk.R;
import id.laukpauk.ui.checkout.OrderSuccessFragment;
import id.laukpauk.ui.promo.DetailPromoItemFragment;
import id.laukpauk.util.Json;

/**
 * Named routes (banner sections, deep links) and notification links on top of the navigation graph.
 *
 * {@link #handle} understands the {@code link} of the backend's notifications (see push/PushNotifications) and deep
 * links (https://lp.me/&lt;route&gt;?id=...).
 */
public final class MainRouter {
    private MainRouter() {}

    /** The backend's app-neutral link of a notification: a resource path such as {@code /transactions/<id>}. */
    public static final String EXTRA_LINK = "link";
    /** The argument of a route: the ID of what it opens. */
    public static final String ARG_ID = "id";
    /** The wallet route's tab: {@link #WALLET_TYPE_DISCOUNT} opens the transaction discounts. */
    public static final String ARG_WALLET_TYPE = "type";
    public static final String WALLET_TYPE_DISCOUNT = "discount";

    /** The transaction ID of a {@code /transactions/<id>} link; null for any other link. */
    @Nullable
    public static String transactionIdOf(@Nullable String link) {
        if (link == null || !link.startsWith("/transactions/")) {
            return null;
        }
        String id = link.substring("/transactions/".length());
        return id.isEmpty() || id.contains("/") ? null : id;
    }

    /**
     * Deep links (VIEW intents) and notification taps that opened MainActivity: a notification's {@code link} first,
     * then a deep link's path and query. Each intent is handled once.
     */
    public static void handle(MainActivity activity, NavController nav, Intent intent) {
        if (activity == null || nav == null || intent == null) {
            return;
        }
        String link = intent.getStringExtra(EXTRA_LINK);
        if (link != null) {
            intent.removeExtra(EXTRA_LINK);
            String transactionId = transactionIdOf(link);
            if (transactionId != null) {
                leaveSplash(nav);
                Bundle b = new Bundle();
                b.putString("transactionId", transactionId);
                nav.navigate(R.id.transactionDetailFragment, b);
            }
            return;
        }

        Uri data = intent.getData();
        if (Intent.ACTION_VIEW.equals(intent.getAction()) && data != null) {
            String path = data.getPath();
            intent.setData(null);
            if (path == null || path.isEmpty() || path.equals("/")) {
                return;
            }
            Map<String, Object> args = Json.newObject();
            for (String name : data.getQueryParameterNames()) {
                String value = data.getQueryParameter(name);
                if (value != null) {
                    args.put(name, value);
                }
            }
            leaveSplash(nav);
            route(nav, path, args);
        }
    }

    /**
     * Navigates to a named route with JSON-text, Map or null arguments ({@link #ARG_ID}: the ID of what it opens):
     * the backend's link names ({@code /products}, {@code /recipes}, {@code /promotions}, {@code /vouchers}) and
     * {@code /transactions}, {@code /order_success}, {@code /wallet}, {@code /points}.
     */
    public static void route(NavController nav, String routeName, Object arguments) {
        if (nav == null) {
            return;
        }
        Map<String, Object> a = toObject(arguments);
        String id = Json.strOrNull(a, ARG_ID);
        String name = routeName == null ? "" : routeName;
        Bundle b = new Bundle();

        switch (name) {
            case "/wallet":
                putIfPresent(b, "walletType", Json.strOrNull(a, ARG_WALLET_TYPE));
                nav.navigate(R.id.walletHistoryFragment, b);
                break;

            case "/transactions":
                if (id != null) {
                    b.putString("transactionId", id);
                    nav.navigate(R.id.transactionDetailFragment, b);
                } else {
                    nav.navigate(R.id.myOrdersFragment);
                }
                break;

            case "/vouchers":
                if (id != null) {
                    b.putString("voucherId", id);
                    nav.navigate(R.id.detailVoucherFragment, b);
                } else {
                    nav.navigate(R.id.voucherFragment);
                }
                break;

            case "/products":
                if (id != null) {
                    b.putString("productId", id);
                    nav.navigate(R.id.productDetailFragment, b);
                }
                break;

            case "/points":
                nav.navigate(R.id.pointsHistoryFragment);
                break;

            case "/promotions":
                b.putString(DetailPromoItemFragment.ARG_PROMOTION_ID, id == null ? "" : id);
                nav.navigate(R.id.detailPromoItemFragment, b);
                break;

            case "/recipes":
                if (id != null) {
                    b.putString("recipeId", id);
                    nav.navigate(R.id.recipeDetailFragment, b);
                }
                break;

            case "/order_success": {
                // only the transaction id is known here
                b.putString(OrderSuccessFragment.ARG_TRANSACTION, Json.toJson(Json.of("id", id == null ? "" : id)));
                b.putBoolean("removeTransactionSession", true);
                nav.navigate(R.id.orderSuccessFragment, b);
                break;
            }

            default:
                // "/" and unknown names: the app's start
                goHome(nav);
                break;
        }
    }

    /** Back to the home screen (kept in the stack), or the start destination's replacement when it is not there. */
    public static void goHome(NavController nav) {
        NavDestination current = nav.getCurrentDestination();
        if (current != null && current.getId() == R.id.splashScreenFragment) {
            return; // the splash decides by itself
        }
        if (!nav.popBackStack(R.id.homePageFragment, false)) {
            nav.navigate(R.id.homePageFragment, null,
                    new NavOptions.Builder().setPopUpTo(R.id.splashScreenFragment, true).build());
        }
    }

    /** Opened from outside while the splash is showing: put the home screen under the target instead. */
    private static void leaveSplash(NavController nav) {
        NavDestination current = nav.getCurrentDestination();
        if (current != null && current.getId() == R.id.splashScreenFragment) {
            nav.navigate(R.id.homePageFragment, null,
                    new NavOptions.Builder().setPopUpTo(R.id.splashScreenFragment, true).build());
        }
    }

    private static void putIfPresent(Bundle b, String key, @Nullable String value) {
        if (value != null) {
            b.putString(key, value);
        }
    }

    /** Normalizes the supported argument kinds to a Map<String, Object> (never null). */
    private static Map<String, Object> toObject(Object arguments) {
        if (arguments instanceof String) {
            String s = ((String) arguments).trim();
            return s.isEmpty() ? Json.newObject() : Json.parseObject(s);
        }
        if (arguments instanceof Map) {
            // JSON trees and plain Java maps alike: keys as text, values kept (Json accessors coerce them)
            Map<String, Object> o = Json.newObject();
            for (Map.Entry<?, ?> e : ((Map<?, ?>) arguments).entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    o.put(String.valueOf(e.getKey()), e.getValue());
                }
            }
            return o;
        }
        return Json.newObject();
    }
}
