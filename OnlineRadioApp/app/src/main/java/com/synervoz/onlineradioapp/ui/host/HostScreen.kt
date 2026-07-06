package com.synervoz.onlineradioapp.ui.host

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun HostScreen(viewModel: HostViewModel = viewModel(factory = HostViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var channelName by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.start() }
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.errorShown()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Text(text = "Host", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))
            Text(text = "Enter a channel name and tap Start Broadcast. Play music and sound effects while you broadcast.")
            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = channelName,
                onValueChange = { channelName = it },
                label = { Text("Channel name") },
                singleLine = true,
                enabled = !uiState.isBroadcasting,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { viewModel.toggleJoin(channelName.trim()) },
                enabled = !uiState.isLoading && (uiState.isBroadcasting || channelName.isNotBlank()),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (uiState.isBroadcasting) "Stop Broadcast" else "Start Broadcast")
            }

            if (uiState.isBroadcasting) {
                Spacer(Modifier.height(8.dp))
                Text(text = "Broadcasting in channel ${uiState.channelName}")
            }

            Spacer(Modifier.height(24.dp))
            Button(onClick = { viewModel.toggleMusic() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (uiState.isMusicPlaying) "Pause Music" else "Play Music")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { viewModel.playSoundEffect() }, modifier = Modifier.fillMaxWidth()) {
                Text("Play Sound Effect")
            }
        }

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}
