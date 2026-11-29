package com.sonicresq.app

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import com.sonicresq.app.app.SonicResQApplication
import com.sonicresq.app.ui.broadcast.BroadcastScreen
import com.sonicresq.app.ui.details.EmergencyDetailsScreen
import com.sonicresq.app.ui.home.HomeScreen
import com.sonicresq.app.ui.receive.ReceiveAlertsScreen
import com.sonicresq.app.ui.sendhelp.SendHelpScreen
import com.sonicresq.app.ui.settings.SettingsScreen
import com.sonicresq.app.ui.theme.SonicResQTheme
import com.sonicresq.app.ui.viewmodel.EmergencyViewModel
import com.sonicresq.app.ui.viewmodel.EmergencyViewModelFactory
import com.sonicresq.app.ui.viewmodel.ReceivePhase

private enum class AppScreen {
    HOME,
    SEND_HELP,
    BROADCAST,
    RECEIVE_ALERTS,
    DETAILS,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    // by viewModels(): survives screen rotation, so sending/listening is not interrupted.
    private val emergencyViewModel: EmergencyViewModel by viewModels {
        val app = application as SonicResQApplication
        EmergencyViewModelFactory(
            repository = app.emergencyRepository,
            engine = app.acousticEngine,
            settings = app.settings,
            alertPlayer = app.alertPlayer
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // App is always dark, so always use light status/navigation bar icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {

            SonicResQTheme {

                val viewModel = emergencyViewModel

                var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
                var detailsId by rememberSaveable { mutableStateOf<String?>(null) }
                var detailsReturnTo by rememberSaveable { mutableStateOf(AppScreen.HOME) }

                val emergencies by viewModel.emergencies.collectAsState()
                val receivePhase by viewModel.receivePhase.collectAsState()

                // Screen stays on while listening, so the phone doesn't sleep through an SOS.
                val view = LocalView.current
                DisposableEffect(receivePhase) {
                    view.keepScreenOn = receivePhase != ReceivePhase.OFF
                    onDispose { }
                }

                // Phone back button goes to the previous screen instead of closing the app.
                BackHandler(enabled = currentScreen != AppScreen.HOME) {
                    currentScreen =
                        if (currentScreen == AppScreen.DETAILS) detailsReturnTo else AppScreen.HOME
                }

                fun openDetails(messageId: String) {
                    detailsReturnTo = currentScreen
                    detailsId = messageId
                    currentScreen = AppScreen.DETAILS
                }

                when (currentScreen) {

                    AppScreen.HOME -> HomeScreen(
                        onSendHelpClick = { currentScreen = AppScreen.SEND_HELP },
                        onReceiveAlertsClick = { currentScreen = AppScreen.RECEIVE_ALERTS },
                        onSettingsClick = { currentScreen = AppScreen.SETTINGS },
                        onBroadcastClick = { currentScreen = AppScreen.BROADCAST },
                        onEmergencyClick = { openDetails(it.messageId) },
                        emergencyViewModel = viewModel
                    )

                    AppScreen.SEND_HELP -> SendHelpScreen(
                        onBackClick = { currentScreen = AppScreen.HOME },
                        onEmergencyReady = { emergency ->
                            if (!viewModel.sendEmergency(emergency)) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Microphone off: SOS will be sent, but replies can't be heard.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            currentScreen = AppScreen.BROADCAST
                        }
                    )

                    AppScreen.BROADCAST -> BroadcastScreen(
                        emergencyViewModel = viewModel,
                        onDone = { currentScreen = AppScreen.HOME }
                    )

                    AppScreen.RECEIVE_ALERTS -> ReceiveAlertsScreen(
                        onBackClick = { currentScreen = AppScreen.HOME },
                        onEmergencyClick = { openDetails(it.messageId) },
                        emergencyViewModel = viewModel
                    )

                    AppScreen.DETAILS -> {
                        val emergency = emergencies.find { it.messageId == detailsId }

                        if (emergency == null) {
                            // Deleted: nothing to show, go back.
                            LaunchedEffect(Unit) { currentScreen = detailsReturnTo }
                        } else {
                            EmergencyDetailsScreen(
                                emergency = emergency,
                                onBackClick = { currentScreen = detailsReturnTo },
                                onResend = {
                                    viewModel.sendEmergency(it)
                                    currentScreen = AppScreen.BROADCAST
                                },
                                onDelete = {
                                    viewModel.deleteEmergency(it)
                                    currentScreen = detailsReturnTo
                                }
                            )
                        }
                    }

                    AppScreen.SETTINGS -> SettingsScreen(
                        settings = viewModel.settings,
                        onBackClick = { currentScreen = AppScreen.HOME },
                        onClearHistory = { viewModel.deleteAllEmergencies() }
                    )
                }
            }
        }
    }
}
