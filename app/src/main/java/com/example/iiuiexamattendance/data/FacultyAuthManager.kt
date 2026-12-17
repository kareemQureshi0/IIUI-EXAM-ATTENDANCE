package com.example.iiuiexamattendance.data

import android.content.Context
import java.security.MessageDigest
import kotlin.random.Random

enum class FacultyRole(val label: String) {
    INVIGILATOR("Invigilator (Exam Duty)"),
    COMMITTEE("Exam Committee (Room Designer)")
}

data class FacultyAccount(
    val firstName: String,
    val lastName: String,
    val email: String,
    val passwordHash: String,
    val isVerified: Boolean,
    val role: FacultyRole = FacultyRole.INVIGILATOR
) {
    val fullName: String get() = "$firstName $lastName".trim()
    val isCommittee: Boolean get() = role == FacultyRole.COMMITTEE
}

class FacultyAuthManager(context: Context) {

    companion object {
        private const val PREFS_NAME = "iiui_faculty_auth_prefs"
        private const val KEY_ACTIVE_EMAIL = "active_faculty_email"

        // Phase 1: Faculty of Computing (FOC) Departments Only
        val FOC_DEPARTMENTS = listOf(
            "FOC - Bioinformatics",
            "FOC - Computer Science",
            "FOC - Computer Science & IT",
            "FOC - Software Engineering"
        )
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun validateFacultyEmail(email: String): String? {
        val clean = email.trim().lowercase()
        if (!clean.endsWith("@iiu.edu.pk") || clean.substringBefore("@").isBlank()) {
            return "Access restricted. Only official @iiu.edu.pk faculty emails are allowed."
        }
        return null
    }

    fun registerAccount(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        role: FacultyRole
    ): Result<String> {
        val cleanEmail = email.trim().lowercase()
        val emailError = validateFacultyEmail(cleanEmail)
        if (emailError != null) return Result.failure(IllegalArgumentException(emailError))

        val existing = getAccount(cleanEmail)
        if (existing != null && existing.isVerified) {
            return Result.failure(IllegalStateException("An account with this email already exists. Please sign in."))
        }

        val account = FacultyAccount(
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            email = cleanEmail,
            passwordHash = hashPassword(password),
            isVerified = false,
            role = role
        )
        saveAccount(account)

        val otp = generateAndStoreOtp(cleanEmail)
        return Result.success(otp)
    }

    fun verifyOtp(email: String, enteredOtp: String): Boolean {
        val cleanEmail = email.trim().lowercase()
        val expectedOtp = prefs.getString("otp_$cleanEmail", null)
        val expiry = prefs.getLong("otp_exp_$cleanEmail", 0L)

        if (expectedOtp != null && expectedOtp == enteredOtp.trim() && System.currentTimeMillis() <= expiry) {
            val account = getAccount(cleanEmail) ?: return false
            saveAccount(account.copy(isVerified = true))
            prefs.edit()
                .remove("otp_$cleanEmail")
                .remove("otp_exp_$cleanEmail")
                .putString(KEY_ACTIVE_EMAIL, cleanEmail)
                .apply()
            return true
        }
        return false
    }

    fun resendOtp(email: String): String {
        return generateAndStoreOtp(email.trim().lowercase())
    }

    fun signIn(email: String, password: String): SignInResult {
        val cleanEmail = email.trim().lowercase()
        val emailError = validateFacultyEmail(cleanEmail)
        if (emailError != null) return SignInResult.Error(emailError)

        val account = getAccount(cleanEmail)
            ?: return SignInResult.Error("No faculty account found for this email. Please sign up first.")

        if (account.passwordHash != hashPassword(password)) {
            return SignInResult.Error("Incorrect password. Please try again.")
        }

        if (!account.isVerified) {
            val newOtp = generateAndStoreOtp(cleanEmail)
            return SignInResult.NeedsOtpVerification(account.email, newOtp)
        }

        prefs.edit().putString(KEY_ACTIVE_EMAIL, cleanEmail).apply()
        return SignInResult.Success(account)
    }

    fun getLoggedInAccount(): FacultyAccount? {
        val email = prefs.getString(KEY_ACTIVE_EMAIL, null) ?: return null
        val account = getAccount(email)
        return if (account != null && account.isVerified) account else null
    }

    fun signOut() {
        prefs.edit().remove(KEY_ACTIVE_EMAIL).apply()
    }

    private fun generateAndStoreOtp(cleanEmail: String): String {
        val otp = Random.nextInt(100000, 999999).toString()
        val tenMinutesFromNow = System.currentTimeMillis() + (10 * 60 * 1000L)
        prefs.edit()
            .putString("otp_$cleanEmail", otp)
            .putLong("otp_exp_$cleanEmail", tenMinutesFromNow)
            .apply()
        return otp
    }

    private fun saveAccount(account: FacultyAccount) {
        prefs.edit()
            .putString("fn_${account.email}", account.firstName)
            .putString("ln_${account.email}", account.lastName)
            .putString("pw_${account.email}", account.passwordHash)
            .putBoolean("ver_${account.email}", account.isVerified)
            .putString("role_${account.email}", account.role.name)
            .apply()
    }

    private fun getAccount(cleanEmail: String): FacultyAccount? {
        val fn = prefs.getString("fn_$cleanEmail", null) ?: return null
        val ln = prefs.getString("ln_$cleanEmail", "") ?: ""
        val pw = prefs.getString("pw_$cleanEmail", null) ?: return null
        val ver = prefs.getBoolean("ver_$cleanEmail", false)
        val roleStr = prefs.getString("role_$cleanEmail", FacultyRole.INVIGILATOR.name)
        val role = try {
            FacultyRole.valueOf(roleStr ?: FacultyRole.INVIGILATOR.name)
        } catch (e: Exception) {
            FacultyRole.INVIGILATOR
        }
        return FacultyAccount(fn, ln, cleanEmail, pw, ver, role)
    }

    private fun hashPassword(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

sealed class SignInResult {
    data class Success(val account: FacultyAccount) : SignInResult()
    data class NeedsOtpVerification(val email: String, val generatedOtp: String) : SignInResult()
    data class Error(val message: String) : SignInResult()
}