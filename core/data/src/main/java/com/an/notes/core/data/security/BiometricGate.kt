package com.an.notes.core.data.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity

/**
 * Cổng xác thực cho ghi chú bị khoá. Fail-closed: nếu thiết bị không có
 * khoá màn hình / sinh trắc học thì từ chối mở, không fallback sang "cho qua".
 *
 * Không chứa chuỗi hiển thị: mọi text do lớp UI truyền vào (đa ngôn ngữ),
 * riêng trường hợp không khả dụng được báo qua [onUnavailable] để UI tự dịch.
 */
object BiometricGate {

    private const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun isAvailable(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) ==
            BiometricManager.BIOMETRIC_SUCCESS

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onUnavailable: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!isAvailable(activity)) {
            onUnavailable()
            return
        }

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                // errString do hệ thống cung cấp theo ngôn ngữ thiết bị.
                onError(errString.toString())
            }
        }

        // androidx.biometric 1.1.0 chỉ có constructor (FragmentActivity, callback);
        // callback luôn được gọi trên main thread nên không cần Executor.
        val prompt = BiometricPrompt(activity, callback)

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .setConfirmationRequired(false)
            .build()

        prompt.authenticate(info)
    }
}
