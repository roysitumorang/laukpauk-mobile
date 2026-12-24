package id.laukpauk.util

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Background and main-thread executors (the AppExecutors pattern from the Android architecture samples).
 * Network calls go through Retrofit's own dispatcher; use [diskIO] for other blocking work (preferences, files,
 * image processing) and [mainThread] to post results to the UI.
 */
class AppExecutors {

    private val diskIO: ExecutorService = Executors.newFixedThreadPool(2)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainThread = Executor { command -> mainHandler.post(command) }

    fun diskIO(): ExecutorService = diskIO

    fun mainThread(): Executor = mainThread
}
