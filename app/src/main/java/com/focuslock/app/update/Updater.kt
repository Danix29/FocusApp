package com.focuslock.app.update

import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import com.focuslock.app.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/** Downloads newer releases and installs them over this app. */
object Updater {

    sealed interface Status {
        object UpToDate : Status
        data class Ready(val release: ReleaseInfo) : Status
    }

    const val TAG = "Updater"
    private const val PERIODIC_JOB = 1
    private const val INSTALL_JOB = 2
    private const val TIMEOUT_MS = 15_000

    @Volatile
    var status: Status = Status.UpToDate
        private set

    /** True while an activity is visible; installing then would close the app under the user. */
    @Volatile
    var appVisible = false

    fun schedulePeriodic(context: Context) {
        val scheduler = context.getSystemService(JobScheduler::class.java)
        if (scheduler.getPendingJob(PERIODIC_JOB) != null) return
        scheduler.schedule(
            job(context, PERIODIC_JOB)
                .setPeriodic(TimeUnit.HOURS.toMillis(12))
                .setPersisted(true)
                .build()
        )
    }

    /** Runs shortly after the user leaves the app. */
    fun scheduleInstall(context: Context) {
        context.getSystemService(JobScheduler::class.java)
            .schedule(job(context, INSTALL_JOB).setMinimumLatency(3_000).build())
    }

    private fun job(context: Context, id: Int) =
        JobInfo.Builder(id, ComponentName(context, UpdateJobService::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)

    /** Blocking. Checks for a newer release and leaves its APK verified on disk. */
    @Synchronized
    fun fetch(context: Context): Status {
        val directory = File(context.cacheDir, "updates")
        status = try {
            val client = UpdateClient(BuildConfig.UPDATE_URL, BuildConfig.DEBUG, ::openStream)
            val release = client.newerRelease(BuildConfig.VERSION_CODE)
            if (release == null) {
                directory.deleteRecursively()
                Status.UpToDate
            } else {
                val apk = apkFile(context, release)
                if (status != Status.Ready(release) || !apk.exists()) {
                    directory.mkdirs()
                    client.download(release, apk)
                }
                Status.Ready(release)
            }
        } catch (e: IOException) {
            Log.w(TAG, "Update check failed", e)
            status
        }
        return status
    }

    /** Blocking. Hands the downloaded APK to the system installer. */
    @Synchronized
    fun install(context: Context) {
        val release = (status as? Status.Ready)?.release ?: return
        if (!context.packageManager.canRequestPackageInstalls()) return
        val installer = context.packageManager.packageInstaller
        try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                val apk = apkFile(context, release)
                session.openWrite("base.apk", 0, apk.length()).use { output ->
                    apk.inputStream().use { it.copyTo(output) }
                    session.fsync(output)
                }
                val callback = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    Intent(context, InstallReceiver::class.java),
                    // The installer adds the result extras, so the intent must be mutable.
                    PendingIntent.FLAG_UPDATE_CURRENT or
                        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
                )
                session.commit(callback.intentSender)
            }
        } catch (e: IOException) {
            Log.w(TAG, "Could not install ${release.versionName}", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Install of ${release.versionName} not allowed", e)
        }
    }

    private fun apkFile(context: Context, release: ReleaseInfo) =
        File(context.cacheDir, "updates/${release.versionCode}.apk")

    private fun openStream(url: String) = (URL(url).openConnection() as HttpURLConnection).run {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        useCaches = false
        if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP $responseCode for $url")
        inputStream
    }
}
