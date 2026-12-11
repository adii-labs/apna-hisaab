package com.financegrowth.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financegrowth.app.R
import com.financegrowth.app.data.AppLang
import com.financegrowth.app.data.ThemeMode
import com.financegrowth.app.data.UserSettings
import com.financegrowth.app.ui.theme.BrandBlue
import com.financegrowth.app.ui.theme.ExpenseRed
import com.financegrowth.app.ui.theme.UdhaarPurple
import com.financegrowth.app.util.Formatters
import com.financegrowth.app.util.LocalStrings

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLang) -> Unit,
    onOpenBudgetDialog: () -> Unit,
    onSetAppLock: (Boolean, String?) -> Unit,
    onSetBiometric: (Boolean) -> Unit
) {
    val s = LocalStrings.current
    var showCreatePinDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showVerifyToDisableDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Display & Budget Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = s.sectionDisplayBudget,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeTile(
                        label = s.themeSystem,
                        icon = Icons.Default.PhoneAndroid,
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetThemeMode(ThemeMode.SYSTEM) }
                    )
                    ThemeTile(
                        label = s.themeLight,
                        icon = Icons.Default.LightMode,
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetThemeMode(ThemeMode.LIGHT) }
                    )
                    ThemeTile(
                        label = s.themeDark,
                        icon = Icons.Default.DarkMode,
                        selected = settings.themeMode == ThemeMode.DARK,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetThemeMode(ThemeMode.DARK) }
                    )
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Column {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = BrandBlue)
                                Text(s.languageLabel, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LanguagePill(
                                    label = "English",
                                    selected = settings.appLang == AppLang.EN,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSetLanguage(AppLang.EN) }
                                )
                                LanguagePill(
                                    label = "हिन्दी (Hindi)",
                                    selected = settings.appLang == AppLang.HI,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSetLanguage(AppLang.HI) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        SettingsClickRow(
                            icon = Icons.Default.AccountBalanceWallet,
                            iconTint = UdhaarPurple,
                            title = s.monthlyBudgetLimit,
                            subtitle = if (settings.monthlyBudget > 0.0) Formatters.formatRupee(settings.monthlyBudget) else s.noLimitSet,
                            onClick = onOpenBudgetDialog
                        )
                    }
                }
            }
        }

        // 2. Security Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = s.sectionSecurity,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Column {
                        SettingsSwitchRow(
                            icon = Icons.Default.Lock,
                            iconTint = BrandBlue,
                            title = s.appLock,
                            subtitle = s.appLockSub,
                            checked = settings.appLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    if (settings.appPasscode.isBlank()) {
                                        showCreatePinDialog = true
                                    } else {
                                        onSetAppLock(true, null)
                                    }
                                } else {
                                    if (settings.appPasscode.isNotBlank()) {
                                        showVerifyToDisableDialog = true
                                    } else {
                                        onSetAppLock(false, null)
                                    }
                                }
                            }
                        )

                        if (settings.appLockEnabled && settings.appPasscode.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                            SettingsClickRow(
                                icon = Icons.Default.Key,
                                iconTint = Color(0xFFF59E0B),
                                title = s.changePin,
                                subtitle = s.changePinSub,
                                onClick = { showChangePinDialog = true }
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                            SettingsSwitchRow(
                                icon = Icons.Default.Fingerprint,
                                iconTint = UdhaarPurple,
                                title = s.fingerprintUnlock,
                                subtitle = s.fingerprintSub,
                                checked = settings.biometricEnabled,
                                onCheckedChange = onSetBiometric
                            )
                        }
                    }
                }
            }
        }

        // 3. About Finance Growth (ALWAYS in English regardless of selected app language)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                SettingsClickRow(
                    icon = Icons.Default.Info,
                    iconTint = BrandBlue,
                    title = "About Finance Growth",
                    subtitle = "Version 1.0.0 • 100% Offline & Private",
                    onClick = { showAboutDialog = true }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showCreatePinDialog) {
        PinSetupDialog(
            existingPin = null,
            onDismiss = { showCreatePinDialog = false },
            onPinConfirmed = { newPin ->
                onSetAppLock(true, newPin)
                showCreatePinDialog = false
            }
        )
    }

    if (showChangePinDialog) {
        PinSetupDialog(
            existingPin = settings.appPasscode,
            onDismiss = { showChangePinDialog = false },
            onPinConfirmed = { newPin ->
                onSetAppLock(true, newPin)
                showChangePinDialog = false
            }
        )
    }

    if (showVerifyToDisableDialog) {
        VerifyPinDialog(
            expectedPin = settings.appPasscode,
            subtitle = s.verifyToDisableLock,
            onDismiss = { showVerifyToDisableDialog = false },
            onVerified = {
                showVerifyToDisableDialog = false
                onSetAppLock(false, null)
            }
        )
    }

    // About Dialog — STRICTLY IN ENGLISH regardless of Hindi/English selection
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_app_logo),
                        contentDescription = "Finance Growth",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column {
                        Text("Finance Growth", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                        Text(
                            "Version 1.0.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Finance Growth is a fast, lightweight, 100% offline personal finance and Udhaar (Len-Den) manager.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• Multi-source tracking (Banks, Cash, UPI) & bank-to-bank transfers\n" +
                            "• Today, Monthly & All-Time summaries with 1-tap privacy hide mode\n" +
                            "• Separate Udhaar (Len-Den) tracker with smart due reminders & sharing\n" +
                            "• Multi-month, single-day, date-range filters, month grouping, sorting & PDF export\n" +
                            "• Long-press multi-select delete with optional source balance update\n" +
                            "• Built-in PIN & Fingerprint lock with auto-lock on background\n" +
                            "• Zero internet, zero ads, zero SMS or storage permissions — your data stays strictly on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun MonthlyBudgetDialog(
    currentBudget: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val s = LocalStrings.current
    var text by remember {
        mutableStateOf(
            if (currentBudget > 0.0) {
                if (currentBudget % 1.0 == 0.0) currentBudget.toLong().toString() else currentBudget.toString()
            } else ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text(s.setMonthlyBudgetTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = s.setMonthlyBudgetSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        val cleaned = input.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) text = cleaned
                    },
                    label = { Text(s.amountLabel) },
                    placeholder = { Text("30000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf("10000" to "₹10K", "20000" to "₹20K", "30000" to "₹30K", "50000" to "₹50K")
                    presets.forEach { (value, label) ->
                        FilterChip(
                            selected = text == value,
                            onClick = { text = value },
                            label = { Text(label, fontSize = 11.5.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(text.toDoubleOrNull() ?: 0.0)
                    onDismiss()
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White)
            ) {
                Text(s.setBudgetBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (currentBudget > 0.0) {
                    TextButton(
                        onClick = { onSave(0.0); onDismiss() },
                        colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                    ) {
                        Text(s.clearFilters)
                    }
                }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        }
    )
}

@Composable
private fun ThemeTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) BrandBlue else MaterialTheme.colorScheme.surface
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    val borderColor = if (selected) BrandBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
        Text(text = label, color = fg, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LanguagePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) BrandBlue else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun SettingsClickRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
