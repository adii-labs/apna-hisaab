package com.merakharch.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.merakharch.app.data.ThemeMode
import com.merakharch.app.data.UserSettings
import com.merakharch.app.util.Formatters

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onThemeChange: (ThemeMode) -> Unit,
    onBudgetSave: (Double) -> Unit,
    onAppLockChange: (Boolean, String?) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onSmsAutoReadChange: (Boolean) -> Unit,
    onExportSeparateBackup: (Uri) -> Unit,
    onRestoreBackupReplace: (Uri) -> Unit
) {
    val context = LocalContext.current

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showPasscodeDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val canUseBiometric = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    // Export separate backup file
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportSeparateBackup(uri)
    }

    // Pick backup file to replace & restore
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    // Runtime SMS permissions
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.RECEIVE_SMS] == true
        if (granted) {
            onSmsAutoReadChange(true)
        } else {
            onSmsAutoReadChange(false)
            Toast.makeText(context, "SMS अनुमति नहीं मिली।", Toast.LENGTH_SHORT).show()
        }
    }

    // Confirm Replace Restore Dialog
    if (pendingRestoreUri != null) {
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("बैकअप रीस्टोर करें?", fontWeight = FontWeight.Bold) },
            text = {
                Text("यह नया बैकअप आपके मौजूदा डेटा को हटाकर उसकी जगह ले लेगा। क्या आप आगे बढ़ना चाहते हैं?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri?.let { onRestoreBackupReplace(it) }
                        pendingRestoreUri = null
                    }
                ) { Text("हाँ, रीस्टोर करें", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) { Text("रद्द करें") }
            }
        )
    }

    // Budget Dialog
    if (showBudgetDialog) {
        var input by remember {
            mutableStateOf(
                if (settings.monthlyBudget > 0) settings.monthlyBudget.toLong().toString() else ""
            )
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("मासिक बजट सीमा", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter { ch -> ch.isDigit() } },
                    label = { Text("सीमा (₹)") },
                    placeholder = { Text("जैसे: 15000 (0 = हटाएं)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onBudgetSave(input.toDoubleOrNull() ?: 0.0)
                        showBudgetDialog = false
                    }
                ) { Text("सेव करें", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text("रद्द करें") }
            }
        )
    }

    // Flexible Passcode Dialog (any length, digits or letters)
    if (showPasscodeDialog) {
        var pass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var showChars by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showPasscodeDialog = false },
            title = { Text("ऐप पासवर्ड / PIN सेट करें", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "आप कितने भी अंक या अक्षर (अक्षर + नंबर) रख सकते हैं।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it; err = "" },
                        label = { Text("नया PIN या पासवर्ड") },
                        singleLine = true,
                        visualTransformation = if (showChars) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showChars = !showChars }) {
                                Icon(
                                    if (showChars) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        }
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it; err = "" },
                        label = { Text("दोबारा लिखें") },
                        singleLine = true,
                        visualTransformation = if (showChars) VisualTransformation.None else PasswordVisualTransformation()
                    )
                    if (err.isNotEmpty()) {
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            pass.length < 2 -> err = "कम से कम 2 अक्षर या अंक लिखें।"
                            pass != confirmPass -> err = "दोनों एक जैसे नहीं हैं।"
                            else -> {
                                onAppLockChange(true, pass)
                                showPasscodeDialog = false
                            }
                        }
                    }
                ) { Text("सेव करें", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showPasscodeDialog = false }) { Text("रद्द करें") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Section 1: Display & Preferences
        item {
            SettingsGroup(title = "डिस्प्ले और बजट") {
                // Theme Row with 3 clean icons (System / Sun / Moon)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text("थीम", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }

                    // 3-Icon Theme Switch Pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ThemeIconButton(
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            icon = Icons.Default.PhoneAndroid,
                            contentDescription = "सिस्टम",
                            onClick = { onThemeChange(ThemeMode.SYSTEM) }
                        )
                        ThemeIconButton(
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            icon = Icons.Default.LightMode,
                            contentDescription = "लाइट",
                            onClick = { onThemeChange(ThemeMode.LIGHT) }
                        )
                        ThemeIconButton(
                            selected = settings.themeMode == ThemeMode.DARK,
                            icon = Icons.Default.DarkMode,
                            contentDescription = "डार्क",
                            onClick = { onThemeChange(ThemeMode.DARK) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsClickableRow(
                    icon = Icons.Default.Savings,
                    title = "मासिक बजट चेतावनी",
                    subtitle = if (settings.monthlyBudget > 0) {
                        "सीमा: ${Formatters.formatRupee(settings.monthlyBudget)}"
                    } else {
                        "कोई सीमा सेट नहीं"
                    },
                    onClick = { showBudgetDialog = true }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsSwitchRow(
                    icon = Icons.Default.Sms,
                    title = "बैंक / UPI SMS ऑटो-रीड",
                    subtitle = "100% ऑफलाइन • सही बैंक सोर्स अपने आप पहचानेगा",
                    checked = settings.smsAutoReadEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECEIVE_SMS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                onSmsAutoReadChange(true)
                            } else {
                                smsPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.RECEIVE_SMS,
                                        Manifest.permission.READ_SMS
                                    )
                                )
                            }
                        } else {
                            onSmsAutoReadChange(false)
                        }
                    }
                )
            }
        }

        // Section 2: Security (Flexible Lock + Biometric)
        item {
            SettingsGroup(title = "सुरक्षा (ऐप लॉक)") {
                SettingsSwitchRow(
                    icon = Icons.Default.Lock,
                    title = "ऐप लॉक",
                    subtitle = "कोई भी PIN या पासवर्ड सेट करें",
                    checked = settings.appLockEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            if (settings.appPasscode.length >= 2) {
                                onAppLockChange(true, null)
                            } else {
                                showPasscodeDialog = true
                            }
                        } else {
                            onAppLockChange(false, null)
                        }
                    }
                )

                if (settings.appLockEnabled) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsClickableRow(
                        icon = Icons.Default.Key,
                        title = "PIN / पासवर्ड बदलें",
                        subtitle = "अंक या अक्षर — अपनी मर्ज़ी से",
                        onClick = { showPasscodeDialog = true }
                    )

                    if (canUseBiometric) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            icon = Icons.Default.Fingerprint,
                            title = "फिंगरप्रिंट / फेस अनलॉक",
                            subtitle = "बायोमेट्रिक से तुरंत खोलें",
                            checked = settings.biometricEnabled,
                            onCheckedChange = onBiometricChange
                        )
                    }
                }
            }
        }

        // Section 3: Fixed Auto-Backup + 2 Manual Buttons
        item {
            SettingsGroup(title = "बैकअप और रीस्टोर") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "ऑटो-बैकअप चालू है",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Documents/MeraKharch • अंतिम: ${Formatters.formatDateTime(settings.lastBackupTime)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsClickableRow(
                    icon = Icons.Default.Download,
                    title = "अलग बैकअप सेव करें",
                    subtitle = "फोन या ड्राइव में अलग फाइल बनाएं",
                    onClick = {
                        exportLauncher.launch("MeraKharch_Backup_${System.currentTimeMillis()}.json")
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsClickableRow(
                    icon = Icons.Default.Restore,
                    title = "दूसरा बैकअप डालें (रीस्टोर)",
                    subtitle = "पुराना डेटा हटाकर चुनी गई फाइल से लोड करें",
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "*/*"))
                    }
                )
            }
        }
    }
}

@Composable
private fun ThemeIconButton(
    selected: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
