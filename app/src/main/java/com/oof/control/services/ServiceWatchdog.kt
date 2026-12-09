package com.oof.control.services

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import com.oof.control.utils.PrefsManager

/**
 * Periodic job that starts the enabled services again if the system killed them. It survives reboots
 * (RECEIVE_BOOT_COMPLETED is held), so even a killed process comes back within the interval.
 */
class ServiceWatchdog : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        val prefs = PrefsManager(this)
        try {
            if (prefs.chargingServiceEnabled) SmartChargingService.start(this)
            if (prefs.batteryStatsEnabled) ChargingControlService.startStatsOnly(this)
            if (prefs.gameServiceEnabled) {
                startForegroundService(Intent(this, GameModeService::class.java).apply {
                    action = GameModeService.ACTION_START
                })
            }
        } catch (e: Exception) {
            Log.e(TAG, "Watchdog could not restart a service", e)
        }
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = true

    companion object {
        private const val TAG = "ServiceWatchdog"
        private const val JOB_ID = 4101
        private const val INTERVAL_MS = 15 * 60 * 1000L

        fun schedule(context: Context) {
            try {
                val js = context.getSystemService(JobScheduler::class.java)
                if (js.getPendingJob(JOB_ID) != null) return
                js.schedule(
                    JobInfo.Builder(JOB_ID, ComponentName(context, ServiceWatchdog::class.java))
                        .setPeriodic(INTERVAL_MS)
                        .setPersisted(true)
                        .build()
                )
            } catch (e: Exception) {
                Log.e(TAG, "Could not schedule the watchdog", e)
            }
        }
    }
}
