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
    val application: Application,
    val apiClient: ApiClient,
    val session: SessionStore,
    val prefs: Prefs,
    val executors: AppExecutors,
)
