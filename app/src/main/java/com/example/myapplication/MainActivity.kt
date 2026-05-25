package com.example.myapplication

import android. Manifest
import android. app.role.RoleManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget. FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx. appcompat.app. AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material. switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private var switchEnable: SwitchMaterial?  = null
    private var switchBlockAll: SwitchMaterial? = null
    private var switchBlockUnknown: SwitchMaterial?  = null
    private var switchBlockNonContacts: SwitchMaterial? = null
    private var switchSkipLog: SwitchMaterial? = null
    private var switchSkipNotification: SwitchMaterial? = null
    private var btnManageBlocked: Button? = null
    private var btnAddNumber: Button? = null
    private var btnAddWhitelist:  Button? = null
    private var btnViewWhitelist: Button? = null
    private var tvBlockedCount: TextView? = null
    private var tvWhitelistCount: TextView? = null

    private lateinit var settingsManager: SettingsManager
    private lateinit var blockedNumbersManager: BlockedNumbersManager

    private val requiredPermissions = mutableListOf(
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission. ANSWER_PHONE_CALLS,
        Manifest. permission.READ_CONTACTS
    ).apply {
        if (Build.VERSION.SDK_INT >= Build. VERSION_CODES. TIRAMISU) {
            add(Manifest.permission. POST_NOTIFICATIONS)
        }
    }. toTypedArray()

    @RequiresApi(Build.VERSION_CODES.Q)
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val phonePermissionsGranted = permissions.filter {
            it.key != Manifest.permission. POST_NOTIFICATIONS
        }.all { it.value }

        if (phonePermissionsGranted) {
            requestCallScreeningRole()
        } else {
            Toast.makeText(this, "Phone permissions required for app to work", Toast.LENGTH_LONG).show()
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private val roleRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "Call screening enabled!", Toast.LENGTH_SHORT).show()
            updateUI()
        } else {
            Toast.makeText(this, "Call screening permission denied", Toast.LENGTH_LONG).show()
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            setContentView(R.layout.activity_main)

            settingsManager = SettingsManager(this)
            blockedNumbersManager = BlockedNumbersManager(this)

            initViews()
            setupUI()

            window.decorView.post {
                checkPermissions()
            }
        } catch (e: Exception) {
            e. printStackTrace()
            Toast.makeText(this, "Error:  ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun initViews() {
        switchEnable = findViewById(R.id.switchEnable)
        switchBlockAll = findViewById(R.id. switchBlockAll)
        switchBlockUnknown = findViewById(R.id.switchBlockUnknown)
        switchBlockNonContacts = findViewById(R.id.switchBlockNonContacts)
        switchSkipLog = findViewById(R.id.switchSkipLog)
        switchSkipNotification = findViewById(R.id.switchSkipNotification)
        btnManageBlocked = findViewById(R.id.btnManageBlocked)
        btnAddNumber = findViewById(R.id.btnAddNumber)
        btnAddWhitelist = findViewById(R.id.btnAddWhitelist)
        btnViewWhitelist = findViewById(R.id.btnViewWhitelist)
        tvBlockedCount = findViewById(R.id.tvBlockedCount)
        tvWhitelistCount = findViewById(R. id.tvWhitelistCount)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onResume() {
        super.onResume()
        updateUI()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun setupUI() {
        switchEnable?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !hasCallScreeningRole()) {
                switchEnable?.isChecked = false
                requestCallScreeningRole()
            } else {
                settingsManager.setServiceEnabled(isChecked)
                updateUI()
            }
        }

        switchBlockAll?.setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setBlockAllEnabled(isChecked)
        }

        switchBlockUnknown?.setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setBlockUnknownEnabled(isChecked)
        }

        switchBlockNonContacts?. setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setBlockNonContactsEnabled(isChecked)
        }

        switchSkipLog?. setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setSkipCallLog(isChecked)
        }

        switchSkipNotification?.setOnCheckedChangeListener { _, isChecked ->
            settingsManager.setSkipNotification(isChecked)
        }

        btnManageBlocked?.setOnClickListener {
            showBlockedNumbersDialog()
        }

        btnAddNumber?.setOnClickListener {
            showAddNumberDialog()
        }

        btnAddWhitelist?.setOnClickListener {
            showAddWhitelistDialog()
        }

        btnViewWhitelist?.setOnClickListener {
            showWhitelistDialog()
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun updateUI() {
        try {
            val isEnabled = settingsManager.isServiceEnabled() && hasCallScreeningRole()

            switchEnable?. isChecked = isEnabled
            switchBlockAll?. isChecked = settingsManager.isBlockAllEnabled()
            switchBlockUnknown?.isChecked = settingsManager.isBlockUnknownEnabled()
            switchBlockNonContacts?. isChecked = settingsManager.isBlockNonContactsEnabled()
            switchSkipLog?.isChecked = settingsManager.shouldSkipCallLog()
            switchSkipNotification?.isChecked = settingsManager.shouldSkipNotification()

            switchBlockAll?.isEnabled = isEnabled
            switchBlockUnknown?. isEnabled = isEnabled
            switchBlockNonContacts?.isEnabled = isEnabled
            switchSkipLog?.isEnabled = isEnabled
            switchSkipNotification?.isEnabled = isEnabled
            btnManageBlocked?.isEnabled = isEnabled
            btnAddNumber?.isEnabled = isEnabled

            // Update counts
            val blockedCount = blockedNumbersManager. getBlockedNumbers().size
            tvBlockedCount?.text = "Blocked numbers: $blockedCount"

            val whitelistCount = blockedNumbersManager. getWhitelistedNumbers().size
            tvWhitelistCount?.text = "Whitelisted numbers:  $whitelistCount"
            CallBlockerWidgetProvider.updateAllWidgets(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun checkPermissions() {
        try {
            val notGranted = requiredPermissions.filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager. PERMISSION_GRANTED
            }

            if (notGranted.isNotEmpty()) {
                permissionLauncher. launch(notGranted. toTypedArray())
            } else if (! hasCallScreeningRole()) {
                requestCallScreeningRole()
            }
        } catch (e:  Exception) {
            e.printStackTrace()
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun hasCallScreeningRole(): Boolean {
        return try {
            val roleManager = getSystemService(RoleManager::class. java)
            roleManager?. isRoleHeld(RoleManager.ROLE_CALL_SCREENING) ?: false
        } catch (e: Exception) {
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun requestCallScreeningRole() {
        try {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                roleRequestLauncher. launch(intent)
            } else {
                Toast.makeText(this, "Call screening not available on this device", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error:  ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // ==================== BLOCKED NUMBERS ====================

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun showAddNumberDialog() {
        val editText = EditText(this)
        editText. hint = "Enter phone number"
        editText.inputType = android.text.InputType.TYPE_CLASS_PHONE
        editText.setPadding(50, 40, 50, 40)

        val container = FrameLayout(this)
        val params = FrameLayout. LayoutParams(
            FrameLayout. LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams. WRAP_CONTENT
        )
        params.leftMargin = 50
        params.rightMargin = 50
        editText.layoutParams = params
        container.addView(editText)

        AlertDialog.Builder(this)
            .setTitle("🚫 Add to Blocklist")
            .setMessage("This number will always be blocked")
            .setView(container)
            .setPositiveButton("Add") { _, _ ->
                val number = editText.text. toString().trim()
                if (number. isNotEmpty()) {
                    blockedNumbersManager.addBlockedNumber(number)
                    Toast. makeText(this, "Number added to blocklist", Toast.LENGTH_SHORT).show()
                    updateUI()
                } else {
                    Toast.makeText(this, "Please enter a number", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun showBlockedNumbersDialog() {
        val blockedNumbers = blockedNumbersManager.getBlockedNumbers().toList()

        if (blockedNumbers. isEmpty()) {
            Toast.makeText(this, "No blocked numbers", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("🚫 Blocked Numbers")
            .setItems(blockedNumbers. toTypedArray()) { _, which ->
                val number = blockedNumbers[which]
                showRemoveBlockedDialog(number)
            }
            .setPositiveButton("Close", null)
            .show()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun showRemoveBlockedDialog(number: String) {
        AlertDialog.Builder(this)
            .setTitle("Remove from blocklist?")
            .setMessage(number)
            .setPositiveButton("Remove") { _, _ ->
                blockedNumbersManager.removeBlockedNumber(number)
                Toast. makeText(this, "Number removed from blocklist", Toast.LENGTH_SHORT).show()
                updateUI()
            }
            .setNeutralButton("Move to Whitelist") { _, _ ->
                blockedNumbersManager.removeBlockedNumber(number)
                blockedNumbersManager.addWhitelistedNumber(number)
                Toast.makeText(this, "Number moved to whitelist", Toast. LENGTH_SHORT).show()
                updateUI()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ==================== WHITELIST (ALWAYS ALLOW) ====================

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun showAddWhitelistDialog() {
        val editText = EditText(this)
        editText. hint = "Enter phone number"
        editText.inputType = android.text.InputType.TYPE_CLASS_PHONE
        editText.setPadding(50, 40, 50, 40)

        val container = FrameLayout(this)
        val params = FrameLayout. LayoutParams(
            FrameLayout.LayoutParams. MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        )
        params.leftMargin = 50
        params.rightMargin = 50
        editText. layoutParams = params
        container.addView(editText)

        AlertDialog.Builder(this)
            .setTitle("✅ Add to Whitelist")
            .setMessage("This number will NEVER be blocked")
            .setView(container)
            .setPositiveButton("Add") { _, _ ->
                val number = editText.text.toString().trim()
                if (number.isNotEmpty()) {
                    blockedNumbersManager.addWhitelistedNumber(number)
                    Toast.makeText(this, "Number added to whitelist", Toast.LENGTH_SHORT).show()
                    updateUI()
                } else {
                    Toast.makeText(this, "Please enter a number", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun showWhitelistDialog() {
        val whitelistedNumbers = blockedNumbersManager. getWhitelistedNumbers().toList()

        if (whitelistedNumbers. isEmpty()) {
            Toast.makeText(this, "No whitelisted numbers", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("✅ Whitelisted Numbers")
            .setItems(whitelistedNumbers.toTypedArray()) { _, which ->
                val number = whitelistedNumbers[which]
                showRemoveWhitelistDialog(number)
            }
            .setPositiveButton("Close", null)
            .show()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun showRemoveWhitelistDialog(number:  String) {
        AlertDialog.Builder(this)
            .setTitle("Remove from whitelist?")
            .setMessage("$number\n\nThis number may be blocked again based on your settings.")
            .setPositiveButton("Remove") { _, _ ->
                blockedNumbersManager.removeWhitelistedNumber(number)
                Toast.makeText(this, "Number removed from whitelist", Toast.LENGTH_SHORT).show()
                updateUI()
            }
            .setNeutralButton("Move to Blocklist") { _, _ ->
                blockedNumbersManager.removeWhitelistedNumber(number)
                blockedNumbersManager.addBlockedNumber(number)
                Toast. makeText(this, "Number moved to blocklist", Toast.LENGTH_SHORT).show()
                updateUI()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}