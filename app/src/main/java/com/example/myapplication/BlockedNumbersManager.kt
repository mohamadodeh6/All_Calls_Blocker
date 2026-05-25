package com.example.myapplication

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

class BlockedNumbersManager(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "blocked_numbers"
        private const val KEY_BLOCKED_SET = "blocked_set"
        private const val KEY_WHITELIST_SET = "whitelist_set"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ==================== BLOCKED NUMBERS ====================

    fun getBlockedNumbers(): Set<String> {
        return prefs.getStringSet(KEY_BLOCKED_SET, emptySet()) ?: emptySet()
    }

    fun addBlockedNumber(number: String) {
        val current = getBlockedNumbers().toMutableSet()
        current.add(normalizeNumber(number))
        prefs. edit().putStringSet(KEY_BLOCKED_SET, current).apply()
    }

    fun removeBlockedNumber(number:  String) {
        val current = getBlockedNumbers().toMutableSet()
        current.remove(normalizeNumber(number))
        prefs. edit().putStringSet(KEY_BLOCKED_SET, current).apply()
    }

    fun isNumberBlocked(number: String): Boolean {
        return getBlockedNumbers().contains(normalizeNumber(number))
    }

    // ==================== WHITELIST (EXCLUDED NUMBERS) ====================

    fun getWhitelistedNumbers(): Set<String> {
        return prefs. getStringSet(KEY_WHITELIST_SET, emptySet()) ?: emptySet()
    }

    fun addWhitelistedNumber(number: String) {
        val current = getWhitelistedNumbers().toMutableSet()
        current.add(normalizeNumber(number))
        prefs.edit().putStringSet(KEY_WHITELIST_SET, current).apply()
    }

    fun removeWhitelistedNumber(number: String) {
        val current = getWhitelistedNumbers().toMutableSet()
        current.remove(normalizeNumber(number))
        prefs.edit().putStringSet(KEY_WHITELIST_SET, current).apply()
    }

    fun isNumberWhitelisted(number: String): Boolean {
        if (number.isEmpty()) return false

        val normalized = normalizeNumber(number)
        val whitelist = getWhitelistedNumbers()

        // Check exact match
        if (whitelist.contains(normalized)) return true

        // Check if last 10 digits match (for different country code formats)
        val lastDigits = normalized.takeLast(10)
        for (whitelistedNumber in whitelist) {
            if (whitelistedNumber.takeLast(10) == lastDigits) {
                return true
            }
        }

        return false
    }

    // ==================== CONTACTS ====================

    fun isNumberInContacts(phoneNumber: String): Boolean {
        if (phoneNumber.isEmpty()) return false

        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)

        try {
            context.contentResolver.query(uri, projection, null, null, null)?. use { cursor ->
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone. NUMBER)
                while (cursor.moveToNext()) {
                    val contactNumber = cursor.getString(numberIndex)
                    if (normalizeNumber(contactNumber) == normalizeNumber(phoneNumber)) {
                        return true
                    }
                }
            }
        } catch (e: SecurityException) {
            return false
        }
        return false
    }

    /**
     * Get contact name from phone number
     * Returns null if contact not found
     */
    fun getContactName(phoneNumber: String): String? {
        if (phoneNumber.isEmpty()) return null

        try {
            // Method 1: Use PhoneLookup for better matching
            val uri = Uri.withAppendedPath(
                ContactsContract. PhoneLookup. CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            val projection = arrayOf(ContactsContract.PhoneLookup. DISPLAY_NAME)

            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        return cursor.getString(nameIndex)
                    }
                }
            }

            // Method 2:  Fallback - search in Phone table
            val phoneUri = ContactsContract. CommonDataKinds.Phone.CONTENT_URI
            val phoneProjection = arrayOf(
                ContactsContract. CommonDataKinds.Phone. DISPLAY_NAME,
                ContactsContract.CommonDataKinds. Phone.NUMBER
            )

            context.contentResolver.query(phoneUri, phoneProjection, null, null, null)?.use { cursor ->
                val nameIndex = cursor. getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = cursor. getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (cursor.moveToNext()) {
                    val contactNumber = cursor.getString(numberIndex) ?: continue
                    if (numbersMatch(phoneNumber, contactNumber)) {
                        return cursor.getString(nameIndex)
                    }
                }
            }
        } catch (e: SecurityException) {
            // Permission not granted
            return null
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }

        return null
    }

    /**
     * Check if two phone numbers match (handles different formats)
     */
    private fun numbersMatch(number1: String, number2: String): Boolean {
        val normalized1 = normalizeNumber(number1)
        val normalized2 = normalizeNumber(number2)

        // Exact match
        if (normalized1 == normalized2) return true

        // Last 10 digits match (ignores country code differences)
        if (normalized1.takeLast(10) == normalized2.takeLast(10) &&
            normalized1.takeLast(10).length >= 7) {
            return true
        }

        return false
    }

    // ==================== HELPER ====================

    private fun normalizeNumber(number: String): String {
        return number.replace(Regex("[^0-9+]"), "")
    }
}