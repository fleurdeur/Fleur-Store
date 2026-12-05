package com.fleur.store

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fleur.store.ui.DeepLink
import com.fleur.store.ui.FleurNavHost
import com.fleur.store.ui.components.LocalMotionEnabled
import com.fleur.store.ui.screens.OnboardingScreen
import com.fleur.store.ui.theme.FleurTheme

class MainActivity : ComponentActivity() {
    private val pendingLink = mutableStateOf<DeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingLink.value = parseDeepLink(intent, defaultUsername())
        setContent {
            val container = (application as FleurApp).container
            val settings by container.settings.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
            val notificationPermission = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { }
            LaunchedEffect(settings.onboardingDone) {
                if (settings.onboardingDone && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            FleurTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.dynamicColor,
                amoled = settings.amoled,
            ) {
                val view = LocalView.current
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !darkTheme
                    controller.isAppearanceLightNavigationBars = !darkTheme
                }
                CompositionLocalProvider(LocalMotionEnabled provides settings.animations) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (!settings.onboardingDone) {
                        OnboardingScreen(
                            defaultUsername = settings.username,
                            onComplete = { name ->
                                container.settings.completeOnboarding(name)
                                pendingLink.value = parseDeepLink(intent, name)
                            },
                            onOpenUrl = { url -> openUrl(url) },
                        )
                    } else {
                        FleurNavHost(
                            container = container,
                            settings = settings,
                            deepLink = pendingLink.value,
                            onDeepLinkConsumed = { pendingLink.value = null },
                        )
                    }
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingLink.value = parseDeepLink(intent, defaultUsername())
    }

    private fun defaultUsername(): String =
        (application as FleurApp).container.settings.settings.value.username

    private fun openUrl(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}

private fun parseDeepLink(intent: Intent?, fallbackUser: String): DeepLink? {
    if (intent == null) return null
    if (intent.action == Intent.ACTION_SEND) {
        val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val match = Regex("https://github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)").find(text) ?: return null
        return DeepLink(owner = match.groupValues[1], repo = match.groupValues[2])
    }
    val data = intent.data ?: return null
    data.getQueryParameter("destination")?.takeIf { it.isNotBlank() }?.let { destination ->
        return DeepLink(route = destination)
    }
    return when {
        data.scheme == "store" && data.host == "app" -> {
            val segments = data.pathSegments.filter { it.isNotBlank() }
            when {
                segments.size >= 2 -> DeepLink(segments[segments.size - 2], segments.last())
                segments.size == 1 -> DeepLink(owner = fallbackUser, repo = segments.last())
                else -> null
            }
        }
        data.host == "github.com" -> {
            val segments = data.pathSegments.filter { it.isNotBlank() }
            if (segments.size >= 2) DeepLink(segments[0], segments[1]) else null
        }
        else -> null
    }
}