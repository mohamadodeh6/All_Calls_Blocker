package com.example.myapplication

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class SettingsManager(context: Context) {

    companion object {
        private const val PREFS_NAME = "auto_reject_prefs"
        private const val KEY_BLOCK_ALL = "block_all"
        private const val KEY_BLOCK_UNKNOWN = "block_unknown"
        private const val KEY_BLOCK_NON_CONTACTS = "block_non_contacts"
        private const val KEY_SKIP_CALL_LOG = "skip_call_log"
        private const val KEY_SKIP_NOTIFICATION = "skip_notification"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
    }

    private val prefs:  SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Master toggle
    fun isServiceEnabled(): Boolean = prefs.getBoolean(KEY_SERVICE_ENABLED, false)
    fun setServiceEnabled(enabled:  Boolean) = prefs.edit { putBoolean(KEY_SERVICE_ENABLED, enabled) }

    // Block all calls (like iPhone's Focus/DND)
    fun isBlockAllEnabled(): Boolean =
        isServiceEnabled() && prefs.getBoolean(KEY_BLOCK_ALL, false)
    fun setBlockAllEnabled(enabled: Boolean) = prefs.edit { putBoolean(KEY_BLOCK_ALL, enabled) }

    // Block unknown/hidden caller ID
    fun isBlockUnknownEnabled(): Boolean =
        isServiceEnabled() && prefs.getBoolean(KEY_BLOCK_UNKNOWN, false)
    fun setBlockUnknownEnabled(enabled: Boolean) = prefs.edit { putBoolean(KEY_BLOCK_UNKNOWN, enabled) }

    // Block callers not in contacts (like iPhone's "Silence Unknown Callers")
    fun isBlockNonContactsEnabled(): Boolean =
        isServiceEnabled() && prefs.getBoolean(KEY_BLOCK_NON_CONTACTS, false)
    fun setBlockNonContactsEnabled(enabled: Boolean) = prefs.edit { putBoolean(KEY_BLOCK_NON_CONTACTS, enabled) }

    // Whether to hide rejected calls from call log
    fun shouldSkipCallLog(): Boolean = prefs.getBoolean(KEY_SKIP_CALL_LOG, false)
    fun setSkipCallLog(skip: Boolean) = prefs.edit { putBoolean(KEY_SKIP_CALL_LOG, skip) }

    // Whether to suppress notification for rejected calls
    fun shouldSkipNotification(): Boolean = prefs.getBoolean(KEY_SKIP_NOTIFICATION, true)
    fun setSkipNotification(skip: Boolean) = prefs.edit { putBoolean(KEY_SKIP_NOTIFICATION, skip) }
}