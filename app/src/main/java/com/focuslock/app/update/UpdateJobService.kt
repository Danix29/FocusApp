package com.focuslock.app.update

import android.app.job.JobParameters
import android.app.job.JobService
import kotlin.concurrent.thread

class UpdateJobService : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        thread(name = "update-job") {
            Updater.fetch(this)
            if (!Updater.appVisible) Updater.install(this)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = false
}
