package com.aegisdroid.kioskguard.ui

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KioskInfoBottomSheet(
    deviceAlias: String = "268065728",
    appVersion: String = "1.0.5",
    installedDate: String = "260817",
    targetPackageName: String = "com.infinity.meta.workspace",
    wifiEnabled: Boolean,
    autoRotateEnabled: Boolean,
    eyeComfortEnabled: Boolean,
    onToggleWifi: (Boolean) -> Unit,
    onToggleAutoRotate: (Boolean) -> Unit,
    onToggleEyeComfort: (Boolean) -> Unit,
    onLaunchSafeSetting: (String) -> Unit,
    onClearTargetAppData: (String) -> Unit,
    onVerifyAndExitKiosk: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showSupportScreen by remember { mutableStateOf(false) }
    var showKnoxRemoteScreen by remember { mutableStateOf(false) }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var showOpenSourceNotices by remember { mutableStateOf(false) }
    var enteredPin by remember { mutableStateOf("") }
    var remoteAccessCode by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Text("Kiosk", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))

                KioskActionRow("Settings") { showSettingsSheet = true }
                HorizontalDivider(color = Color(0xFFE2E8F0))
                KioskActionRow("Exit Kiosk") {
                    enteredPin = ""
                    pinError = null
                    showExitDialog = true
                }
                HorizontalDivider(color = Color(0xFFE2E8F0))
                KioskActionRow("Support") { showSupportScreen = true }
                HorizontalDivider(color = Color(0xFFE2E8F0))
                KioskActionRow("Clear app data") { showClearDataConfirm = true }
                HorizontalDivider(color = Color(0xFFE2E8F0))
                KioskActionRow("Open source") { showOpenSourceNotices = !showOpenSourceNotices }

                if (showOpenSourceNotices) {
                    Text(
                        text = "AndroidX Jetpack Compose, Material 3, BiometricPrompt, and DevicePolicyManager APIs licensed under Apache License 2.0.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF475569),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                HorizontalDivider(
                    color = Color(0xFFE2E8F0),
                    modifier = Modifier.padding(vertical = 10.dp)
                )
                Text("Version", fontSize = 14.sp, color = Color(0xFF0F172A))
                Text(appVersion, fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(8.dp))
                Text("Installed date", fontSize = 14.sp, color = Color(0xFF0F172A))
                Text(installedDate, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Color.Gray)
                Spacer(Modifier.height(8.dp))
                Text("Device alias", fontSize = 14.sp, color = Color(0xFF0F172A))
                Text(deviceAlias, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Color.Gray)

                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Done", fontWeight = FontWeight.SemiBold, color = Color.Black, fontSize = 15.sp)
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = Color.White
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                SettingsItemRow(Icons.Outlined.Wifi, "Wi-Fi", if (wifiEnabled) "On" else "Off") {
                    onToggleWifi(!wifiEnabled)
                    onLaunchSafeSetting(Settings.ACTION_WIFI_SETTINGS)
                }
                SettingsItemRow(Icons.Outlined.ScreenRotation, "Auto-rotate", if (autoRotateEnabled) "On" else "Off") {
                    onToggleAutoRotate(!autoRotateEnabled)
                }
                SettingsItemRow(Icons.Outlined.WbSunny, "Display", null) {
                    onLaunchSafeSetting(Settings.ACTION_DISPLAY_SETTINGS)
                }
                SettingsItemRow(Icons.Outlined.Visibility, "Eye comfort shield", if (eyeComfortEnabled) "On" else "Off") {
                    onToggleEyeComfort(!eyeComfortEnabled)
                }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { showSettingsSheet = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("Done", fontWeight = FontWeight.SemiBold, color = Color.Black)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Exit Kiosk") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the code provided by your IT admin.")
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = { enteredPin = it; pinError = null },
                        label = { Text("Passcode") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError != null,
                        supportingText = pinError?.let { msg -> { Text(msg) } }
                    )
                    Text("User ID: $deviceAlias", style = MaterialTheme.typography.bodySmall)
                    Text("Device Name (Alias): Galaxy Tab ($deviceAlias)", style = MaterialTheme.typography.bodySmall)
                    Text("Tenant ID: Sri Chaitanya", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (onVerifyAndExitKiosk(enteredPin)) {
                        showExitDialog = false
                        onDismiss()
                    } else {
                        pinError = "Incorrect PIN. Lock Task remains active."
                    }
                }) { Text("Exit Kiosk") }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSupportScreen) {
        AlertDialog(
            onDismissRequest = { showSupportScreen = false },
            title = { Text("Support") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Get support from your IT admin.")
                    Text("Helpdesk: +91 40 4410 2600", style = MaterialTheme.typography.bodySmall)
                    Text("Email: support@srichaitanya.edu", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { showKnoxRemoteScreen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Knox Remote Support")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSupportScreen = false }) { Text("Close") }
            }
        )
    }

    if (showKnoxRemoteScreen) {
        AlertDialog(
            onDismissRequest = { showKnoxRemoteScreen = false },
            title = { Text("Knox Remote Support") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("To start the session, enter the 6-digit access code provided by your admin.")
                    OutlinedTextField(
                        value = remoteAccessCode,
                        onValueChange = { if (it.length <= 6) remoteAccessCode = it.filter(Char::isDigit) },
                        label = { Text("6-digit access code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = remoteAccessCode.length == 6,
                    onClick = { showKnoxRemoteScreen = false }
                ) { Text("Start") }
            },
            dismissButton = {
                TextButton(onClick = { showKnoxRemoteScreen = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearDataConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDataConfirm = false },
            title = { Text("Clear Application Data?") },
            text = { Text("This calls DevicePolicyManager.clearApplicationUserData() for $targetPackageName.") },
            confirmButton = {
                Button(onClick = {
                    onClearTargetAppData(targetPackageName)
                    showClearDataConfirm = false
                }) { Text("Confirm Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun KioskActionRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp, color = Color(0xFF0F172A))
        Text("View", fontSize = 13.sp, color = Color(0xFF1D63DC), modifier = Modifier.clickable { onClick() })
    }
}

@Composable
private fun SettingsItemRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0x224F6DF5)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color(0xFF4F6DF5), modifier = Modifier.size(18.dp))
            }
            Column {
                Text(title, fontWeight = FontWeight.Medium)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Color.Gray)
    }
}
