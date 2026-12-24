# Laukpauk — native Android (Java)

The Laukpauk buyer app. Package name `id.laukpauk`, so it ships as an update to the existing Play listing; users of
the app's first version stay signed in (`data/local/Prefs` moves that version's stored values into the app's own
file at the first start).

## Build

Requirements: JDK 17, Android SDK platform 37 and build-tools 36.0.0.

```bash
cp laukpauk.properties.example laukpauk.properties   # fill in the backend URL and keys (git-ignored)
./gradlew assembleDebug                             # app/build/outputs/apk/debug/
./gradlew lintDebug
```

`.github/workflows/android.yml` builds and lints every push to `dev`/`main` and every pull request that touches
`android/`. CI runs without `laukpauk.properties`, so placeholder values are compiled in: it proves the
code builds, not that it talks to production.

Release signing reads `key.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`; git-ignored).
Prefer Play App Signing with a fresh upload key: the old `laukpauk.keystore` was committed to this repository and is still in its git history, so treat it as exposed.

## Configuration (`laukpauk.properties`)

| Key | What it is |
| --- | --- |
| `API_BASE_URL` | the backend API, including `/v1`; its scheme and host are the backend's site (e.g. invoices) |
| `MAPS_API_KEY` | Maps SDK for Android key of the location screen's map (an older key is in git history — rotate it) |
| `FIREBASE_APP_ID`, `FIREBASE_API_KEY`, `FIREBASE_PROJECT_ID`, `FIREBASE_SENDER_ID`, `FCM_BROADCAST_TOPIC` | push notifications (FCM, see below) |
| `ENVIRONMENT` | the build's environment (one Firebase project or app per environment) |

## Android 16 (API 36) compatibility

| Android 15/16 change | How the app handles it |
| --- | --- |
| Edge-to-edge enforced; opt-out ignored for targetSdk 36+ | `MainActivity` (the only Activity) applies status-bar, navigation-bar, cutout and keyboard insets once and paints a status-bar scrim (`setStatusBarColor`, green under headers via `ui/common/StatusBar`) |
| Predictive back on by default; `onBackPressed()` and `KEYCODE_BACK` no longer delivered | `enableOnBackInvokedCallback="true"`; back is handled by the Navigation component, and screens that intercept back register an `OnBackPressedCallback` with their view lifecycle |
| Orientation/resizability ignored on screens ≥ 600 dp | XML layouts use match_parent/weights, never fixed screen widths; Fragments + ViewModels keep state across configuration changes |
| `scheduleAtFixedRate` / JobScheduler quota changes | No Timer, IntentService or JobService: the delivery-schedule expiry check is a main-thread Handler loop that runs only while `MainActivity` is resumed (`ui/startup/AppStartup`) |
| Photo access / partial media access | `ActivityResultContracts.PickVisualMedia` and `TakePicture` through `FileProvider` (`ui/common/ImagePicker`); no storage or media permissions |
| `POST_NOTIFICATIONS` (13+) | Requested once at runtime on API 33+ |
| 16 KB memory pages | AGP 9.5 packages native libraries uncompressed and 16 KB-aligned; CI runs `zipalign -c -P 16` on the APK |
| Play target-API deadline (Aug 31, 2026: new apps and updates must target API 36) | `targetSdk 37`, `compileSdk 37` |

Toolchain: Android Gradle Plugin 9.5.3, Gradle 9.9.4, Kotlin 2.4.21, Jetpack Compose BOM 2026.09.00, KSP 2.3.16, JDK 17, minSdk 24.

## Architecture

A standard single-Activity Android app, moving from Java to Kotlin (data layer done, screens next), following Google's "Guide to app architecture":

```
UI layer       ui/<feature>/XxxFragment  ── observes ──▶  XxxViewModel (LiveData<Resource<T>>)
                     │ ViewBinding (res/layout/*.xml)            │
                     │ NavController (res/navigation/nav_graph)  ▼
Data layer                                              data/repository/XxxRepository
                                                          │ Retrofit API (data/remote/XxxApi)
                                                          │ DTOs (data/model/<feature>)
                                                          └ SessionStore / Prefs (data/local)
```

