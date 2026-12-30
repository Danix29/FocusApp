package com.focuslock.app

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.focuslock.app.update.Updater
import com.focuslock.app.data.HistoryDb
import com.focuslock.app.data.Prefs
import com.focuslock.app.restrict.RestrictionManager

class FocusLockApp : Application() {

    lateinit var historyDb: HistoryDb

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        historyDb = HistoryDb(this)
        RestrictionManager.init(historyDb)
        Updater.schedulePeriodic(this)
        registerActivityLifecycleCallbacks(VisibilityTracker())
    }

    /** Installs a downloaded update once no activity is on screen. */
    private inner class VisibilityTracker : ActivityLifecycleCallbacks {
        private var started = 0

        override fun onActivityStarted(activity: Activity) {
            started++
            Updater.appVisible = true
        }

        override fun onActivityStopped(activity: Activity) {
            started--
            Updater.appVisible = started > 0
            if (started == 0 && !activity.isChangingConfigurations && Updater.status is Updater.Status.Ready) {
                Updater.scheduleInstall(this@FocusLockApp)
            }
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}
