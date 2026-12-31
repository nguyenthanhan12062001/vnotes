package com.an.notes.core.data.security

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BiometricGateTest {

    private val ok = BiometricManager.BIOMETRIC_SUCCESS
    private val noneEnrolled = BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED
    private val noHardware = BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE
    private val hwUnavailable = BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE
    private val combinedWeak = BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    private val combinedStrong = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL

    @Test
    fun pinOnly_motorolaBugWhereCombinedFails_fallsBackToDeviceCredentialPromptOnApi30Plus() {
        val strategy = BiometricGate.resolveAuthStrategy(
            sdkInt = Build.VERSION_CODES.S,
            combinedWeakResult = noneEnrolled,
            combinedStrongResult = noHardware,
            bioWeakResult = noneEnrolled,
            bioStrongResult = noHardware,
            deviceCredentialResult = ok,
            keyguardSecure = true,
        )
        assertEquals(
            BiometricGate.AuthStrategy.Prompt(BiometricManager.Authenticators.DEVICE_CREDENTIAL),
            strategy,
        )
    }

    @Test
    fun pinOnly_allBiometricManagerChecksFailButKeyguardSecure_usesKeyguardIntent() {
        val strategy = BiometricGate.resolveAuthStrategy(
            sdkInt = Build.VERSION_CODES.S,
            combinedWeakResult = hwUnavailable,
            combinedStrongResult = hwUnavailable,
            bioWeakResult = hwUnavailable,
            bioStrongResult = hwUnavailable,
            deviceCredentialResult = noHardware,
            keyguardSecure = true,
        )
        assertEquals(BiometricGate.AuthStrategy.KeyguardIntent, strategy)
    }

    @Test
    fun pinOnly_onApi29_usesKeyguardIntentInsteadOfDeviceCredentialPrompt() {
        val strategy = BiometricGate.resolveAuthStrategy(
            sdkInt = Build.VERSION_CODES.Q,
            combinedWeakResult = noneEnrolled,
            combinedStrongResult = noneEnrolled,
            bioWeakResult = noneEnrolled,
            bioStrongResult = noneEnrolled,
            deviceCredentialResult = ok,
            keyguardSecure = true,
        )
        assertEquals(BiometricGate.AuthStrategy.KeyguardIntent, strategy)
    }

    @Test
    fun standardBiometricAndCredential_prefersCombinedWeakPrompt() {
        val strategy = BiometricGate.resolveAuthStrategy(
            sdkInt = Build.VERSION_CODES.S,
            combinedWeakResult = ok,
            combinedStrongResult = ok,
            bioWeakResult = ok,
            bioStrongResult = ok,
            deviceCredentialResult = ok,
            keyguardSecure = true,
        )
        assertEquals(BiometricGate.AuthStrategy.Prompt(combinedWeak), strategy)
    }

    @Test
    fun strongCombinedOnly_usesStrongCombinedPrompt() {
        val strategy = BiometricGate.resolveAuthStrategy(
            sdkInt = Build.VERSION_CODES.S,
            combinedWeakResult = hwUnavailable,
            combinedStrongResult = ok,
            bioWeakResult = hwUnavailable,
            bioStrongResult = ok,
            deviceCredentialResult = ok,
            keyguardSecure = true,
        )
        assertEquals(BiometricGate.AuthStrategy.Prompt(combinedStrong), strategy)
    }

    @Test
    fun noLockScreenAnywhere_isFailClosedUnavailable() {
        val strategy = BiometricGate.resolveAuthStrategy(
            sdkInt = Build.VERSION_CODES.S,
            combinedWeakResult = noneEnrolled,
            combinedStrongResult = noneEnrolled,
            bioWeakResult = noneEnrolled,
            bioStrongResult = noneEnrolled,
            deviceCredentialResult = noneEnrolled,
            keyguardSecure = false,
        )
        assertEquals(BiometricGate.AuthStrategy.Unavailable, strategy)
    }

    @Test
    fun credentialFallbackErrorCodes_doNotFallbackOnUserCancel() {
        assertTrue(BiometricGate.isCredentialFallbackError(BiometricPrompt.ERROR_NO_BIOMETRICS))
        assertTrue(BiometricGate.isCredentialFallbackError(BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL))
        assertTrue(BiometricGate.isCredentialFallbackError(BiometricPrompt.ERROR_HW_UNAVAILABLE))
        assertTrue(BiometricGate.isCredentialFallbackError(BiometricPrompt.ERROR_HW_NOT_PRESENT))
        assertFalse(BiometricGate.isCredentialFallbackError(BiometricPrompt.ERROR_USER_CANCELED))
        assertFalse(BiometricGate.isCredentialFallbackError(BiometricPrompt.ERROR_NEGATIVE_BUTTON))
    }
}