| Package | Contents |
| --- | --- |
| `MainActivity` | the only Activity: NavHostFragment, bottom navigation, insets, deep links (`ui/startup/MainRouter`) |
| `ui/<feature>` | Fragments, their ViewModels, RecyclerView `ListAdapter`s and small custom views — one package per feature (auth, home, search, product, cart, checkout, orders, account, …) |
| `ui/common` | shared UI: `HeaderView` (buyer header with cart/notification badges), `AppBars`, `Messages`, `SearchBox`, `ImagePicker`, `PhoneNumberHint` (offers the SIM phone number on the login, register and forgot-password screens via the Phone Number Hint API), `AuthGate` (sign-in gating), `NavResults` (results to the previous screen), `Images` (Glide) |
| `ui/delivery`, `ui/product/ProductActions` | cross-feature flows: choosing the delivery address + schedule, the "Beli" unit sheet + add to cart |
| `data/repository` | one repository per domain (`CartRepository`, `DeliveryRepository`, `ProductRepository`, …). UI-free; network through Retrofit `enqueue`, results as `Resource<T>` (`LOADING` / `SUCCESS` / `ERROR`) |
| `data/remote` | Retrofit interfaces, `ApiClient` (OkHttp + Moshi; JSON bodies, and the `X-Version-Code`, `X-Request-Id` and `Authorization: Bearer` headers on every backend request), `LenientJsonAdapterFactory` (the backend sends `"1"`/`1`/`true`, `""`/`false` for missing objects) |
| `data/model/<feature>` | typed JSON DTOs: public fields named like the JSON keys, `@Json(name = …)` where they differ. Genuinely dynamic payloads are untyped trees (`Map<String, Object>` / `List<Object>`, read with `util/Json`; whole numbers are `Long`, see `util/JsonTreeAdapter`). A DTO needs `@JsonClass(generateAdapter = true)` and nullable strings, objects and lists; `KotlinDtoTest` shows the pattern |
| `data/local` | `Prefs` (the stored values; moves the first version's values over once, so its users stay signed in) and `SessionStore` |
| `di` | `AppContainer` (generated) and `ViewModelFactory` |
| `util` | stateless helpers and constants (`Json`, `Currency`, `ServerPath`, …) |

### Navigation

Every screen is a destination in `res/navigation/nav_graph.xml`. Arguments are primitives; structured data is
passed as JSON text and parsed with the app's Moshi (`apiClient.fromJson` / `toJson`). Screens that need a signed-in user call
`AuthGate.require(this, this::load)`; `LoginFragment` reports back through the previous back-stack entry's
`SavedStateHandle` (conditional navigation). Screens return results the same way (`NavResults`). Named server
routes (push notifications, konten banners) go through `MainRouter.route(navController, "/produk", args)`.

### Dependency injection

Manual constructor injection, no DI library. Each repository takes `RepositoryDeps` (Retrofit, session,
prefs, executors) and may take other repositories (`CartRepository(deps, delivery)`).
`di/AppContainer` creates every repository once, in dependency order, and lives in `LaukpaukApp`. It is
**generated** by `tools/gen_container.py` from the classes in `data/repository`:

```bash
python3 tools/gen_container.py   # after adding/removing a repository or changing its constructor
```

CI fails when the committed `AppContainer` is out of date. Fragments reach the container once and hand the
repositories to their ViewModel:

```kotlin
val c = AppContainer.from(requireContext())
viewModel = ViewModelProvider(this, ViewModelFactory.of { NotificationViewModel(c.notificationRepository) })
    .get(NotificationViewModel::class.java)
```

`ui/notification` is the reference implementation of a feature in Compose: `NotificationViewModel` exposes one
`StateFlow` of `NotificationUiState` and one-time events, `NotificationScreen` draws a state and has previews, and
`NotificationFragment` connects them and navigates.

### Compose

Screens are moving from XML layouts to Jetpack Compose, one feature at a time:

- `ui/theme/Theme.kt` has the design system: `LaukpaukTheme` (Material 3) with the colours of `colors_design.xml`, the
  text styles of `styles_design.xml` and the button and card corners.
- `ui/common` has the shared parts: `BuyerHeader`, `TopBar`, `SearchField`, `EmptyState`, `Loading`, `PrimaryButton`,
  `SecondaryButton`, `NetworkImage` and `AssetImage` (Coil; the XML screens use Glide).
- A converted screen's Fragment only returns `composeScreen { ... }` from `onCreateView` and handles navigation.
- Tests run on the JVM with Robolectric, in `testDebugUnitTest`: composables (`CommonComposablesTest`) and the whole app
  without a backend (`MainActivityTest` opens every screen, signed out and signed in). Extend `ScreenTest` to test a
  screen in the running app with canned answers; it works for XML and Compose screens alike.

### Resources

Layouts `fragment_<screen>`, `item_<feature>_*`, `view_<feature>_*`, `sheet_<feature>_*`, `dialog_<feature>_*`;
strings in `values/strings_<feature>.xml`; Poppins (`res/font`) is the theme font; bitmap artwork stays in
`assets/img` (loaded with `Images.asset`).

## Push notifications (Firebase Cloud Messaging)

Firebase is initialised in code from the `FIREBASE_*` values in `laukpauk.properties` (copy them from the Firebase
console or from `google-services.json`: `mobilesdk_app_id`, `api_key[0].current_key`, `project_id`,
`project_number`), so no Firebase file is committed and the Google Services Gradle plugin is not used. Without
these values the app builds and runs, just without push notifications. Use one Firebase project (or app) per
`ENVIRONMENT`.

How the backend reaches a device:

| Notification | Target | App side |
| --- | --- | --- |
| Broadcast "Info" | FCM topic `FCM_BROADCAST_TOPIC` (default `info`) | every install registers with FCM and subscribes at start |
| Personal | the user's Firebase Installation IDs (FIDs) | FID sent on sign-in, app start and every `onRegistered`; removed on sign-out |

FCM registers devices by Firebase Installation ID (`firebase_messaging_installation_id_enabled` in the manifest,
`FirebaseMessaging.register()` at start, `PushMessagingService.onRegistered`), so there is no FCM token.

**Backend endpoint the app calls:**

```
POST   buyer/notification_targets        json: {"fid": "..."}   -> {"data": {"id": "...", "user_id": "...", "fid": "...", ...}}
DELETE buyer/notification_targets/{fid}                        -> 204
```

The app sends the FID from `FirebaseInstallations.getId()` on sign-in and app start, and every FID that
`onRegistered` reports. The backend keeps one target per FID and moves it to the buyer who sent it last (shared
device). On sign-out the app removes its FID with `DELETE buyer/notification_targets/{fid}`, then deletes the JWT with `DELETE buyer/users/sign_out`; if that fails it
deletes the FID on the device (`FirebaseInstallations.delete()`) so notifications to it no longer arrive. The server
should drop FIDs that FCM reports as `UNREGISTERED`.

**Message format** (FCM HTTP v1). Send a `notification` (title/body/image, shown by the system while the app is in
the background) plus `data`, all strings:

```jsonc
{
  "message": {
    "fid": "<firebase installation id>",   // or "topic": "info"
    "notification": { "title": "Pesanan dikirim", "body": "Pesanan #123 sedang diantar", "image": "https://…" },
    "data": { "link": "/transactions/123", "unread_notifications": "2" },
    "android": { "notification": { "channel_id": "laukpauk_default" } }
  }
}
```

`data` keys: `link` (the backend's resource path; `/transactions/<id>` opens that order), `unread_notifications`
(sets the bell badge) and `type` (`badge`: a data-only push that only sets the badge, e.g. a notification read on
another device). Data-only messages are also shown, using `data.title`, `data.body` and `data.image`. Tapping a
notification opens `MainActivity` with the data as extras and `MainRouter.handle` routes it.

## Libraries

| Need | Library |
| --- | --- |
| HTTP | Retrofit 3 + OkHttp 5 + Moshi (`data/remote`) |
| State | ViewModel + LiveData, shared state in repositories (`cartCount()`, `selection()`, `unreadCount()`) |
| Stored values | `SharedPreferences` (`data/local/Prefs`) |
| Location and map | Play services Fused Location, Maps SDK `MapView` |
| Push notifications | Firebase Cloud Messaging (`push/`, `data/repository/PushRepository`) |
| App links | Android App Links (`lp.me`). Firebase Dynamic Links shut down on Aug 25, 2025; `lp2021.page.link` links return 404 |
| Photos | Photo picker / camera (`ui/common/ImagePicker`) |
| Carousels | `ViewPager2` / RecyclerView |
| Opening links, calls, sharing | `ACTION_VIEW` / `ACTION_DIAL` / `ACTION_SEND` |

## Not verified yet

CI compiles, lints and unit-tests the app; it is not run against the production backend there. Before a release,
run the buyer flows on staging, every payment method included.
