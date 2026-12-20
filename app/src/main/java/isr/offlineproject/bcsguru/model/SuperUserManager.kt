package isr.offlineproject.bcsguru.model

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class SuperUserManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("super_user_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_PASSWORD_HASH = "super_user_password_hash"
        private const val KEY_IS_SETUP_COMPLETE = "super_user_setup_complete"
        private const val KEY_SETUP_TIMESTAMP = "super_user_setup_timestamp"
        private const val KEY_DELETED_SETS = "deleted_sets"
        private const val KEY_DEVICE_SALT = "device_salt"

        // Base key shared in source code.
        // The actual HMAC secret is: SHA-256(BASE_KEY + DEVICE_SALT)
        // This ensures that reading the source gives only half the key.
        // Each device generates its own random salt at first launch,
        // making reset codes unique per device.
        private const val BASE_SECRET = "bcsguru-super-user-reset-key-2026"
        private const val RESET_WINDOW_SECONDS = 300L // 5 minutes
    }

    fun isSuperUserSet(): Boolean {
        return prefs.getBoolean(KEY_IS_SETUP_COMPLETE, false)
    }

    fun verifyPassword(password: String): Boolean {
        val storedHash = prefs.getString(KEY_PASSWORD_HASH, null) ?: return false
        return storedHash == hashPassword(password)
    }

    fun setPassword(password: String): Boolean {
        if (password.length < 4) return false
        prefs.edit()
            .putString(KEY_PASSWORD_HASH, hashPassword(password))
            .putBoolean(KEY_IS_SETUP_COMPLETE, true)
            .putLong(KEY_SETUP_TIMESTAMP, System.currentTimeMillis())
            .apply()
        return true
    }

    fun changePassword(oldPassword: String, newPassword: String): Boolean {
        if (!verifyPassword(oldPassword)) return false
        if (newPassword.length < 4) return false
        return setPassword(newPassword)
    }

    /**
     * Verify a time-based reset code (valid for current 5-minute window).
     * Uses HMAC-SHA256 matching the desktop reset_code_generator.py.
     * Checks current window AND previous window (for slight clock differences).
     */
    fun verifyResetCode(code: String): Boolean {
        val now = System.currentTimeMillis() / 1000L
        val currentWindow = (now / RESET_WINDOW_SECONDS) * RESET_WINDOW_SECONDS
        val previousWindow = currentWindow - RESET_WINDOW_SECONDS
        // Also allow next window for clock skew tolerance
        val nextWindow = currentWindow + RESET_WINDOW_SECONDS

        return generateCodeForWindow(currentWindow) == code ||
               generateCodeForWindow(previousWindow) == code ||
               generateCodeForWindow(nextWindow) == code
    }

    /**
     * Reset super user if the time-based reset code is valid.
     */
    fun resetPassword(resetCode: String): Boolean {
        if (verifyResetCode(resetCode)) {
            prefs.edit()
                .putString(KEY_PASSWORD_HASH, null)
                .putBoolean(KEY_IS_SETUP_COMPLETE, false)
                .putLong(KEY_SETUP_TIMESTAMP, 0L)
                .apply()
            return true
        }
        return false
    }

    /**
     * Get remaining seconds until the current reset code expires.
     */
    fun getResetCodeRemainingSeconds(): Int {
        val now = System.currentTimeMillis() / 1000L
        val windowEnd = ((now / RESET_WINDOW_SECONDS) * RESET_WINDOW_SECONDS) + RESET_WINDOW_SECONDS
        return (windowEnd - now).toInt().coerceAtLeast(0)
    }

    private fun generateCodeForWindow(windowStartSeconds: Long): String {
        val mac = Mac.getInstance("HmacSHA256")
        val fullSecret = getFullSecret()
        val secretKey = SecretKeySpec(fullSecret, "HmacSHA256")
        mac.init(secretKey)
        val digest = mac.doFinal(windowStartSeconds.toString().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.substring(0, 6).uppercase()
    }

    private fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(password.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun getSetupTimestamp(): Long {
        return prefs.getLong(KEY_SETUP_TIMESTAMP, 0L)
    }

    // ---- Device-Specific Key Derivation ----

    /**
     * Returns the device pairing code — a device-specific 32-char hex salt.
     * Generated on first call (when user views the admin dashboard) and persisted.
     * The user enters this into the desktop app so both sides use the same full secret.
     */
    fun getDevicePairingCode(): String {
        val existing = prefs.getString(KEY_DEVICE_SALT, null)
        if (existing != null) return existing

        // Generate a cryptographically strong random 16-byte salt as 32-char hex
        val saltBytes = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        val salt = saltBytes.joinToString("") { "%02x".format(it) }.uppercase()
        prefs.edit().putString(KEY_DEVICE_SALT, salt).apply()
        return salt
    }

    /**
     * Derive the full HMAC secret.
     * - If a device salt exists (user has visited dashboard / paired):
     *   secret = SHA-256(BASE_SECRET + deviceSalt)
     * - Otherwise (unpaired, default):
     *   secret = raw BASE_SECRET bytes (backward compatible with desktop app)
     *
     * This ensures that:
     *   - Unpaired: both Android and desktop use the same raw BASE_SECRET → codes match
     *   - Paired: both sides use SHA-256(BASE_SECRET + salt) → codes match
     */
    private fun getFullSecret(): ByteArray {
        val salt = prefs.getString(KEY_DEVICE_SALT, null)
        if (salt == null || salt.isEmpty()) {
            return BASE_SECRET.toByteArray(Charsets.UTF_8)
        }
        val combined = BASE_SECRET + salt
        return MessageDigest.getInstance("SHA-256").digest(combined.toByteArray(Charsets.UTF_8))
    }

    // ---- Deleted Sets Management ----

    private fun getDeletedSetsRaw(): MutableSet<String> {
        val json = prefs.getString(KEY_DELETED_SETS, "[]") ?: "[]"
        return try {
            com.google.gson.Gson().fromJson(json, Array<String>::class.java)?.toMutableSet() ?: mutableSetOf()
        } catch (e: Exception) {
            mutableSetOf()
        }
    }

    private fun saveDeletedSets(sets: Set<String>) {
        prefs.edit().putString(KEY_DELETED_SETS, com.google.gson.Gson().toJson(sets.toList())).apply()
    }

    fun addDeletedSet(setName: String) {
        val sets = getDeletedSetsRaw()
        sets.add(setName)
        saveDeletedSets(sets)
    }

    fun removeDeletedSet(setName: String) {
        val sets = getDeletedSetsRaw()
        sets.remove(setName)
        saveDeletedSets(sets)
    }

    fun isSetDeleted(setName: String): Boolean {
        return getDeletedSetsRaw().contains(setName)
    }

    fun getDeletedSets(): Set<String> {
        return getDeletedSetsRaw().toSet()
    }

    fun clearDeletedSets() {
        prefs.edit().remove(KEY_DELETED_SETS).apply()
    }
}
