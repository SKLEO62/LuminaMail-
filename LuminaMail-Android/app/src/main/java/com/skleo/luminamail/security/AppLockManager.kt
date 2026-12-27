package com.skleo.luminamail.security

import android.content.Context
import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Stores only a salted PBKDF2 hash of the app PIN. The PIN itself is never persisted. */
class AppLockManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("lumina_app_lock", Context.MODE_PRIVATE)

    val isEnabled: Boolean get() = prefs.getBoolean(KEY_ENABLED, false)
    val biometricEnabled: Boolean get() = prefs.getBoolean(KEY_BIOMETRIC, false)
    val hasPin: Boolean get() = prefs.contains(KEY_HASH) && prefs.contains(KEY_SALT)
    val autoLockTimeoutSeconds: Int get() = prefs.getInt(KEY_AUTO_LOCK_SECONDS, 0).coerceIn(0, 300)
    val hideNotificationPreviews: Boolean get() = prefs.getBoolean(KEY_HIDE_PREVIEWS, false)
    val blockScreenshots: Boolean get() = prefs.getBoolean(KEY_BLOCK_SCREENSHOTS, false)

    fun setAutoLockTimeoutSeconds(seconds: Int) {
        require(seconds in listOf(0, 30, 60, 300))
        prefs.edit().putInt(KEY_AUTO_LOCK_SECONDS, seconds).apply()
    }
    fun setHideNotificationPreviews(hidden: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_PREVIEWS, hidden).apply()
    }
    fun setBlockScreenshots(blocked: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_SCREENSHOTS, blocked).apply()
    }

    /** Evaluate a previously backgrounded app when the process/activity is created. */
    fun shouldLockAtStartup(): Boolean {
        if (!isEnabled) return false
        if (lockRequired) return true
        val backgroundAt = prefs.getLong(KEY_BACKGROUND_AT, 0L)
        val shouldLock = AppLockPolicy.shouldLock(backgroundAt, System.currentTimeMillis(), autoLockTimeoutSeconds)
        if (shouldLock) setLockRequired(true)
        return shouldLock
    }

    /** Called when the activity leaves the foreground. Returns true for immediate locking. */
    fun onAppBackgrounded(): Boolean {
        if (!isEnabled) return false
        prefs.edit().putLong(KEY_BACKGROUND_AT, System.currentTimeMillis()).apply()
        val immediate = autoLockTimeoutSeconds == 0
        if (immediate) setLockRequired(true)
        return immediate
    }

    /** Called when returning from the background; a timeout that elapsed locks immediately. */
    fun onAppForegrounded(): Boolean {
        if (!isEnabled) {
            prefs.edit().remove(KEY_BACKGROUND_AT).apply()
            return false
        }
        val backgroundAt = prefs.getLong(KEY_BACKGROUND_AT, 0L)
        val expired = lockRequired || AppLockPolicy.shouldLock(backgroundAt, System.currentTimeMillis(), autoLockTimeoutSeconds)
        prefs.edit().remove(KEY_BACKGROUND_AT).apply()
        if (expired) setLockRequired(true)
        return expired
    }

    fun markUnlocked() {
        prefs.edit().putBoolean(KEY_LOCK_REQUIRED, false).remove(KEY_BACKGROUND_AT).apply()
    }

    @Synchronized
    fun setPin(pin: CharArray) {
        require(pin.size in 6..12 && pin.all(Char::isDigit)) { "PIN должен содержать от 6 до 12 цифр" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(pin, salt)
        check(prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putBoolean(KEY_ENABLED, true)
            .putBoolean(KEY_LOCK_REQUIRED, true)
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL)
            .remove(KEY_LOCKOUT_COUNT)
            .remove(KEY_BACKGROUND_AT)
            .commit()) { "Не удалось сохранить PIN" }
        pin.fill('\u0000')
    }

    val remainingLockoutMs: Long get() = (prefs.getLong(KEY_LOCKOUT_UNTIL, 0L) - System.currentTimeMillis()).coerceAtLeast(0L)

    fun verifyPin(pin: CharArray): Boolean {
        if (!hasPin || remainingLockoutMs > 0L) { pin.fill('\u0000'); return false }
        val valid = try {
            val salt = Base64.decode(prefs.getString(KEY_SALT, null), Base64.NO_WRAP)
            val expected = Base64.decode(prefs.getString(KEY_HASH, null), Base64.NO_WRAP)
            val actual = derive(pin, salt)
            java.security.MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) { false }
        finally { pin.fill('\u0000') }
        if (valid) {
            prefs.edit().remove(KEY_FAILED_ATTEMPTS).remove(KEY_LOCKOUT_UNTIL).apply()
        } else {
            val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts)
            if (attempts >= 5) {
                val previousLockouts = prefs.getInt(KEY_LOCKOUT_COUNT, 0)
                val duration = if (previousLockouts == 0) 30_000L else 120_000L
                editor.putLong(KEY_LOCKOUT_UNTIL, System.currentTimeMillis() + duration)
                    .putInt(KEY_LOCKOUT_COUNT, previousLockouts + 1)
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
            }
            editor.apply()
        }
        return valid
    }

    fun setBiometricEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply() }
    fun setLockRequired(required: Boolean) { prefs.edit().putBoolean(KEY_LOCK_REQUIRED, required).apply() }
    val lockRequired: Boolean get() = isEnabled && prefs.getBoolean(KEY_LOCK_REQUIRED, true)

    @Synchronized
    fun disable() {
        // Keep independent privacy preferences (notification previews / screenshots / timeout).
        prefs.edit()
            .remove(KEY_ENABLED).remove(KEY_BIOMETRIC).remove(KEY_LOCK_REQUIRED)
            .remove(KEY_SALT).remove(KEY_HASH).remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL).remove(KEY_LOCKOUT_COUNT).remove(KEY_BACKGROUND_AT)
            .commit()
    }

    private fun derive(pin: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin, salt, 210_000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_BIOMETRIC = "biometric"
        const val KEY_LOCK_REQUIRED = "lock_required"
        const val KEY_SALT = "pin_salt"
        const val KEY_HASH = "pin_hash"
        const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        const val KEY_LOCKOUT_UNTIL = "lockout_until"
        const val KEY_LOCKOUT_COUNT = "lockout_count"
        const val KEY_AUTO_LOCK_SECONDS = "auto_lock_seconds"
        const val KEY_HIDE_PREVIEWS = "hide_notification_previews"
        const val KEY_BLOCK_SCREENSHOTS = "block_screenshots"
        const val KEY_BACKGROUND_AT = "background_at"
    }
}
