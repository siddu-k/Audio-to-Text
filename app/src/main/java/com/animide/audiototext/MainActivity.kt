package com.animide.audiototext

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.animide.audiototext.ui.components.MainTab
import com.animide.audiototext.ui.components.NeoBottomNavBar
import com.animide.audiototext.ui.screens.DownloadLanguageScreen
import com.animide.audiototext.ui.screens.HomeScreen
import com.animide.audiototext.ui.screens.ImportAudioScreen
import com.animide.audiototext.ui.screens.ImportVideoScreen
import com.animide.audiototext.ui.screens.LiveRecordingScreen
import com.animide.audiototext.ui.screens.ProjectsScreen
import com.animide.audiototext.ui.screens.SettingsScreen
import com.animide.audiototext.ui.screens.TranscriptionResultsScreen
import com.animide.audiototext.ui.theme.AudioToTextTheme
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val app = application as AudioToTextApp
        gatherAdConsentAndInitAds(app)

        setContent {
            val settings by app.settingsStore.settings.collectAsState()

            LaunchedEffect(settings.isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (settings.isDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (settings.isDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                )
            }

            AudioToTextTheme(darkTheme = settings.isDarkTheme) {
                AudioToTextNavHost(app = app)
            }
        }
    }

    private fun gatherAdConsentAndInitAds(app: AudioToTextApp) {
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()
        val consentInformation = UserMessagingPlatform.getConsentInformation(this)
        consentInformation.requestConsentInfoUpdate(
            this,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(this) {
                    if (consentInformation.canRequestAds()) {
                        app.initializeMobileAdsIfNeeded()
                    }
                }
            },
            {
                // Offline or UMP not yet configured in AdMob Console — still allow standard SDK init
                if (consentInformation.canRequestAds()) {
                    app.initializeMobileAdsIfNeeded()
                }
            },
        )
        if (consentInformation.canRequestAds()) {
            app.initializeMobileAdsIfNeeded()
        }
    }
}

private object Routes {
    const val HOME = "home"
    const val PROJECTS = "projects"
    const val SETTINGS = "settings"
    const val IMPORT_AUDIO = "import_audio"
    const val IMPORT_VIDEO = "import_video"
    const val LIVE_RECORDING = "live_recording"
    const val DOWNLOAD_LANGUAGE = "download_language"
    const val RESULT = "result/{projectId}"

    fun result(projectId: String) = "result/$projectId"
}

@Composable
private fun AudioToTextNavHost(app: AudioToTextApp) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val activeMainTab = MainTab.entries.firstOrNull { it.route == currentRoute }

    fun navigateToTab(tab: MainTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun goHome() {
        navController.navigate(Routes.HOME) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = false
            }
            launchSingleTop = true
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (activeMainTab != null) {
                NeoBottomNavBar(
                    selectedTab = activeMainTab,
                    onSelectTab = { navigateToTab(it) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        app = app,
                        onImportAudio = { navController.navigate(Routes.IMPORT_AUDIO) },
                        onImportVideo = { navController.navigate(Routes.IMPORT_VIDEO) },
                        onRecordAudio = { navController.navigate(Routes.LIVE_RECORDING) },
                        onDownloadLanguage = { navController.navigate(Routes.DOWNLOAD_LANGUAGE) },
                        onSeeAllProjects = { navigateToTab(MainTab.PROJECTS) },
                        onOpenSettings = { navigateToTab(MainTab.SETTINGS) },
                        onOpenProject = { id -> navController.navigate(Routes.result(id)) },
                    )
                }

                composable(Routes.PROJECTS) {
                    ProjectsScreen(
                        app = app,
                        onGoHome = { goHome() },
                        onStartNow = { navController.navigate(Routes.IMPORT_AUDIO) },
                        onOpenProject = { id -> navController.navigate(Routes.result(id)) },
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        app = app,
                        onGoHome = { goHome() },
                        onOpenDownloadLanguage = { navController.navigate(Routes.DOWNLOAD_LANGUAGE) },
                    )
                }

                composable(Routes.IMPORT_AUDIO) {
                    ImportAudioScreen(
                        app = app,
                        onBack = { navController.popBackStack() },
                        onHome = { goHome() },
                        onOpenDownloadLanguage = { navController.navigate(Routes.DOWNLOAD_LANGUAGE) },
                        onOpenResult = { id ->
                            navController.navigate(Routes.result(id)) {
                                popUpTo(Routes.HOME)
                            }
                        },
                    )
                }

                composable(Routes.IMPORT_VIDEO) {
                    ImportVideoScreen(
                        app = app,
                        onBack = { navController.popBackStack() },
                        onHome = { goHome() },
                        onOpenDownloadLanguage = { navController.navigate(Routes.DOWNLOAD_LANGUAGE) },
                        onOpenResult = { id ->
                            navController.navigate(Routes.result(id)) {
                                popUpTo(Routes.HOME)
                            }
                        },
                    )
                }

                composable(Routes.LIVE_RECORDING) {
                    LiveRecordingScreen(
                        app = app,
                        onBack = { navController.popBackStack() },
                        onHome = { goHome() },
                        onOpenDownloadLanguage = { navController.navigate(Routes.DOWNLOAD_LANGUAGE) },
                        onOpenResult = { id ->
                            navController.navigate(Routes.result(id)) {
                                popUpTo(Routes.HOME)
                            }
                        },
                    )
                }

                composable(Routes.DOWNLOAD_LANGUAGE) {
                    DownloadLanguageScreen(
                        app = app,
                        onBack = { navController.popBackStack() },
                        onHome = { goHome() },
                    )
                }

                composable(
                    route = Routes.RESULT,
                    arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
                ) { entry ->
                    val projectId = entry.arguments?.getString("projectId") ?: ""
                    TranscriptionResultsScreen(
                        app = app,
                        projectId = projectId,
                        onBack = { navController.popBackStack() },
                        onHome = { goHome() },
                        onOpenDownloadLanguage = { navController.navigate(Routes.DOWNLOAD_LANGUAGE) },
                    )
                }
            }
        }
    }
}
