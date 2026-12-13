package com.aegisdroid.kioskguard

import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import com.aegisdroid.kioskguard.ui.KioskInfoBottomSheet

class MainActivity : FragmentActivity() {

    private lateinit var dpm: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    private val whitelistedPackages: List<String> = emptyList()
    private val appLockProtected = setOf("com.aegisdroid.fieldforms")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.statusBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = KioskDeviceAdminReceiver.getComponentName(this)

        if (dpm.isDeviceOwnerApp(packageName)) {
            val packages = (whitelistedPackages + packageName).toTypedArray()
            dpm.setLockTaskPackages(adminComponent, packages)
            startLockTask()
        }

        val prefs = getSharedPreferences("kiosk_prefs", Context.MODE_PRIVATE)
        val deviceAlias = prefs.getString("device_alias", "268065728") ?: "268065728"

        setContent {
            MaterialTheme {
                val context = LocalContext.current
                val wallpaperBitmap = remember {
                    val resId = context.resources.getIdentifier("kiosk_wallpaper", "drawable", context.packageName)
                    if (resId != 0) BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap() else null
                }
                val infoIconBitmap = remember {
                    val resId = context.resources.getIdentifier("ic_kiosk_info", "drawable", context.packageName)
                    if (resId != 0) BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap() else null
                }

                var showInfoSheet by remember { mutableStateOf(false) }
                var showAdminAuthDialog by remember { mutableStateOf(false) }
                var adminPasscodeInput by remember { mutableStateOf("") }
                var showAdminPassword by remember { mutableStateOf(false) }
                var adminAuthError by remember { mutableStateOf<String?>(null) }
                var cornerTapCount by remember { mutableIntStateOf(0) }
                var lastCornerTapMs by remember { mutableLongStateOf(0L) }

                var wifiEnabled by remember { mutableStateOf(true) }
                var autoRotate by remember { mutableStateOf(true) }
                var eyeComfort by remember { mutableStateOf(false) }

                BackHandler(enabled = true) { }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFFFFFFF), Color(0xFFE9F9FC), Color(0xFFC7EEF5))
                            )
                        )
                ) {
                    if (wallpaperBitmap != null) {
                        Image(
                            bitmap = wallpaperBitmap,
                            contentDescription = "Kiosk Wallpaper",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Secret top-right 4-tap hotspot for Admin Authentication
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(96.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                val now = System.currentTimeMillis()
                                cornerTapCount = if (now - lastCornerTapMs <= 2200L) cornerTapCount + 1 else 1
                                lastCornerTapMs = now
                                if (cornerTapCount >= 4) {
                                    cornerTapCount = 0
                                    adminPasscodeInput = ""
                                    adminAuthError = null
                                    showAdminAuthDialog = true
                                }
                            }
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = deviceAlias,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF16324F)
                            )

                            if (whitelistedPackages.isNotEmpty()) {
                                Spacer(Modifier.height(16.dp))
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 140.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(whitelistedPackages) { pkg ->
                                        ElevatedCard(onClick = { handleAppLaunch(pkg) }) {
                                            Text(pkg, modifier = Modifier.padding(16.dp), fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xD9152B68))
                            )
                        }
                    }

                    IconButton(
                        onClick = { showInfoSheet = true },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .padding(start = 14.dp, bottom = 14.dp)
                    ) {
                        if (infoIconBitmap != null) {
                            Image(
                                bitmap = infoIconBitmap,
                                contentDescription = "Kiosk Info",
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            Icon(
                                Icons.Outlined.Info,
                                contentDescription = "Kiosk Info",
                                tint = Color(0xFF16324F),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                if (showInfoSheet) {
                    KioskInfoBottomSheet(
                        deviceAlias = deviceAlias,
                        wifiEnabled = wifiEnabled,
                        autoRotateEnabled = autoRotate,
                        eyeComfortEnabled = eyeComfort,
                        onToggleWifi = { wifiEnabled = it },
                        onToggleAutoRotate = { autoRotate = it },
                        onToggleEyeComfort = { eyeComfort = it },
                        onLaunchSafeSetting = { action -> startActivity(Intent(action)) },
                        onClearTargetAppData = { pkg -> clearTargetAppUserData(pkg) },
                        onVerifyAndExitKiosk = { pin -> verifyAndExitKiosk(pin) },
                        onDismiss = { showInfoSheet = false }
                    )
                }

                if (showAdminAuthDialog) {
                    AlertDialog(
                        onDismissRequest = { showAdminAuthDialog = false },
                        shape = RoundedCornerShape(22.dp),
                        icon = { Icon(Icons.Outlined.Shield, contentDescription = null, tint = Color(0xFF2563EB)) },
                        title = { Text("Admin Authentication") },
                        text = {
                            OutlinedTextField(
                                value = adminPasscodeInput,
                                onValueChange = { adminPasscodeInput = it; adminAuthError = null },
                                label = { Text("Admin passcode") },
                                singleLine = true,
                                visualTransformation = if (showAdminPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showAdminPassword = !showAdminPassword }) {
                                        Icon(
                                            if (showAdminPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = "Toggle password"
                                        )
                                    }
                                },
                                isError = adminAuthError != null,
                                supportingText = adminAuthError?.let { msg -> { Text(msg) } }
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                if (verifyAndExitKiosk(adminPasscodeInput)) {
                                    showAdminAuthDialog = false
                                } else {
                                    adminAuthError = "Invalid passcode"
                                }
                            }) { Text("Verify") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAdminAuthDialog = false }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }

    private fun handleAppLaunch(targetPackage: String) {
        if (appLockProtected.contains(targetPackage)) {
            authenticateWithBiometricThenLaunch(targetPackage)
        } else {
            launchPackageOrToast(targetPackage)
        }
    }

    private fun launchPackageOrToast(targetPackage: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(targetPackage)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "Target app not installed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun authenticateWithBiometricThenLaunch(targetPackage: String) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    launchPackageOrToast(targetPackage)
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Protected App")
            .setSubtitle("Verify identity to open app")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }

    private fun verifyAndExitKiosk(enteredPin: String): Boolean {
        val expected = "2468"
        if (enteredPin == expected) {
            val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            if (activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) {
                stopLockTask()
            }
            if (dpm.isDeviceOwnerApp(packageName)) {
                dpm.clearPackagePersistentPreferredActivities(adminComponent, packageName)
            }
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            return true
        }
        return false
    }

    private fun clearTargetAppUserData(targetPackage: String) {
        if (dpm.isDeviceOwnerApp(packageName)) {
            dpm.clearApplicationUserData(adminComponent, targetPackage, mainExecutor) { _, _ -> }
        } else {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$targetPackage")
            }
            startActivity(intent)
        }
    }
}
