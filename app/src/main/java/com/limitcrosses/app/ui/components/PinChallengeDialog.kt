package com.limitcrosses.app.ui.components

import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limitcrosses.app.ui.theme.*

/**
 * Reusable PIN & System BiometricPrompt challenge dialog protecting sensitive Limit Crosses
 * controls (optional app opt-out, Bedtime Lock disable, Sub-Caps, and Admin Settings).
 */
@Composable
fun PinChallengeDialog(
    title: String = "Unlock Protected Control",
    subtitle: String = "Enter your 4-digit Security PIN or verify with Fingerprint to continue.",
    biometricEnabled: Boolean = true,
    onVerifyPin: (String) -> Boolean,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val launchBiometric: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val cancellation = CancellationSignal()
                val prompt = BiometricPrompt.Builder(context)
                    .setTitle(title)
                    .setSubtitle("Verify your identity to modify restricted policies")
                    .setNegativeButton(
                        "Use PIN",
                        context.mainExecutor
                    ) { _, _ -> }
                    .build()

                prompt.authenticate(
                    cancellation,
                    context.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onUnlocked()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED &&
                                errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                            ) {
                                errorMsg = errString?.toString() ?: "Biometric unavailable; enter PIN."
                            }
                        }
                    }
                )
            } catch (_: Exception) {
                errorMsg = "Biometric prompt unavailable; enter your 4-digit PIN."
            }
        } else {
            errorMsg = "Fingerprint requires Android 9+; enter your 4-digit PIN."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = CosmicPrimary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, color = CosmicTextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CosmicTextSecondary)
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it },
                    label = { Text("Security PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = CosmicDanger, style = MaterialTheme.typography.labelSmall)
                }
                if (biometricEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    OutlinedButton(
                        onClick = launchBiometric,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CosmicSecondary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CosmicSecondary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unlock with Fingerprint", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onVerifyPin(pinInput)) {
                        onUnlocked()
                    } else {
                        errorMsg = "Incorrect PIN. Please try again."
                        pinInput = ""
                    }
                },
                enabled = pinInput.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
            ) {
                Text("Verify PIN", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CosmicTextSecondary)
            }
        }
    )
}
