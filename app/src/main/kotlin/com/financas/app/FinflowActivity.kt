package com.financas.app

import androidx.compose.runtime.key
import com.financas.app.core.launcher.LauncherIconSwitcher
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.security.SessionLockPolicy
import com.financas.app.ui.motion.FinflowStartupSplash
import com.financas.app.ui.navigation.MainScaffold
import com.financas.app.ui.theme.AccentBlue
import com.financas.app.ui.theme.DarkBackground
import com.financas.app.ui.theme.FinancasTheme
import com.financas.app.ui.theme.TextPrimary
import com.financas.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay

class FinflowActivity : ComponentActivity() {

    private val sessionLocked = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (!BuildConfig.DEBUG) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            window.setHideOverlayWindows(true)
        } else {
            window.decorView.filterTouchesWhenObscured = true
        }

        val appContainer = (application as FinancasApplication).container
        val biometricGate = appContainer.biometricLockGate
        val userProfileStore = appContainer.userProfileStore
        val resumedFromRotation = appContainer.sessionBackgroundClock
            .consumeUnlockedConfigurationChange(SystemClock.elapsedRealtime())
        sessionLocked.value = biometricGate.isBiometricsEnabled() && !resumedFromRotation

        setContent {
            val themeMode by userProfileStore.themeModeFlow.collectAsState()
            val appDesign by userProfileStore.appDesignFlow.collectAsState()
            val isSystemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                "LIGHT" -> false
                "SYSTEM" -> isSystemDark
                else -> true
            }

            FinancasTheme(darkTheme = isDark, design = appDesign) {
                val isLocked = sessionLocked.value == true
                var showSplash by rememberSaveable { mutableStateOf(true) }
                var openedDesign by rememberSaveable { mutableStateOf(appDesign.name) }

                var lockError by remember { mutableStateOf<String?>(null) }
                var showRecoveryNotice by remember {
                    mutableStateOf(com.financas.app.core.security.DatabaseRecovery.hasPendingNotice(this@FinflowActivity))
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (!isLocked) {
                        MainScaffold(container = appContainer)
                        if (showRecoveryNotice && !showSplash) {
                            androidx.compose.material3.AlertDialog(
                                onDismissRequest = {},
                                title = { Text("Dados anteriores indisponíveis") },
                                text = {
                                    Text(
                                        "A chave que protegia a base de dados deste dispositivo já não existe " +
                                            "(por exemplo, após transferir a app para um telemóvel novo). " +
                                            "A app começou com dados vazios. Restaura um backup em Conta → Preferências → Restaurar Backup."
                                    )
                                },
                                confirmButton = {
                                    androidx.compose.material3.TextButton(onClick = {
                                        com.financas.app.core.security.DatabaseRecovery.dismissNotice(this@FinflowActivity)
                                        showRecoveryNotice = false
                                    }) { Text("Percebi") }
                                }
                            )
                        }
                    } else {
                        BiometricLockScreen(
                            canPrompt = !showSplash,
                            errorMessage = lockError,
                            onAuthenticate = {
                                lockError = null
                                biometricGate.promptBiometric(
                                    activity = this@FinflowActivity,
                                    onSuccess = { sessionLocked.value = false },
                                    onError = { lockError = it }
                                )
                            }
                        )
                    }

                    if (showSplash || openedDesign != appDesign.name) {
                        key(appDesign) {
                            FinflowStartupSplash(
                                onAnimationComplete = {
                                    showSplash = false
                                    openedDesign = appDesign.name
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as FinancasApplication).runAutoBackupIfDue()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            LauncherIconSwitcher.apply(this, (application as FinancasApplication).container.userProfileStore.getAppDesign())
        }
    }

    override fun onPause() {
        super.onPause()
        if (sessionLocked.value == false) {
            val app = application as FinancasApplication
            val clock = app.container.sessionBackgroundClock
            if (isChangingConfigurations) {
                clock.onUnlockedConfigurationChange(SystemClock.elapsedRealtime())
            } else {
                clock.onActivityPaused(SystemClock.elapsedRealtime())
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.financas.app.data.service.FinancialNotificationListenerService.requestRebindIfGranted(this)

        val app = application as FinancasApplication
        val clock = app.container.sessionBackgroundClock
        val lastBackgroundAtMs = clock.lastBackgroundAtMs
        if (lastBackgroundAtMs > 0L) {
            clock.lastBackgroundAtMs = 0L
            val elapsed = SystemClock.elapsedRealtime() - lastBackgroundAtMs
            val gate = app.container.biometricLockGate
            val externalFlowExpected = clock.consumePausedForExternalFlow()
            if (SessionLockPolicy.shouldLock(elapsed, gate.isBiometricsEnabled(), gate.lockTimeoutMs(), externalFlowExpected)) {
                sessionLocked.value = true
            }
        }
    }
}

@Composable
fun BiometricLockScreen(
    canPrompt: Boolean = true,
    errorMessage: String? = null,
    onAuthenticate: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(canPrompt) {
        if (canPrompt) {
            delay(350)
            onAuthenticate()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(AccentBlue.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = "Biometria",
                    tint = AccentBlue,
                    modifier = Modifier.size(48.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Aplicação Bloqueada",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Autentique-se com a biometria ou o PIN do telemóvel para aceder às suas finanças.",
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage,
                    fontSize = 13.sp,
                    color = Color(0xFFEF4444),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onAuthenticate,
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Text("Desbloquear", color = Color.White)
            }
        }
    }
}
