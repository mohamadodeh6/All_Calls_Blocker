package com.example.myapplication

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.RemoteViews

class CallBlockerWidgetProvider : AppWidgetProvider() {

    companion object {
        private const val TAG = "CallBlockerWidget"

        const val ACTION_TOGGLE_SERVICE = "com.example.myapplication.WIDGET_TOGGLE_SERVICE"
        const val ACTION_TOGGLE_BLOCK_ALL = "com.example.myapplication. WIDGET_TOGGLE_BLOCK_ALL"
        const val ACTION_TOGGLE_BLOCK_UNKNOWN = "com.example.myapplication. WIDGET_TOGGLE_BLOCK_UNKNOWN"
        const val ACTION_TOGGLE_BLOCK_NON_CONTACTS = "com.example.myapplication. WIDGET_TOGGLE_BLOCK_NON_CONTACTS"
        const val ACTION_WIDGET_UPDATE = "com.example.myapplication. WIDGET_UPDATE"

        /**
         * Call this method to update all widgets when state changes
         */
        fun updateAllWidgets(context: Context) {
            val intent = Intent(context, CallBlockerWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_UPDATE
            }
            context.sendBroadcast(intent)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        Log.d(TAG, "onUpdate called for ${appWidgetIds. size} widgets")
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super. onReceive(context, intent)

        Log.d(TAG, "onReceive:  ${intent.action}")

        val settingsManager = SettingsManager(context)

        when (intent. action) {
            ACTION_TOGGLE_SERVICE -> {
                val currentState = settingsManager. isServiceEnabled()
                settingsManager.setServiceEnabled(!currentState)
                updateAllAppWidgets(context)
            }
            ACTION_TOGGLE_BLOCK_ALL -> {
                if (settingsManager.isServiceEnabled()) {
                    val currentState = settingsManager.isBlockAllEnabled()
                    settingsManager.setBlockAllEnabled(!currentState)
                    updateAllAppWidgets(context)
                }
            }
            ACTION_TOGGLE_BLOCK_UNKNOWN -> {
                if (settingsManager.isServiceEnabled()) {
                    val currentState = settingsManager.isBlockUnknownEnabled()
                    settingsManager.setBlockUnknownEnabled(!currentState)
                    updateAllAppWidgets(context)
                }
            }
            ACTION_TOGGLE_BLOCK_NON_CONTACTS -> {
                if (settingsManager.isServiceEnabled()) {
                    val currentState = settingsManager.isBlockNonContactsEnabled()
                    settingsManager.setBlockNonContactsEnabled(!currentState)
                    updateAllAppWidgets(context)
                }
            }
            ACTION_WIDGET_UPDATE -> {
                updateAllAppWidgets(context)
            }
        }
    }

    private fun updateAllAppWidgets(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(
            ComponentName(context, CallBlockerWidgetProvider::class.java)
        )

        Log.d(TAG, "Updating ${appWidgetIds.size} widgets")

        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val settingsManager = SettingsManager(context)
        val blockedNumbersManager = BlockedNumbersManager(context)

        val isEnabled = settingsManager. isServiceEnabled()
        val isBlockAll = settingsManager.isBlockAllEnabled()
        val isBlockUnknown = settingsManager.isBlockUnknownEnabled()
        val isBlockNonContacts = settingsManager. isBlockNonContactsEnabled()
        val blockedCount = blockedNumbersManager.getBlockedNumbers().size
        val whitelistCount = blockedNumbersManager.getWhitelistedNumbers().size

        Log.d(TAG, "Updating widget $appWidgetId:  enabled=$isEnabled, blockAll=$isBlockAll")

        val views = RemoteViews(context.packageName, R.layout.widget_call_blocker)

        // Update main status
        if (isEnabled) {
            views.setTextViewText(R. id.tvWidgetIcon, "🛡️")
            views.setTextViewText(R.id.tvWidgetStatus, "Protected")
            views.setInt(R.id. tvWidgetStatus, "setTextColor", 0xFF4CAF50.toInt())
        } else {
            views.setTextViewText(R.id.tvWidgetIcon, "⚪")
            views.setTextViewText(R.id.tvWidgetStatus, "Disabled")
            views.setInt(R.id.tvWidgetStatus, "setTextColor", 0xFF9E9E9E.toInt())
        }

        // Update stats
        val statsText = "🚫 $blockedCount blocked  •  ✅ $whitelistCount allowed"
        views. setTextViewText(R.id.tvWidgetStats, statsText)

        // Update toggle button
        if (isEnabled) {
            views.setTextViewText(R.id.btnWidgetToggle, "Disable")
            views.setInt(R.id.btnWidgetToggle, "setBackgroundResource", R.drawable.button_red)
        } else {
            views. setTextViewText(R.id.btnWidgetToggle, "Enable")
            views.setInt(R.id.btnWidgetToggle, "setBackgroundResource", R.drawable. button_green)
        }

        // Update quick toggle buttons appearance
        updateQuickToggleButton(views, R.id.btnBlockAll, "All", isBlockAll, isEnabled)
        updateQuickToggleButton(views, R.id.btnBlockUnknown, "Hidden", isBlockUnknown, isEnabled)
        updateQuickToggleButton(views, R.id.btnBlockNonContacts, "Unknown", isBlockNonContacts, isEnabled)

        // Set up click intents
        views.setOnClickPendingIntent(
            R.id.btnWidgetToggle,
            getPendingIntent(context, ACTION_TOGGLE_SERVICE, 0)
        )
        views.setOnClickPendingIntent(
            R. id.btnBlockAll,
            getPendingIntent(context, ACTION_TOGGLE_BLOCK_ALL, 1)
        )
        views.setOnClickPendingIntent(
            R. id.btnBlockUnknown,
            getPendingIntent(context, ACTION_TOGGLE_BLOCK_UNKNOWN, 2)
        )
        views.setOnClickPendingIntent(
            R. id.btnBlockNonContacts,
            getPendingIntent(context, ACTION_TOGGLE_BLOCK_NON_CONTACTS, 3)
        )

        // Click on widget opens app
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent. getActivity(
            context, 4, openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        views.setOnClickPendingIntent(R.id.widgetContainer, openAppPendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun updateQuickToggleButton(
        views: RemoteViews,
        buttonId: Int,
        label: String,
        isActive: Boolean,
        isEnabled: Boolean
    ) {
        val displayText = if (isActive) "✓ $label" else label
        views.setTextViewText(buttonId, displayText)

        val backgroundRes = when {
            ! isEnabled -> R.drawable.button_disabled
            isActive -> R.drawable.button_active
            else -> R.drawable.button_inactive
        }
        views.setInt(buttonId, "setBackgroundResource", backgroundRes)

        val textColor = when {
            !isEnabled -> 0xFF888888.toInt()
            isActive -> 0xFFFFFFFF.toInt()
            else -> 0xFF333333.toInt()
        }
        views.setInt(buttonId, "setTextColor", textColor)
    }

    private fun getPendingIntent(context:  Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, CallBlockerWidgetProvider::class. java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    override fun onEnabled(context: Context) {
        Log. d(TAG, "First widget added")
    }

    override fun onDisabled(context: Context) {
        Log.d(TAG, "Last widget removed")
    }
}