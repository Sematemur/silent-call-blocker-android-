# Gizli Çağrı Engelleyici (Android) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a lightweight native Android (Kotlin + Jetpack Compose) app for Samsung Android 10+ devices that silently rejects calls from user-selected numbers via `CallScreeningService` without leaving any entry in Recent Calls or notifications.

**Architecture:** The app uses `RoleManager.ROLE_CALL_SCREENING` so Android wakes `SilentCallScreeningService` only on incoming calls while the user keeps Samsung's Phone app for normal calling. Blocked numbers are normalized to a canonical digit form and stored locally in `SharedPreferences` via a testable repository, and matched calls receive `setDisallowCall(true)`, `setRejectCall(true)`, `setSkipCallLog(true)`, and `setSkipNotification(true)`.

**Tech Stack:** Native Android, Kotlin, Jetpack Compose (Material 3), AndroidX Activity/Lifecycle, JUnit4 (JVM unit tests), Gradle Kotlin DSL.

**Spec:** `docs/superpowers/specs/2026-12-08-cagri-engelleyici-design.md`

**Environment Note:** At plan time, JDK and Android SDK are not installed in PATH on this machine. Compiling and running Gradle tests (`./gradlew testDebugUnitTest` / `assembleDebug`) requires JDK 17+ and Android SDK (API 35) to be available when executing.

---

## Global Constraints

- Minimum Android version: `minSdk = 29` (Android 10), `targetSdk = 35`, `compileSdk = 35`.
- No `INTERNET` permission in `AndroidManifest.xml`; all data stays local on device.
- No hidden call log / call history inside the app (blocked calls must leave zero trace).
- Do not replace the Default Dialer; use `RoleManager.ROLE_CALL_SCREENING` only.
- UI must display a clear reminder to remove blocked numbers from Samsung's built-in Phone app blocklist so Samsung does not log them first.

## Review Focus

- Incoming call with `handle == null` or empty `schemeSpecificPart` (private/hidden number): must not crash or match an empty blocklist key; must be allowed normally.
- Number format variations (`0532 123 45 67`, `+90 532 123 4567`, `00905321234567`, `5321234567`): must normalize to the same canonical key (`5321234567`) so duplicates are rejected and incoming calls always match.
- Empty, whitespace, or too-short input (`""`, `"   "`, `"12"`, `"abc"`): must be rejected by `addNumber` and never stored.
- Outgoing calls (`Call.Details.DIRECTION_OUTGOING`) hitting `onScreenCall`: must be allowed immediately without blocking.
- `ROLE_CALL_SCREENING` revoked or not yet granted: UI must re-check role status in `ON_RESUME` and show the inactive warning + enable button.

---

## File Structure

- `settings.gradle.kts` — Gradle project settings and repositories.
- `build.gradle.kts` — Root build configuration (AGP + Kotlin + Compose compiler plugins).
- `gradle.properties` — AndroidX and Kotlin Gradle flags.
- `app/build.gradle.kts` — App module config (`minSdk = 29`, `targetSdk = 35`, Compose, JUnit4).
- `app/src/main/AndroidManifest.xml` — Declares `MainActivity` and `SilentCallScreeningService` (`BIND_CALL_SCREENING_SERVICE`).
- `app/src/main/res/values/strings.xml` — Turkish UI strings and app name.
- `app/src/main/java/com/gizliengelleyici/app/domain/PhoneNumberNormalizer.kt` — Pure Kotlin phone number normalization and matching.
- `app/src/test/java/com/gizliengelleyici/app/domain/PhoneNumberNormalizerTest.kt` — Unit tests for normalization and matching.
- `app/src/main/java/com/gizliengelleyici/app/data/KeyValueStore.kt` — Storage interface + `SharedPreferencesKeyValueStore` implementation.
- `app/src/main/java/com/gizliengelleyici/app/data/BlocklistRepository.kt` — Add/remove/list/check blocked numbers.
- `app/src/test/java/com/gizliengelleyici/app/data/BlocklistRepositoryTest.kt` — Unit tests for repository CRUD and edge cases.
- `app/src/main/java/com/gizliengelleyici/app/service/CallScreeningDecision.kt` — Pure Kotlin screening decision helper.
- `app/src/test/java/com/gizliengelleyici/app/service/CallScreeningDecisionTest.kt` — Unit tests for incoming/outgoing/null-handle screening decisions.
- `app/src/main/java/com/gizliengelleyici/app/service/SilentCallScreeningService.kt` — Android `CallScreeningService` implementation.
- `app/src/main/java/com/gizliengelleyici/app/ui/CallBlockerScreen.kt` — Single-screen Material 3 Compose UI.
- `app/src/main/java/com/gizliengelleyici/app/MainActivity.kt` — RoleManager status check, role request launcher, and Compose host.

