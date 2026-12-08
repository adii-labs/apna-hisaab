package com.merakharch.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
    onBackupFolderPicked: (android.net.Uri) -> Unit,
    onManualBackup: () -> Unit,
    onRestoreFilePicked: (android.net.Uri) -> Unit
) {
    val context = LocalContext.current

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val canUseBiometric = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    // Folder picker for persistent auto-backup
    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onBackupFolderPicked(uri)
        }
    }

    // File picker for restore after reinstall
    val restoreFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onRestoreFilePicked(uri)
        }
    }

    // Runtime SMS permissions launcher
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

    if (showBudgetDialog) {
        var input by remember {
            mutableStateOf(
                if (settings.monthlyBudget > 0) settings.monthlyBudget.toLong().toString() else ""
            )
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("मासिक बजट सेट करें") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter { ch -> ch.isDigit() } },
                    label = { Text("मासिक सीमा (₹)") },
                    placeholder = { Text("जैसे: 15000 (हटाने के लिए 0 लिखें)") },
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
                ) { Text("सेव करें") }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text("रद्द करें") }
            }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("4 अंकों का ऐप PIN सेट करें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 4) pin = it.filter { c -> c.isDigit() } },
                        label = { Text("नया 4 अंकों का PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 4) confirmPin = it.filter { c -> c.isDigit() } },
                        label = { Text("PIN दोबारा लिखें") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    if (pinError.isNotEmpty()) {
                        Text(pinError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            pin.length != 4 -> pinError = "पूरे 4 अंक लिखें।"
                            pin != confirmPin -> pinError = "दोनों PIN एक जैसे नहीं हैं।"
                            else -> {
                                onAppLockChange(true, pin)
                                showPinDialog = false
                            }
                        }
                    }
                ) { Text("सेव करें") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("रद्द करें") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Theme Mode Card
        item {
            SettingsCard(title = "थीम (Dark / Light Mode)", icon = Icons.Default.Palette) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeChange(ThemeMode.SYSTEM) },
                        label = { Text("सिस्टम ऑटो") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeChange(ThemeMode.LIGHT) },
                        label = { Text("लाइट") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeChange(ThemeMode.DARK) },
                        label = { Text("डार्क") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. Monthly Budget Card
        item {
            SettingsCard(title = "मासिक बजट चेतावनी", icon = Icons.Default.Savings) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.monthlyBudget > 0) {
                                "वर्तमान सीमा: ${Formatters.formatRupee(settings.monthlyBudget)}"
                            } else {
                                "कोई मासिक सीमा सेट नहीं है"
                            },
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "80% खर्च होने पर होम स्क्रीन पर चेतावनी दिखेगी।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = { showBudgetDialog = true }) {
                        Text(if (settings.monthlyBudget > 0) "बदलें" else "सेट करें")
                    }
                }
            }
        }

        // 3. Auto-Backup & Restore Card
        item {
            SettingsCard(title = "ऑटो फोन बैकअप और रीस्टोर", icon = Icons.Default.Backup) {
                val configured = settings.backupTreeUri.isNotBlank()
                Text(
                    text = if (configured) {
                        "ऑटो-बैकअप चालू है • अंतिम बैकअप: ${Formatters.formatDateTime(settings.lastBackupTime)}"
                    } else {
                        "फोन का Documents फोल्डर चुनें ताकि ऐप डिलीट होने पर भी आपका डेटा सुरक्षित रहे।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (configured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { backupFolderLauncher.launch(null) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (configured) "फोल्डर बदलें" else "फोल्डर चुनें")
                    }
                    if (configured) {
                        OutlinedButton(
                            onClick = onManualBackup,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("अभी बैकअप")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { restoreFileLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("बैकअप फाइल से डेटा रीस्टोर करें")
                }
            }
        }

        // 4. SMS Auto-Read Card
        item {
            SettingsCard(title = "बैंक / UPI SMS ऑटो-रीड", icon = Icons.Default.Sms) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ऑफलाइन SMS से एंट्री सुझाव", fontWeight = FontWeight.Medium)
                        Text(
                            text = "100% ऑफलाइन। बैंक/UPI SMS आने पर होम स्क्रीन पर 1-टैप 'जोड़ें' कार्ड दिखेगा।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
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
        }

        // 5. App Lock Card
        item {
            SettingsCard(title = "ऐप लॉक (सुरक्षा)", icon = Icons.Default.Lock) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PIN लॉक चालू रखें", fontWeight = FontWeight.Medium)
                        Text(
                            text = "ऐप खोलने पर 4 अंकों का PIN माँगा जाएगा।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.appLockEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) {
                                if (settings.appPin.length == 4) {
                                    onAppLockChange(true, null)
                                } else {
                                    showPinDialog = true
                                }
                            } else {
                                onAppLockChange(false, null)
                            }
                        }
                    )
                }

                if (settings.appLockEnabled) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("फिंगरप्रिंट / फेस अनलॉक", fontWeight = FontWeight.Medium)
                            Text(
                                text = if (canUseBiometric) "बायोमेट्रिक से तुरंत अनलॉक करें।"
                                else "इस फोन में बायोमेट्रिक सेट नहीं है।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.biometricEnabled,
                            enabled = canUseBiometric,
                            onCheckedChange = onBiometricChange
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showPinDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("PIN बदलें")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
