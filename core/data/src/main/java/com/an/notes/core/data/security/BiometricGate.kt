package com.an.notes.core.data.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Cổng xác thực cho khoá ứng dụng và ghi chú bị khoá.
 * Fail-closed: nếu thiết bị không có khoá màn hình / sinh trắc học thì từ chối mở,
 * không fallback sang "cho qua".
 *
 * Kết hợp [BiometricManager] (kiểm tra cả cờ gộp lẫn từng cờ riêng) và
 * [KeyguardManager.isDeviceSecure] để nhận diện đúng các máy chỉ bật mã PIN /
 * hình vẽ / mật khẩu trên những ROM báo sai ở `canAuthenticate` (ví dụ Motorola).
 *
 * Không chứa chuỗi hiển thị: mọi text do lớp UI truyền vào (đa ngôn ngữ),
 * riêng trường hợp không khả dụng được báo qua [onUnavailable] để UI tự dịch.
 */
object BiometricGate {

    private const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL

    private const val STRONG_AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL

    internal sealed interface AuthStrategy {
        data class Prompt(val authenticators: Int) : AuthStrategy
        data object KeyguardIntent : AuthStrategy
        data object Unavailable : AuthStrategy
    }

    internal fun resolveAuthStrategy(
        sdkInt: Int,
        combinedWeakResult: Int,
        combinedStrongResult: Int,
        bioWeakResult: Int,
        bioStrongResult: Int,
        deviceCredentialResult: Int,
        keyguardSecure: Boolean,
    ): AuthStrategy {
        val ok = BiometricManager.BIOMETRIC_SUCCESS
        val hasCombinedWeak = combinedWeakResult == ok
        val hasCombinedStrong = combinedStrongResult == ok
        val hasBioWeak = bioWeakResult == ok
        val hasBioStrong = bioStrongResult == ok
        val hasCred = deviceCredentialResult == ok

        return when {
            hasCombinedWeak -> AuthStrategy.Prompt(AUTHENTICATORS)
            hasCombinedStrong -> AuthStrategy.Prompt(STRONG_AUTHENTICATORS)
            hasBioWeak && (hasCred || keyguardSecure) -> AuthStrategy.Prompt(AUTHENTICATORS)
            hasBioStrong && (hasCred || keyguardSecure) -> AuthStrategy.Prompt(STRONG_AUTHENTICATORS)
            hasCred && sdkInt >= Build.VERSION_CODES.R ->
                AuthStrategy.Prompt(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            hasCred && keyguardSecure -> AuthStrategy.KeyguardIntent
            hasBioWeak -> AuthStrategy.Prompt(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            hasBioStrong -> AuthStrategy.Prompt(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            keyguardSecure -> AuthStrategy.KeyguardIntent
            else -> AuthStrategy.Unavailable
        }
    }

    internal fun isCredentialFallbackError(errorCode: Int): Boolean = when (errorCode) {
        BiometricPrompt.ERROR_HW_UNAVAILABLE,
        BiometricPrompt.ERROR_HW_NOT_PRESENT,
        BiometricPrompt.ERROR_NO_BIOMETRICS,
        BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL,
        BiometricPrompt.ERROR_UNABLE_TO_PROCESS,
        BiometricPrompt.ERROR_SECURITY_UPDATE_REQUIRED,
        BiometricPrompt.ERROR_VENDOR -> true
        else -> false
    }

    private fun isDeviceSecure(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return runCatching { km.isDeviceSecure }.getOrDefault(false)
    }

    private fun currentStrategy(context: Context): AuthStrategy {
        val bm = BiometricManager.from(context)
        return resolveAuthStrategy(
            sdkInt = Build.VERSION.SDK_INT,
            combinedWeakResult = safeCanAuthenticate(bm, AUTHENTICATORS),
            combinedStrongResult = safeCanAuthenticate(bm, STRONG_AUTHENTICATORS),
            bioWeakResult = safeCanAuthenticate(bm, BiometricManager.Authenticators.BIOMETRIC_WEAK),
            bioStrongResult = safeCanAuthenticate(bm, BiometricManager.Authenticators.BIOMETRIC_STRONG),
            deviceCredentialResult = safeCanAuthenticate(bm, BiometricManager.Authenticators.DEVICE_CREDENTIAL),
            keyguardSecure = isDeviceSecure(context),
        )
    }

    private fun safeCanAuthenticate(bm: BiometricManager, authenticators: Int): Int =
        runCatching { bm.canAuthenticate(authenticators) }
            .getOrDefault(BiometricManager.BIOMETRIC_STATUS_UNKNOWN)

    fun isAvailable(context: Context): Boolean =
        currentStrategy(context) !is AuthStrategy.Unavailable

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onUnavailable: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (activity.isFinishing || activity.isDestroyed) return

        when (val strategy = currentStrategy(activity)) {
            is AuthStrategy.Unavailable -> onUnavailable()
            is AuthStrategy.KeyguardIntent -> launchDeviceCredentialFallback(
                activity = activity,
                title = title,
                subtitle = subtitle,
                onSuccess = onSuccess,
                onUnavailable = onUnavailable,
            )
            is AuthStrategy.Prompt -> launchBiometricPrompt(
                activity = activity,
                authenticators = strategy.authenticators,
                title = title,
                subtitle = subtitle,
                onSuccess = onSuccess,
                onUnavailable = onUnavailable,
                onError = onError,
            )
        }
    }

    private fun launchBiometricPrompt(
        activity: FragmentActivity,
        authenticators: Int,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onUnavailable: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (isCredentialFallbackError(errorCode) && isDeviceSecure(activity)) {
                    launchDeviceCredentialFallback(
                        activity = activity,
                        title = title,
                        subtitle = subtitle,
                        onSuccess = onSuccess,
                        onUnavailable = { onError(errString.toString()) },
                    )
                    return
                }
                // errString do hệ thống cung cấp theo ngôn ngữ thiết bị.
                onError(errString.toString())
            }
        }

        // androidx.biometric 1.1.0 chỉ có constructor (FragmentActivity, callback);
        // callback luôn được gọi trên main thread nên không cần Executor.
        val prompt = BiometricPrompt(activity, callback)

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)

