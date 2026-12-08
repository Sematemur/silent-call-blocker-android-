package com.gizliengelleyici.app

import android.app.role.RoleManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gizliengelleyici.app.data.AddNumberResult
import com.gizliengelleyici.app.data.BlocklistRepository
import com.gizliengelleyici.app.data.SharedPreferencesKeyValueStore
import com.gizliengelleyici.app.ui.CallBlockerScreen

class MainActivity : ComponentActivity() {
    private lateinit var repository: BlocklistRepository
    private lateinit var roleManager: RoleManager

    private var isRoleHeld by mutableStateOf(false)
    private var blockedNumbers by mutableStateOf<List<String>>(emptyList())
    private var errorMessage by mutableStateOf<String?>(null)

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshRoleStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = BlocklistRepository(SharedPreferencesKeyValueStore(this))
        roleManager = getSystemService(RoleManager::class.java)

        refreshRoleStatus()
        blockedNumbers = repository.getBlockedNumbers()

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    refreshRoleStatus()
                }
            }
        )

        setContent {
            MaterialTheme {
                CallBlockerScreen(
                    isRoleHeld = isRoleHeld,
                    blockedNumbers = blockedNumbers,
                    errorMessage = errorMessage,
                    onRequestRole = {
                        if (!roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                            val intent = roleManager.createRequestRoleIntent(
                                RoleManager.ROLE_CALL_SCREENING
                            )
                            roleLauncher.launch(intent)
                        }
                    },
                    onAddNumber = { raw ->
                        when (repository.addNumber(raw)) {
                            AddNumberResult.ADDED -> {
                                blockedNumbers = repository.getBlockedNumbers()
                                errorMessage = null
                            }
                            AddNumberResult.INVALID -> {
                                errorMessage = getString(R.string.error_invalid_number)
                            }
                            AddNumberResult.DUPLICATE -> {
                                errorMessage = getString(R.string.error_duplicate_number)
                            }
                        }
                    },
                    onRemoveNumber = { number ->
                        repository.removeNumber(number)
                        blockedNumbers = repository.getBlockedNumbers()
                    },
                    onInputChanged = {
                        errorMessage = null
                    }
                )
            }
        }
    }

    private fun refreshRoleStatus() {
        isRoleHeld = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }
}
