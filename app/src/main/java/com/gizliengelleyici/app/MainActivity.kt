package com.gizliengelleyici.app

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.gizliengelleyici.app.data.AddNumberResult
import com.gizliengelleyici.app.data.BlocklistRepository
import com.gizliengelleyici.app.data.SharedPreferencesKeyValueStore

/**
 * Ultra-lightweight single-screen Activity using built-in Android Views
 * so the compiled APK stays minimal without Compose/AndroidX overhead.
 */
class MainActivity : Activity() {
    private lateinit var repository: BlocklistRepository
    private lateinit var roleManager: RoleManager

    private lateinit var statusCard: LinearLayout
    private lateinit var statusTitle: TextView
    private lateinit var statusDesc: TextView
    private lateinit var enableButton: Button
    private lateinit var numberInput: EditText
    private lateinit var errorText: TextView
    private lateinit var listContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = BlocklistRepository(SharedPreferencesKeyValueStore(this))
        roleManager = getSystemService(RoleManager::class.java)

        setContentView(buildUi())
        refreshRoleStatus()
        refreshBlockedList()
    }

    override fun onResume() {
        super.onResume()
        refreshRoleStatus()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_ROLE) {
            refreshRoleStatus()
        }
    }

    private fun buildUi(): View {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F7F7FA"))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(16)
            setPadding(pad, dp(24), pad, pad)
        }
        scroll.addView(root)

        val appTitle = TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#111827"))
        }
        root.addView(appTitle)

        // Status card
        statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        statusTitle = TextView(this).apply {
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
        }
        statusDesc = TextView(this).apply {
            textSize = 13f
        }
        enableButton = Button(this).apply {
            text = getString(R.string.enable_protection)
            setOnClickListener { requestCallScreeningRole() }
        }
        statusCard.addView(statusTitle)
        statusCard.addView(statusDesc, topMargin(4))
        statusCard.addView(enableButton, topMargin(10))
        root.addView(statusCard, topMargin(14))

        // Samsung reminder card
        val reminderCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = roundedBox("#FEF3C7")
        }
        val reminderText = TextView(this).apply {
            text = getString(R.string.samsung_reminder)
            textSize = 12.5f
            setTextColor(Color.parseColor("#92400E"))
        }
        reminderCard.addView(reminderText)
        root.addView(reminderCard, topMargin(12))

        // Number input + OK button row
        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        numberInput = EditText(this).apply {
            hint = getString(R.string.number_input_hint)
            inputType = InputType.TYPE_CLASS_PHONE
            setSingleLine(true)
            background = roundedBox("#FFFFFF", strokeColor = "#D1D5DB")
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val addButton = Button(this).apply {
            text = getString(R.string.add_button)
            setOnClickListener { onAddClicked() }
        }
        val addParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(8) }
        inputRow.addView(numberInput)
        inputRow.addView(addButton, addParams)
        root.addView(inputRow, topMargin(14))

        errorText = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#B91C1C"))
            visibility = View.GONE
        }
        root.addView(errorText, topMargin(4))

        val listHeader = TextView(this).apply {
            text = getString(R.string.blocked_list_title)
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#111827"))
        }
        root.addView(listHeader, topMargin(18))

        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(listContainer, topMargin(8))

        return scroll
    }

    private fun onAddClicked() {
        val raw = numberInput.text?.toString().orEmpty()
        when (repository.addNumber(raw)) {
            AddNumberResult.ADDED -> {
                numberInput.setText("")
                errorText.visibility = View.GONE
                refreshBlockedList()
            }
            AddNumberResult.INVALID -> {
                errorText.text = getString(R.string.error_invalid_number)
                errorText.visibility = View.VISIBLE
            }
            AddNumberResult.DUPLICATE -> {
                errorText.text = getString(R.string.error_duplicate_number)
                errorText.visibility = View.VISIBLE
            }
        }
    }

    private fun refreshBlockedList() {
        listContainer.removeAllViews()
        val numbers = repository.getBlockedNumbers()
        if (numbers.isEmpty()) {
            val emptyView = TextView(this).apply {
                text = getString(R.string.empty_list)
                textSize = 14f
                setTextColor(Color.parseColor("#6B7280"))
            }
            listContainer.addView(emptyView)
            return
        }

        for (number in numbers) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundedBox("#FFFFFF", strokeColor = "#E5E7EB")
                setPadding(dp(14), dp(8), dp(10), dp(8))
            }
            val label = TextView(this).apply {
                text = number
                textSize = 16f
                setTextColor(Color.parseColor("#111827"))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val removeBtn = Button(this).apply {
                text = getString(R.string.remove_button)
                setOnClickListener {
                    repository.removeNumber(number)
                    refreshBlockedList()
                }
            }
            row.addView(label)
            row.addView(removeBtn)
            listContainer.addView(row, topMargin(8))
        }
    }

    private fun refreshRoleStatus() {
        val held = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        if (held) {
            statusCard.background = roundedBox("#DCFCE7")
            statusTitle.text = getString(R.string.status_active_title)
            statusTitle.setTextColor(Color.parseColor("#166534"))
            statusDesc.text = getString(R.string.status_active_desc)
            statusDesc.setTextColor(Color.parseColor("#166534"))
            enableButton.visibility = View.GONE
        } else {
            statusCard.background = roundedBox("#FEE2E2")
            statusTitle.text = getString(R.string.status_inactive_title)
            statusTitle.setTextColor(Color.parseColor("#991B1B"))
            statusDesc.text = getString(R.string.status_inactive_desc)
            statusDesc.setTextColor(Color.parseColor("#991B1B"))
            enableButton.visibility = View.VISIBLE
        }
    }

    @Suppress("DEPRECATION")
    private fun requestCallScreeningRole() {
        if (!roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
            val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            startActivityForResult(intent, REQUEST_CODE_ROLE)
        }
    }

    private fun roundedBox(fillHex: String, strokeColor: String? = null): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(Color.parseColor(fillHex))
            if (strokeColor != null) {
                setStroke(dp(1), Color.parseColor(strokeColor))
            }
        }
    }

    private fun topMargin(dpVal: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(dpVal) }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val REQUEST_CODE_ROLE = 1001
    }
}
