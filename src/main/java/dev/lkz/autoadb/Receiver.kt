package dev.lkz.autoadb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlin.concurrent.thread

/** Works right away instead of through a job: jobs can be held back for heat or app standby. */
class Receiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        thread {
            AdbJob.schedule(context, if (AdbJob.enable(context)) AdbJob.WATCH else AdbJob.NOW)
            pending.finish()
        }
    }
}
