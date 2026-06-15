package com.example.voxo.screen

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.voxo.color.Colorconstant
import com.example.voxo.network.TalkieService
import com.example.voxo.session.UserManagement
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun TalkieWalkieScreen(
    contactName: String = "Alex",
    contactphone:String,
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val colorconst = Colorconstant()

    val userManager = remember { UserManagement(context) }
    var talkieService by remember { mutableStateOf<TalkieService?>(null) }
    var isServiceBound by remember { mutableStateOf(false) }

    // Collecte de l'état du réseau WebRTC depuis le service
    val connectionState = talkieService?.audioNetworkManager?.connectionState?.collectAsState(initial = "Déconnecté")?.value
        ?: "Déconnecté"

    // Permissions
    val microphonePermissionState = rememberPermissionState(android.Manifest.permission.RECORD_AUDIO)
    val notificationPermissionState = rememberPermissionState(
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.POST_NOTIFICATIONS
        } else {
            android.Manifest.permission.RECORD_AUDIO
        }
    )

    // Demande automatique des permissions au démarrage de cet écran
    LaunchedEffect(Unit) {
        if (!microphonePermissionState.status.isGranted) {
            microphonePermissionState.launchPermissionRequest()
        }
        if (!notificationPermissionState.status.isGranted) {
            notificationPermissionState.launchPermissionRequest()
        }
    }

    // Gestion propre du Cycle de vie du Service (Start, Bind et Unbind)
    DisposableEffect(notificationPermissionState.status.isGranted) {
        if (!notificationPermissionState.status.isGranted) return@DisposableEffect onDispose {}
        val intent = Intent(context, TalkieService::class.java).apply {
            action = "START_SERVICE"
            putExtra("MY_PHONE", "7851703" ?: "")
            putExtra("TARGET_PHONE", contactphone)
        }

        // 1. On démarre le service au premier plan (Foreground)
        context.startService(intent)

        // 2. On définit la connexion
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                talkieService = (service as TalkieService.TalkieBinder).getService()
                isServiceBound = true
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                talkieService = null
                isServiceBound = false
            }
        }

        // 3. On se lie au service pour interagir avec
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)

        // Nettoyage automatique quand l'utilisateur quitte l'écran
        onDispose {
            if (isServiceBound) {
                context.unbindService(connection)
                isServiceBound = false
                talkieService = null
            }
        }
    }

    var isPressing by remember { mutableStateOf(false) }
    // Animation de pulsation
    val infiniteTransition = rememberInfiniteTransition(label = "Pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPressing) 1.25f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Scale"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (connectionState == "Connecté (Prêt à appeler)") colorconst.StatusGreen else Color.Gray)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = contactName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(text = connectionState, color = Color.LightGray, fontSize = 11.sp)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Retour", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { /* Sourdine */ }) {
                        Icon(imageVector = Icons.Default.VolumeUp, contentDescription = "Statut Audio", tint = colorconst.WhatsAppTeal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorconst.WhatsAppSurface)
            )
        },
        containerColor = colorconst.WhatsAppDarkBg
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Zone Supérieure
            Card(
                colors = CardDefaults.cardColors(containerColor = colorconst.WhatsAppSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isPressing) "🎙️ EN DIRECT (${contactName} T'ENTEND)..." else "PRÊT À PARLER",
                        color = if (isPressing) colorconst.StatusGreen else Color.LightGray,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )

                }
            }

            // Zone Centrale (Avatar & Ondes)
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                if (isPressing) {
                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
                            .clip(CircleShape)
                            .background(colorconst.WhatsAppTeal.copy(alpha = 0.2f))
                    )
                }

                Box(
                    modifier = Modifier.size(140.dp).clip(CircleShape).background(colorconst.WhatsAppSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = contactName.take(1), color = colorconst.WhatsAppTeal, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Zone Inférieure : Bouton Push-to-Talk réactif
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 32.dp)
            ) {
                Text(text = "Maintiens pour parler en direct", color = Color.Gray, fontSize = 14.sp, modifier = Modifier.padding(bottom = 16.dp))

                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .graphicsLayer(
                            scaleX = if (isPressing) 0.95f else 1.0f,
                            scaleY = if (isPressing) 0.95f else 1.0f
                        )
                        .clip(CircleShape)
                        .background(if (isPressing) colorconst.WhatsAppTealDark else colorconst.WhatsAppTeal)
                        .pointerInput(microphonePermissionState.status.isGranted) {
                            // On vérifie qu'on a bien la permission micro avant d'autoriser le geste
                            if (!microphonePermissionState.status.isGranted) return@pointerInput
                            detectTapGestures(
                                onPress = {
                                    if (connectionState == "Connecté (Prêt à appeler)") { // Sécurité réseau
                                        // TODO: Appelle la fonction de ton service pour commencer à émettre
                                        try {
                                            isPressing = true
                                            talkieService?.audioNetworkManager?.startTalking()
                                            awaitRelease()
                                        } finally {
                                            isPressing = false
                                            talkieService?.audioNetworkManager?.stopTalking()
                                        }
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Mic, contentDescription = "Microphone Talkie", tint = Color.White, modifier = Modifier.size(42.dp))
                }
            }
        }
    }
}