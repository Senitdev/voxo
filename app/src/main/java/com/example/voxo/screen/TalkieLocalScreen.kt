package com.example.voxo.screen

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.voxo.network.TalkieService
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun TalkieScreen(modifier: Modifier) {
    val context = LocalContext.current
    var talkieService by remember { mutableStateOf<TalkieService?>(null) }
    var isServiceBound by remember { mutableStateOf(false) }

    val connectionState = talkieService?.audioNetworkManager?.connectionState?.collectAsState(initial = "Déconnecté")?.value ?: "Déconnecté"
    var isPressed by remember { mutableStateOf(false) }

    // Reste vrai tant qu'on est connecté au serveur Go
    val isReadyToTalk = connectionState == "Connecté (Prêt à appeler)" || connectionState == "EN DIRECT"

    val microphonePermissionState = rememberPermissionState(android.Manifest.permission.RECORD_AUDIO)
    val notificationPermissionState = rememberPermissionState(
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.POST_NOTIFICATIONS
        } else {
            android.Manifest.permission.RECORD_AUDIO
        }
    )

    val connection = remember {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service as TalkieService.TalkieBinder
                talkieService = binder.getService()
                isServiceBound = true
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                talkieService = null
                isServiceBound = false
            }
        }
    }

    DisposableEffect(Unit) {
        val intent = Intent(context, TalkieService::class.java)
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        onDispose {
            if (isServiceBound) {
                context.unbindService(connection)
                isServiceBound = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Statut : $connectionState", fontSize = 18.sp, color = Color.Gray)

        Spacer(modifier = Modifier.height(20.dp))

        // BOUTON ALLUMER LE SERVICE
        Button(
            onClick = {
                if (notificationPermissionState.status.isGranted) {
                    // MODIFICATION : "START_SERVICE" au lieu de "START"
                    val intent = Intent(context, TalkieService::class.java).apply { action = "START_SERVICE" }
                    context.startService(intent)
                } else {
                    notificationPermissionState.launchPermissionRequest()
                }
            },
            enabled = connectionState == "Déconnecté"
        ) {
            Text("Allumer le Talkie (Arrière-plan)")
        }

        Spacer(modifier = Modifier.height(10.dp))

        // BOUTON ÉTEINDRE LE SERVICE
        Button(
            onClick = {
                // MODIFICATION : "STOP_SERVICE" au lieu de "STOP"
                val intent = Intent(context, TalkieService::class.java).apply { action = "STOP_SERVICE" }
                context.startService(intent)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
            enabled = connectionState != "Déconnecté"
        ) {
            Text("Éteindre le Talkie", color = Color.White)
        }

        Spacer(modifier = Modifier.height(40.dp))

        if (microphonePermissionState.status.isGranted) {
            // LE GROS BOUTON TALKIE WALKIE SAFARI-PROOF & STABLE
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(CircleShape)
                    .background(
                        if (!isReadyToTalk) Color.LightGray
                        else if (isPressed) Color(0xFF4CAF50) // Vert quand on parle
                        else Color(0xFF2196F3) // Bleu quand on attend
                    )
                    // CORRECTION ICI : Utilisation de isReadyToTalk comme clé stable.
                    // pointerInput ne redémarrera pas si le texte de statut passe à "EN DIRECT".
                    .pointerInput(isReadyToTalk) {
                        if (isReadyToTalk) {
                            detectTapGestures(
                                onPress = {
                                    try {
                                        isPressed = true
                                        // Optionnel mais recommandé : Tu peux soit appeler directement le manager via le binder
                                        talkieService?.audioNetworkManager?.startTalking()

                                        // Ou envoyer un Intent si tu veux que le Service gère tout de manière centralisée :
                                        // context.startService(Intent(context, TalkieService::class.java).apply { action = "START_TALKING" })

                                        awaitRelease()
                                    } finally {
                                        isPressed = false
                                        talkieService?.audioNetworkManager?.stopTalking()

                                        // Idem pour le relâchement :
                                        // context.startService(Intent(context, TalkieService::class.java).apply { action = "STOP_TALKING" })
                                    }
                                }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (!isReadyToTalk) "CONNEXION EN COURS..."
                    else if (isPressed) "EN DIRECT..."
                    else "MAINTENIR POUR PARLER",
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
        } else {
            Button(onClick = { microphonePermissionState.launchPermissionRequest() }) {
                Text("Autoriser le Micro pour parler")
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text("Version:03") // Mise à jour de la version pour tes prochains tests Logcat !
    }
}