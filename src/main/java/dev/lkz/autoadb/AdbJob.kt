package dev.lkz.autoadb

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.provider.Settings
import android.util.Log
import kotlin.concurrent.thread

class AdbJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread {
            jobFinished(params, !enable(this))
            schedule(this, WATCH)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = false

    companion object {
        const val ADB_WIFI = "adb_wifi_enabled"
        const val NOW = 1
        const val WATCH = 2

        /** Turns wireless debugging on and opens [Adb.PORT]; false if the port couldn't be opened. Blocks for up to ~25 s. */
        fun enable(context: Context): Boolean {
            if (Settings.Global.getInt(context.contentResolver, ADB_WIFI, 0) != 1) {
                runCatching { Settings.Global.putInt(context.contentResolver, ADB_WIFI, 1) }
            }
            return Adb.portOpen() || runCatching { Adb.fixPort(context) }
                .onFailure { Log.w("auto-adb", "Could not switch adbd to port ${Adb.PORT}", it) }
                .isSuccess
        }

        /** Both jobs wait for Wi-Fi; [WATCH] also waits for the setting to change (Android flips it to 0 when Wi-Fi drops). */
        fun schedule(context: Context, id: Int) {
            val wifi = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()
            val job = JobInfo.Builder(id, ComponentName(context, AdbJob::class.java))
                .setRequiredNetwork(wifi)
            if (id == WATCH) {
                job.addTriggerContentUri(
                    JobInfo.TriggerContentUri(Settings.Global.getUriFor(ADB_WIFI), 0),
                )
            }
            context.getSystemService(JobScheduler::class.java).schedule(job.build())
        }
    }
}
