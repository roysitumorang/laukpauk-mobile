package id.laukpauk.data.repository

import android.app.Application
import id.laukpauk.data.local.Prefs
import id.laukpauk.data.local.SessionStore
import id.laukpauk.data.remote.ApiClient
import id.laukpauk.util.AppExecutors

/**
 * The infrastructure every repository is built with. One instance, created by [id.laukpauk.di.AppContainer];
 * repositories receive it in their constructor (`class XxxRepository(deps: RepositoryDeps) : BaseRepository(deps)`),
 * which keeps AppContainer generated and lets features be added without editing a shared wiring file.
 */
class RepositoryDeps(
    @JvmField val application: Application,
    @JvmField val apiClient: ApiClient,
    @JvmField val session: SessionStore,
    @JvmField val prefs: Prefs,
    @JvmField val executors: AppExecutors,
)