---

### Task 1: Project Scaffolding & `PhoneNumberNormalizer`

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `app/build.gradle.kts`
- Create: `app/src/main/java/com/gizliengelleyici/app/domain/PhoneNumberNormalizer.kt`
- Test: `app/src/test/java/com/gizliengelleyici/app/domain/PhoneNumberNormalizerTest.kt`

**Interfaces:**
- Produces:
  - `object PhoneNumberNormalizer`
  - `fun normalize(raw: String?): String`
  - `fun isValid(raw: String?): Boolean`
  - `fun matches(incomingRaw: String?, blockedNormalized: Set<String>): Boolean`

- [ ] **Step 1: Create Gradle project scaffolding**

Create `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, and `app/build.gradle.kts` with:
- `namespace = "com.gizliengelleyici.app"`, `applicationId = "com.gizliengelleyici.app"`
- `minSdk = 29`, `targetSdk = 35`, `compileSdk = 35`
- Jetpack Compose BOM + Material 3 + `androidx.activity:activity-compose` + `androidx.lifecycle:lifecycle-runtime-compose`
- `testImplementation("junit:junit:4.13.2")`

- [ ] **Step 2: Write the failing test in `PhoneNumberNormalizerTest.kt`**

```kotlin
package com.gizliengelleyici.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {
    @Test
    fun `normalize unifies Turkish and formatted numbers to last 10 digits`() {
        assertEquals("5321234567", PhoneNumberNormalizer.normalize("+90 532 123 45 67"))
        assertEquals("5321234567", PhoneNumberNormalizer.normalize("00905321234567"))
        assertEquals("5321234567", PhoneNumberNormalizer.normalize("0532-123-4567"))
        assertEquals("5321234567", PhoneNumberNormalizer.normalize("5321234567"))
    }

    @Test
    fun `normalize returns empty for null blank or too-short inputs`() {
        assertEquals("", PhoneNumberNormalizer.normalize(null))
        assertEquals("", PhoneNumberNormalizer.normalize("   "))
        assertEquals("", PhoneNumberNormalizer.normalize("12"))
        assertEquals("", PhoneNumberNormalizer.normalize("abc"))
    }

    @Test
    fun `isValid requires at least 3 normalized digits`() {
        assertFalse(PhoneNumberNormalizer.isValid(""))
        assertFalse(PhoneNumberNormalizer.isValid("12"))
        assertTrue(PhoneNumberNormalizer.isValid("155"))
        assertTrue(PhoneNumberNormalizer.isValid("05321234567"))
    }

    @Test
    fun `matches checks normalized incoming number and rejects null or blank`() {
        val blocked = setOf("5321234567")
        assertTrue(PhoneNumberNormalizer.matches("+905321234567", blocked))
        assertTrue(PhoneNumberNormalizer.matches("0532 123 45 67", blocked))
        assertFalse(PhoneNumberNormalizer.matches(null, blocked))
        assertFalse(PhoneNumberNormalizer.matches("", blocked))
        assertFalse(PhoneNumberNormalizer.matches("05329999999", blocked))
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.gizliengelleyici.app.domain.PhoneNumberNormalizerTest"`
Expected: FAIL with unresolved reference `PhoneNumberNormalizer`.

- [ ] **Step 4: Implement `PhoneNumberNormalizer` in `app/src/main/java/com/gizliengelleyici/app/domain/PhoneNumberNormalizer.kt`**

Implement `normalize(raw: String?): String` by filtering `Char::isDigit`, returning `""` if length < 3, and taking `takeLast(10)` if length > 10; `isValid(raw: String?): Boolean` returning `normalize(raw).length >= 3`; and `matches(incomingRaw: String?, blockedNormalized: Set<String>): Boolean` checking non-empty normalized key in `blockedNormalized`.

- [ ] **Step 5: Run test to verify it passes**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.gizliengelleyici.app.domain.PhoneNumberNormalizerTest"`
Expected: PASS (4 tests).

- [ ] **Step 6: Commit**

```bash
git add settings.gradle.kts build.gradle.kts gradle.properties app/build.gradle.kts app/src/main/java/com/gizliengelleyici/app/domain/PhoneNumberNormalizer.kt app/src/test/java/com/gizliengelleyici/app/domain/PhoneNumberNormalizerTest.kt
git commit -m "feat: add Android project scaffolding and PhoneNumberNormalizer"
```

---

### Task 2: `BlocklistRepository` & Local Storage

**Files:**
- Create: `app/src/main/java/com/gizliengelleyici/app/data/KeyValueStore.kt`
- Create: `app/src/main/java/com/gizliengelleyici/app/data/BlocklistRepository.kt`
- Test: `app/src/test/java/com/gizliengelleyici/app/data/BlocklistRepositoryTest.kt`

**Interfaces:**
- Consumes: `PhoneNumberNormalizer.normalize`, `PhoneNumberNormalizer.matches`
- Produces:
  - `interface KeyValueStore { fun getStringSet(key: String): Set<String>; fun putStringSet(key: String, values: Set<String>) }`
  - `class SharedPreferencesKeyValueStore(context: Context)`
  - `enum class AddNumberResult { ADDED, INVALID, DUPLICATE }`
  - `class BlocklistRepository(store: KeyValueStore)`
  - `fun getBlockedNumbers(): List<String>`
  - `fun addNumber(raw: String): AddNumberResult`
  - `fun removeNumber(normalizedNumber: String)`
  - `fun isBlocked(incomingRaw: String?): Boolean`

- [ ] **Step 1: Write the failing test in `BlocklistRepositoryTest.kt`**

```kotlin
package com.gizliengelleyici.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryKeyValueStore : KeyValueStore {
    private val map = mutableMapOf<String, Set<String>>()
    override fun getStringSet(key: String): Set<String> = map[key].orEmpty()
    override fun putStringSet(key: String, values: Set<String>) {
        map[key] = values.toSet()
    }
}

class BlocklistRepositoryTest {
    @Test
    fun `addNumber normalizes persists and rejects duplicates or invalid inputs`() {
        val repo = BlocklistRepository(InMemoryKeyValueStore())
        assertEquals(AddNumberResult.INVALID, repo.addNumber("12"))
        assertEquals(AddNumberResult.ADDED, repo.addNumber("+90 532 111 22 33"))
        assertEquals(AddNumberResult.DUPLICATE, repo.addNumber("05321112233"))
        assertEquals(listOf("5321112233"), repo.getBlockedNumbers())
    }

    @Test
    fun `removeNumber and isBlocked update persisted state`() {
        val repo = BlocklistRepository(InMemoryKeyValueStore())
        repo.addNumber("05321112233")
        assertTrue(repo.isBlocked("+905321112233"))
        assertFalse(repo.isBlocked(null))

        repo.removeNumber("5321112233")
        assertFalse(repo.isBlocked("05321112233"))
        assertEquals(emptyList<String>(), repo.getBlockedNumbers())
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.gizliengelleyici.app.data.BlocklistRepositoryTest"`
Expected: FAIL with unresolved reference `KeyValueStore` / `BlocklistRepository`.

- [ ] **Step 3: Implement `KeyValueStore.kt` and `BlocklistRepository.kt`**

- `KeyValueStore.kt`: define `KeyValueStore` and `SharedPreferencesKeyValueStore` (using `context.getSharedPreferences("blocked_numbers_prefs", Context.MODE_PRIVATE)` and always copying the returned `Set<String>` before mutating).
- `BlocklistRepository.kt`: store normalized numbers under key `"blocked_numbers"`, return sorted list from `getBlockedNumbers()`, return `AddNumberResult`, and delegate `isBlocked` to `PhoneNumberNormalizer.matches`.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.gizliengelleyici.app.data.BlocklistRepositoryTest"`
Expected: PASS (2 tests).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gizliengelleyici/app/data/KeyValueStore.kt app/src/main/java/com/gizliengelleyici/app/data/BlocklistRepository.kt app/src/test/java/com/gizliengelleyici/app/data/BlocklistRepositoryTest.kt
git commit -m "feat: add BlocklistRepository with local KeyValueStore"
```

---

### Task 3: `SilentCallScreeningService` & `AndroidManifest.xml`

**Files:**
- Create: `app/src/main/java/com/gizliengelleyici/app/service/CallScreeningDecision.kt`
- Create: `app/src/main/java/com/gizliengelleyici/app/service/SilentCallScreeningService.kt`
- Create: `app/src/main/AndroidManifest.xml`
- Test: `app/src/test/java/com/gizliengelleyici/app/service/CallScreeningDecisionTest.kt`

**Interfaces:**
- Consumes: `BlocklistRepository(SharedPreferencesKeyValueStore(this)).isBlocked`
- Produces:
  - `enum class CallScreeningDecision { BLOCK_SILENTLY, ALLOW }`
  - `fun evaluateCall(isIncoming: Boolean, incomingNumber: String?, isBlocked: (String?) -> Boolean): CallScreeningDecision`
  - `class SilentCallScreeningService : CallScreeningService`

- [ ] **Step 1: Write the failing test in `CallScreeningDecisionTest.kt`**

```kotlin
package com.gizliengelleyici.app.service

import org.junit.Assert.assertEquals
import org.junit.Test

class CallScreeningDecisionTest {
    @Test
    fun `blocks silently only when call is incoming and number is in blocklist`() {
        val blocked = { num: String? -> num == "05321112233" }
        assertEquals(
            CallScreeningDecision.BLOCK_SILENTLY,
            evaluateCall(isIncoming = true, incomingNumber = "05321112233", isBlocked = blocked)
        )
        assertEquals(
            CallScreeningDecision.ALLOW,
            evaluateCall(isIncoming = false, incomingNumber = "05321112233", isBlocked = blocked)
        )
        assertEquals(
            CallScreeningDecision.ALLOW,
            evaluateCall(isIncoming = true, incomingNumber = null, isBlocked = blocked)
        )
        assertEquals(
            CallScreeningDecision.ALLOW,
            evaluateCall(isIncoming = true, incomingNumber = "05329999999", isBlocked = blocked)
        )
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.gizliengelleyici.app.service.CallScreeningDecisionTest"`
Expected: FAIL with unresolved reference `CallScreeningDecision` / `evaluateCall`.

- [ ] **Step 3: Implement `CallScreeningDecision.kt`, `SilentCallScreeningService.kt`, and `AndroidManifest.xml`**

- `CallScreeningDecision.kt`: return `BLOCK_SILENTLY` iff `isIncoming && incomingNumber != null && isBlocked(incomingNumber)`, else `ALLOW`.
- `SilentCallScreeningService.kt`: in `onScreenCall(callDetails: Call.Details)`, check `callDetails.callDirection == Call.Details.DIRECTION_INCOMING`, pass `callDetails.handle?.schemeSpecificPart` to `evaluateCall`, and when `BLOCK_SILENTLY` call `respondToCall(callDetails, CallResponse.Builder().setDisallowCall(true).setRejectCall(true).setSkipCallLog(true).setSkipNotification(true).build())`; otherwise `respondToCall(callDetails, CallResponse.Builder().build())`.
- `AndroidManifest.xml`: declare `MainActivity` (`exported=true`) and `SilentCallScreeningService` (`permission="android.permission.BIND_CALL_SCREENING_SERVICE"`, `exported=true`, intent-filter `android.telecom.CallScreeningService`). Do NOT add `INTERNET` permission.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.gizliengelleyici.app.service.CallScreeningDecisionTest"`
Expected: PASS (1 test).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gizliengelleyici/app/service/CallScreeningDecision.kt app/src/main/java/com/gizliengelleyici/app/service/SilentCallScreeningService.kt app/src/main/AndroidManifest.xml app/src/test/java/com/gizliengelleyici/app/service/CallScreeningDecisionTest.kt
git commit -m "feat: add SilentCallScreeningService with skip call log and notification"
```

---

### Task 4: `MainActivity` & Single-Screen Compose UI

**Files:**
- Create: `app/src/main/res/values/strings.xml`
- Create: `app/src/main/java/com/gizliengelleyici/app/ui/CallBlockerScreen.kt`
- Create: `app/src/main/java/com/gizliengelleyici/app/MainActivity.kt`

**Interfaces:**
- Consumes: `BlocklistRepository`, `SharedPreferencesKeyValueStore`, `AddNumberResult`
- Produces:
  - `@Composable fun CallBlockerScreen(isRoleHeld: Boolean, blockedNumbers: List<String>, errorMessage: String?, onRequestRole: () -> Unit, onAddNumber: (String) -> Unit, onRemoveNumber: (String) -> Unit)`
  - `class MainActivity : ComponentActivity`

- [ ] **Step 1: Create `app/src/main/res/values/strings.xml`**

Add Turkish strings for `app_name` ("Gizli Engelleyici"), status messages ("Koruma Aktif", "Arayan Kimliği Rolü Gerekli", "Korumayı Etkinleştir"), input labels, validation errors ("Geçerli bir numara girin", "Bu numara zaten listede"), and the Samsung reminder note ("Numaranın Son Aramalar'da görünmemesi için Samsung Telefon uygulamasındaki engellemeyi kaldırın.").

- [ ] **Step 2: Implement `CallBlockerScreen.kt` and `MainActivity.kt`**

- `CallBlockerScreen.kt`: Material 3 `Scaffold` with:
  1. Role status card (green/active indicator when `isRoleHeld`, warning card + `"Korumayı Etkinleştir"` button when false).
  2. Number input (`KeyboardType.Phone`) + `"Engelle"` button + inline `errorMessage` text.
  3. Samsung reminder card with the exact reminder text.
  4. `LazyColumn` of blocked numbers with a `"Kaldır"` button per item (and an empty-state message when empty).
- `MainActivity.kt`:
  - Uses `RoleManager` (`getSystemService(RoleManager::class.java)`) to check `isRoleHeld(RoleManager.ROLE_CALL_SCREENING)`.
  - Uses `LifecycleEventEffect(Lifecycle.Event.ON_RESUME)` (or `DisposableEffect` observer) to refresh `isRoleHeld` when returning from system settings.
  - Registers `ActivityResultContracts.StartActivityForResult` to launch `roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)`.
  - Wires `BlocklistRepository` state to `CallBlockerScreen`.

- [ ] **Step 3: Build debug APK and run all unit tests**

Run: `.\gradlew.bat testDebugUnitTest assembleDebug`
Expected: `BUILD SUCCESSFUL` and all 7 unit tests pass.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/values/strings.xml app/src/main/java/com/gizliengelleyici/app/ui/CallBlockerScreen.kt app/src/main/java/com/gizliengelleyici/app/MainActivity.kt
git commit -m "feat: add single-screen Compose UI and RoleManager onboarding"
```
