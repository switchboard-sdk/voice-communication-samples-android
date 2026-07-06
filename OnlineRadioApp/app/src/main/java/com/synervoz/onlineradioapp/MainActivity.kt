package com.synervoz.onlineradioapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.synervoz.switchboard.sdk.Switchboard
import com.synervoz.switchboardagora.AgoraExtension
import com.synervoz.onlineradioapp.ui.host.HostScreen
import com.synervoz.onlineradioapp.ui.listener.ListenerScreen
import com.synervoz.onlineradioapp.ui.theme.OnlineRadioAppTheme

private enum class Screen { ROLE, HOST, LISTENER }

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // appID/appSecret + apiBaseURL are needed so the room layer can fetch an Agora token
        // from the Switchboard token server when joining a channel.
        AgoraExtension.initialize(
            Config.agoraAppID,
            Config.clientID,
            Config.clientSecret,
            "https://api.switchboard.audio/",
        )
        Switchboard.initialize(
            this,
            Config.clientID,
            Config.clientSecret,
            mapOf("Agora" to mapOf("agoraAppID" to Config.agoraAppID)),
        )

        setContent {
            OnlineRadioAppTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MicrophonePermissionGate {
                        AppNavigation()
                    }
                }
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    var screen by remember { mutableStateOf(Screen.ROLE) }
    when (screen) {
        Screen.ROLE -> RoleScreen(
            onHost = { screen = Screen.HOST },
            onListener = { screen = Screen.LISTENER },
        )
        // A fresh screen instance is created per role so its ViewModel (and audio/room
        // systems) are torn down when navigating away.
        Screen.HOST -> HostScreen()
        Screen.LISTENER -> ListenerScreen()
    }
}

@Composable
private fun RoleScreen(onHost: () -> Unit, onListener: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "Online Radio", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        Text(text = "Choose a role.")
        Spacer(Modifier.height(24.dp))
        Button(onClick = onHost, modifier = Modifier.fillMaxWidth()) { Text("Host") }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onListener, modifier = Modifier.fillMaxWidth()) { Text("Listener") }
    }
}

@Composable
private fun MicrophonePermissionGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        granted = isGranted
    }
    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.RECORD_AUDIO)
    }

    if (granted) {
        content()
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Microphone permission is required.")
            Spacer(Modifier.height(12.dp))
            Button(onClick = { launcher.launch(Manifest.permission.RECORD_AUDIO) }) {
                Text("Grant permission")
            }
        }
    }
}
