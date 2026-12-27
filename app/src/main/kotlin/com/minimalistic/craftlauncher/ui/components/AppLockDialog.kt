package com.minimalistic.craftlauncher.ui.components

import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.security.MessageDigest

object AppLockSecurity {
    fun hashPin(rawPin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(rawPin.trim().toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(rawPin: String, expectedHash: String): Boolean {
        if (expectedHash.isBlank()) return true
        return hashPin(rawPin) == expectedHash
    }
}

@Composable
fun AppLockVerifyDialog(
    appLabel: String,
    hasPinConfigured: Boolean,
    useBiometric: Boolean,
    onVerifyPin: (String) -> Boolean,
    onBiometricSuccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val triggerBiometric: () -> Unit = remember(context, appLabel, useBiometric) {
        {
            if (useBiometric && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                promptPlatformBiometric(
                    context = context,
                    title = "Unlock $appLabel",
                    subtitle = "Private Space App Lock",
                    onSuccess = onBiometricSuccess,
                    onError = { msg -> errorMsg = msg },
                )
            }
        }
    }

    LaunchedEffect(useBiometric, appLabel) {
        if (useBiometric && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            triggerBiometric()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                text = "Locked · $appLabel",
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasPinConfigured) {
                        "Enter your local App Lock PIN or authenticate with biometrics."
                    } else {
                        "Verify with biometrics or tap UNLOCK (set a PIN in Settings → App Lock)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (hasPinConfigured) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it.filter { ch -> ch.isDigit() }.take(8)
                            errorMsg = null
                        },
                        singleLine = true,
                        label = { Text("Enter PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!onVerifyPin(pinInput)) {
                                    errorMsg = "Incorrect PIN"
                                }
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                errorMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (useBiometric && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    Surface(
                        onClick = triggerBiometric,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "USE FINGERPRINT / FACE UNLOCK",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (!hasPinConfigured) {
                        onBiometricSuccess()
                    } else if (!onVerifyPin(pinInput)) {
                        errorMsg = "Incorrect PIN"
                    }
                },
            ) {
                Text("UNLOCK", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
fun AppLockPinSetupDialog(
    hasExistingPin: Boolean,
    onSavePin: (String) -> Unit,
    onClearPin: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                text = if (hasExistingPin) "Update App Lock PIN" else "Set Private Space PIN",
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Stored locally via SHA-256 hash — works offline alongside Biometrics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pin1,
                    onValueChange = {
                        pin1 = it.filter { ch -> ch.isDigit() }.take(8)
                        errorMsg = null
                    },
                    singleLine = true,
                    label = { Text("4–8 digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = {
                        pin2 = it.filter { ch -> ch.isDigit() }.take(8)
                        errorMsg = null
                    },
                    singleLine = true,
                    label = { Text("Confirm PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                }
                if (hasExistingPin) {
                    Spacer(modifier = Modifier.height(2.dp))
                    TextButton(
                        onClick = {
                            onClearPin()
                            onDismiss()
                        },
                    ) {
                        Text("REMOVE PIN", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        pin1.length < 4 -> errorMsg = "PIN must be at least 4 digits"
                        pin1 != pin2 -> errorMsg = "PINs do not match"
                        else -> {
                            onSavePin(pin1)
                            onDismiss()
                        }
                    }
                },
            ) {
                Text("SAVE PIN", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

private fun promptPlatformBiometric(
    context: Context,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    runCatching {
        val builder = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setNegativeButton("Use PIN", context.mainExecutor) { _, _ -> }
        }
        val prompt = builder.build()
        prompt.authenticate(
            CancellationSignal(),
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    onError("Biometric not recognized — try PIN")
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) {
                        onError(errString?.toString().orEmpty())
                    }
                }
            },
        )
    }
}
