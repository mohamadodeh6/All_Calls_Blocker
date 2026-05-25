package com.example.myapplication

import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log

class CallScreeningService : CallScreeningService() {

    private lateinit var notificationHelper: NotificationHelper

    override fun onCreate() {
        super. onCreate()
        notificationHelper = NotificationHelper(this)
    }

    override fun onScreenCall(callDetails: Call. Details) {
        val phoneNumber = callDetails. handle?. schemeSpecificPart ?: ""

        Log. d("AutoReject", "Incoming call from: $phoneNumber")

        val settingsManager = SettingsManager(this)
        val blockedNumbersManager = BlockedNumbersManager(this)

        // FIRST:  Check if number is whitelisted (always allow)
        if (phoneNumber.isNotEmpty() && blockedNumbersManager.isNumberWhitelisted(phoneNumber)) {
            Log.d("AutoReject", "Number is whitelisted - allowing call")
            val response = CallResponse. Builder().build()
            respondToCall(callDetails, response)
            return
        }

        // Determine if we should reject and why
        val rejectReason:  String?  = when {
            ! settingsManager.isServiceEnabled() -> null

            settingsManager.isBlockAllEnabled() -> "Block All Calls enabled"

            settingsManager.isBlockUnknownEnabled() && phoneNumber.isEmpty() -> "Hidden/Private number"

            settingsManager.isBlockNonContactsEnabled() &&
                    ! blockedNumbersManager.isNumberInContacts(phoneNumber) -> "Not in contacts"

            blockedNumbersManager. isNumberBlocked(phoneNumber) -> "Number is blocked"

            else -> null
        }

        val shouldReject = rejectReason != null

        if (shouldReject) {
            Log. d("AutoReject", "Rejecting call:  $rejectReason")

            // Send notification if not in silent mode
            if (! settingsManager.shouldSkipNotification()) {
                notificationHelper.showRejectedCallNotification(phoneNumber, rejectReason)
            }
        }

        val response = CallResponse. Builder().apply {
            if (shouldReject) {
                setDisallowCall(true)
                setRejectCall(true)
                setSkipCallLog(settingsManager.shouldSkipCallLog())
                setSkipNotification(false)
            }
        }.build()

        respondToCall(callDetails, response)
    }
}