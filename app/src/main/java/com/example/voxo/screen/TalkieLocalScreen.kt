package com.example.voxo.screen

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDefaults.colors
import androidx.compose.material3.Divider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.voxo.api.VoxoApiClient
import com.example.voxo.contact.getLocalPhoneContacts
import com.example.voxo.network.TalkieService
import com.example.voxo.response.FriendProfile
import com.example.voxo.session.UserManagement
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.launch

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun TalkieScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()


    // Récupérer les infos de l'utilisateur
    val userManager = remember { UserManagement(context) }
    val apiClient = remember { VoxoApiClient(userManager) }

    // États de l'utilisateur actuel
    var isRegistered by remember { mutableStateOf(false) }
    var myName by remember { mutableStateOf("") }
    var myPhone by remember { mutableStateOf("") }

    // États pour la recherche du correspondant
    var targetPhoneInput by remember { mutableStateOf("") }
    var friendName by remember { mutableStateOf<String?>(null) }
    var targetPhone by remember { mutableStateOf<String?>(null) }

    // Service & WebRTC
    var talkieService by remember { mutableStateOf<TalkieService?>(null) }
    var isServiceBound by remember { mutableStateOf(false) }
    val connectionState =
        talkieService?.audioNetworkManager?.connectionState?.collectAsState(initial = "Déconnecté")?.value
            ?: "Déconnecté"
    var isPressed by remember { mutableStateOf(false) }
    val isReadyToTalk =
        connectionState == "Connecté (Prêt à appeler)" || connectionState == "EN DIRECT"

    // Permission & Données Contacts
    val contactsPermissionState = rememberPermissionState(android.Manifest.permission.READ_CONTACTS)
    var appContactsList by remember { mutableStateOf<List<FriendProfile>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    // Permissions (Audio & Notifications)
    val microphonePermissionState =
        rememberPermissionState(android.Manifest.permission.RECORD_AUDIO)
    val notificationPermissionState = rememberPermissionState(
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.POST_NOTIFICATIONS
        } else {
            android.Manifest.permission.RECORD_AUDIO
        }
    )

    // Connexion Service au démarrage
    val connection = remember {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                talkieService = (service as TalkieService.TalkieBinder).getService()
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
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- ÉCRAN 1 : INSCRIPTION REQUISE ---
        if (!isRegistered && userManager.getPhone() == null) {
            Text(
                "Bienvenue sur Voxo :${userManager.getPhone()}",
                fontSize = 24.sp,
                color = Color.Black
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = myName,
                onValueChange = { myName = it },
                label = { Text("Votre Nom") }
            )
            OutlinedTextField(
                value = myPhone,
                onValueChange = { myPhone = it },
                label = { Text("Votre Numéro") }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = {
                if (myName.isNotEmpty() && myPhone.isNotEmpty()) {
                    scope.launch {
                        val success = apiClient.registerUser(myPhone, myName)
                        if (success) isRegistered = true
                    }
                }
            }) {
                Text("S'enregistrer sur le serveur Gin")
            }
        }
        // --- ÉCRAN 2 : RECHERCHE ET CONVERSATION ---
        else {
            Text("Vous etes : ${userManager.getNom()} : Tel :${userManager.getPhone()}")
            Text(text = "Statut : $connectionState", fontSize = 16.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(10.dp))

            if (targetPhone == null) {
                Text("Rechercher des contacts sur Voxo", fontSize = 18.sp)
                Spacer(modifier = Modifier.height(8.dp))

                // BOUTON DE SYNCHRONISATION (CORRIGÉ & FERMÉ)
                Button(
                    onClick = {
                        if (contactsPermissionState.status.isGranted) {
                            scope.launch {
                                isSearching = true
                                val localNumbers = getLocalPhoneContacts(context)
                                appContactsList = apiClient.syncContacts(localNumbers)
                                isSearching = false
                            }
                        } else {
                            contactsPermissionState.launchPermissionRequest()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF075E54))
                ) {
                    Text(if (isSearching) "Synchronisation..." else "Voir mes contacts sur l'application")
                }

                Spacer(modifier = Modifier.height(16.dp))

                // LISTE DÉROULANTE DES CONTACTS TROUVÉS
                if (appContactsList.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    ) {
                        items(appContactsList) { friend ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        friendName = friend.name
                                        targetPhone = friend.phone
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Avatar circulaire
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF075E54)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        friend.name.take(1).uppercase(),
                                        color = Color.White,
                                        fontSize = 18.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column {
                                    Text(text = friend.name, fontSize = 16.sp, color = Color.Black)
                                    Text(text = friend.phone, fontSize = 14.sp, color = Color.Gray)
                                }
                            }
                            Divider(color = Color(0xFFEEEEEE))
                        }
                    }
                } else if (!isSearching) {
                    Text(
                        "Aucun contact trouvé ou synchronisation requise.",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            } else {
                Text(
                    "Discussion privée avec : ${friendName ?: targetPhone}",
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp))
                {
                    Button(onClick = {
                        if (notificationPermissionState.status.isGranted) {
                            val intent = Intent(context, TalkieService::class.java).apply {
                                action = "START_SERVICE"
                                putExtra("MY_PHONE", userManager.getPhone() ?: "")
                                putExtra("TARGET_PHONE",targetPhone )
                            }
                            context.startService(intent)
                        } else {
                            notificationPermissionState.launchPermissionRequest()
                        }
                    }
                    ) {
                        Text("Démarrer l'appel")
                    }// Bouton de retour à la liste
                    Button(
                        onClick = { targetPhone = null },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                    ) {
                        Text("Retour")
                    }

                }// Interface Push-to-Talk (Microphone)
                Spacer(modifier = Modifier.height(24.dp))
                if (microphonePermissionState.status.isGranted) {
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .clip(CircleShape)
                            .background(
                                if (!isReadyToTalk) Color.LightGray
                                else if (isPressed) Color(0xFF4CAF50)
                                else Color(0xFF2196F3)
                            )
                            .pointerInput(isReadyToTalk) {
                                if (isReadyToTalk) {
                                    detectTapGestures(
                                        onPress = {
                                            try {
                                                isPressed = true
                                                talkieService?.audioNetworkManager?.startTalking()
                                                awaitRelease()
                                            } finally {
                                                isPressed = false
                                                talkieService?.audioNetworkManager?.stopTalking()
                                            }
                                        }
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    )
                    {
                        Text(
                            text = if (!isReadyToTalk) "CONNEXION..." else if (isPressed) "EN DIRECT..." else "MAINTENIR",
                            color = Color.White
                        )
                    }
                } else {
                    Button(onClick = { microphonePermissionState.launchPermissionRequest() }) {
                        Text("Autoriser le micro")
                    }
                }
            }
        }
    }
    Text("Version:1-2")
}