        val includesBiometric = (authenticators and BiometricManager.Authenticators.BIOMETRIC_WEAK) != 0 ||
            (authenticators and BiometricManager.Authenticators.BIOMETRIC_STRONG) != 0
        if (includesBiometric) {
            builder.setConfirmationRequired(false)
        }

        try {
            prompt.authenticate(builder.build())
        } catch (_: Throwable) {
            if (isDeviceSecure(activity)) {
                launchDeviceCredentialFallback(
                    activity = activity,
                    title = title,
                    subtitle = subtitle,
                    onSuccess = onSuccess,
                    onUnavailable = onUnavailable,
                )
            } else {
                onUnavailable()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun launchDeviceCredentialFallback(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onUnavailable: () -> Unit,
    ) {
        if (activity.isFinishing || activity.isDestroyed) return
        val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km == null || !runCatching { km.isDeviceSecure }.getOrDefault(false)) {
            onUnavailable()
            return
        }
        val intent = runCatching { km.createConfirmDeviceCredentialIntent(title, subtitle) }.getOrNull()
        if (intent == null) {
            onUnavailable()
            return
        }

        val key = "vnotes_device_credential_${System.nanoTime()}"
        var launcher: ActivityResultLauncher<Intent>? = null
        var cleaned = false
        val destroyObserver = object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                if (!cleaned) {
                    cleaned = true
                    launcher?.unregister()
                    owner.lifecycle.removeObserver(this)
                }
            }
        }
        fun cleanup() {
            if (!cleaned) {
                cleaned = true
                launcher?.unregister()
                activity.lifecycle.removeObserver(destroyObserver)
            }
        }

        activity.lifecycle.addObserver(destroyObserver)
        launcher = activity.activityResultRegistry.register(
            key,
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            cleanup()
            if (result.resultCode == Activity.RESULT_OK) {
                onSuccess()
            }
        }
        try {
            launcher.launch(intent)
        } catch (_: Throwable) {
            cleanup()
            onUnavailable()
        }
    }
}

