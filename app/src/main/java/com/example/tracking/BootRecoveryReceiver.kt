package com.example.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.database.SmartGpsDatabase
import com.example.notification.TrackingNotificationManager
import com.example.tracking.ActiveTrackingState
import com.example.settings.SettingsRepository
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Permitted post-reboot / package-update check:
 * marks interrupted sessions cleanly and displays a recovery notification
 * without violating Android background Foreground Service launch restrictions.
 */
class BootRecoveryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Never leave the previous process's "active" widget snapshot after reboot/update.
                WidgetUpdater.refreshWidgets(context, ActiveTrackingState())
                val db = SmartGpsDatabase.getInstance(context)
                val journeyDao = db.journeyDao()
                val unfinished = journeyDao.getLatestUnfinishedJourney()
                if (unfinished != null) {
                    journeyDao.markActiveJourneysInterrupted()
                    val settings = SettingsRepository(context).preferencesFlow.first()
                    TrackingNotificationManager(context).showRecoveryNotification(settings.language)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
