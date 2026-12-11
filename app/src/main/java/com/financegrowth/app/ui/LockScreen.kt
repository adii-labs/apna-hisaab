package com.financegrowth.app.ui

import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.financegrowth.app.ui.theme.BrandBlue
import com.financegrowth.app.ui.theme.BrandBlueDeep
import com.financegrowth.app.ui.theme.IncomeGreen
import com.financegrowth.app.util.LocalStrings

@Composable
fun LockScreen(
    expectedPin: String,
    biometricEnabled: Boolean,
    onUnlocked: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }

    fun verifyOnTick() {
        if (enteredPin.isEmpty()) {
            errorText = s.enterPinHint
            return
        }
        if (enteredPin == expectedPin) {
            onUnlocked()
        } else {
            errorText = s.wrongPin
            enteredPin = ""
        }
    }

    fun launchBiometric() {
        val activity = context as? FragmentActivity ?: return
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(s.appLockedTitle)
            .setSubtitle(s.useFingerprint)
            .setNegativeButtonText(s.cancel)
            .build()
        prompt.authenticate(info)
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) {
            launchBiometric()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(BrandBlue, BrandBlueDeep))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = s.appLockedTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = s.enterPinSub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(26.dp))

                DynamicPinDotsBox(
                    pinLength = enteredPin.length,
                    hint = s.enterPinHint,
                    hasError = errorText.isNotEmpty()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.height(20.dp)
                )

                if (biometricEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { launchBiometric() },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = BrandBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.useFingerprint)
                    }
                }
            }

            BuiltInPinKeypad(
                onDigit = { d ->
                    errorText = ""
                    if (enteredPin.length < 10) enteredPin += d
                },
                onBackspace = {
                    errorText = ""
                    if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                },
                onSubmit = { verifyOnTick() }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun PinSetupDialog(
    existingPin: String? = null,
    onDismiss: () -> Unit,
    onPinConfirmed: (String) -> Unit
) {
    val s = LocalStrings.current
    val needsOldPin = !existingPin.isNullOrEmpty()
    var step by remember { mutableIntStateOf(if (needsOldPin) 0 else 1) }
    var firstPin by remember { mutableStateOf("") }
    var currentInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }

    fun handleTick() {
        when (step) {
            0 -> {
                if (currentInput == existingPin) {
                    currentInput = ""
                    errorText = ""
                    step = 1
                } else {
                    errorText = s.wrongPin
                    currentInput = ""
                }
            }
            1 -> {
                if (currentInput.length < 4) {
                    errorText = s.pinTooShort
                    return
                }
                firstPin = currentInput
                currentInput = ""
                errorText = ""
                step = 2
            }
            else -> {
                if (currentInput == firstPin) {
                    onPinConfirmed(firstPin)
                } else {
                    errorText = s.pinMismatch
                    currentInput = ""
                    firstPin = ""
                    step = 1
                }
            }
        }
    }

    val titleText = when (step) {
        0 -> s.enterOldPinTitle
        1 -> s.setPinTitle
        else -> s.confirmPinTitle
    }
    val subText = if (step == 0) s.enterOldPinSub else s.enterPinSub

    PinDialogShell(
        title = titleText,
        subtitle = subText,
        pinLength = currentInput.length,
        errorText = errorText,
        onDismiss = onDismiss,
        onDigit = { d ->
            errorText = ""
            if (currentInput.length < 10) currentInput += d
        },
        onBackspace = {
            errorText = ""
            if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
        },
        onSubmit = { handleTick() }
    )
}

/**
 * Single-step current PIN verification dialog (used before disabling App Lock in Settings).
 */
@Composable
fun VerifyPinDialog(
    expectedPin: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    val s = LocalStrings.current
    var currentInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }

    PinDialogShell(
        title = s.enterOldPinTitle,
        subtitle = subtitle,
        pinLength = currentInput.length,
        errorText = errorText,
        onDismiss = onDismiss,
        onDigit = { d ->
            errorText = ""
            if (currentInput.length < 10) currentInput += d
        },
        onBackspace = {
            errorText = ""
            if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
        },
        onSubmit = {
            if (currentInput == expectedPin) {
                onVerified()
            } else {
                errorText = s.wrongPin
                currentInput = ""
            }
        }
    )
}

@Composable
private fun PinDialogShell(
    title: String,
    subtitle: String,
    pinLength: Int,
    errorText: String,
    onDismiss: () -> Unit,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit
) {
    val s = LocalStrings.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = s.cancel)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(26.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Spacer(modifier = Modifier.height(18.dp))

                DynamicPinDotsBox(
                    pinLength = pinLength,
                    hint = s.enterPinHint,
                    hasError = errorText.isNotEmpty()
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.height(18.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                BuiltInPinKeypad(
                    onDigit = onDigit,
                    onBackspace = onBackspace,
                    onSubmit = onSubmit
                )
            }
        }
    }
}

@Composable
private fun DynamicPinDotsBox(
    pinLength: Int,
    hint: String,
    hasError: Boolean
) {
    val borderColor = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (pinLength == 0) {
            Text(
                text = hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(pinLength) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(BrandBlue)
                    )
                }
            }
        }
    }
}

@Composable
private fun BuiltInPinKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("DEL", "0", "OK")
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { key ->
                    val bg = when (key) {
                        "OK" -> IncomeGreen
                        "DEL" -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    }
                    Box(
                        modifier = Modifier
                            .width(82.dp)
                            .height(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .clickable {
                                when (key) {
                                    "DEL" -> onBackspace()
                                    "OK" -> onSubmit()
                                    else -> onDigit(key)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when (key) {
                            "DEL" -> Icon(
                                Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            "OK" -> Icon(
                                Icons.Default.Check,
                                contentDescription = "Confirm",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                            else -> Text(
                                text = key,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
