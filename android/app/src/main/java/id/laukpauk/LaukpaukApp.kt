package id.laukpauk

import android.app.Application
import id.laukpauk.di.AppContainer
import id.laukpauk.push.startPush

/** Creates the dependency container once, before any screen, and starts the push notifications. */
open class LaukpaukApp : Application() {

    private lateinit var appContainer: AppContainer

    override fun onCreate() {
        super.onCreate()
        appContainer = createContainer()
        startPush(this, appContainer.pushRepository)
    }

    /** Tests replace it with one that has a backend in memory. */
    protected open fun createContainer() = AppContainer(this)

    /** The app's dependency container. Screens use [AppContainer.from]. */
    fun appContainer(): AppContainer = appContainer
}
