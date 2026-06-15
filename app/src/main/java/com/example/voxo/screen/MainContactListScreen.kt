package com.example.voxo.screen

import android.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.voxo.color.Colorconstant
import com.example.voxo.composant.ContactRowItem
import com.example.voxo.composant.UserStatusBanner
import com.example.voxo.contact.getLocalPhoneContacts
import com.example.voxo.intent.ContactIntent
import com.example.voxo.intent.ContactLocalIntent
import com.example.voxo.repository.ContactRepository
import com.example.voxo.response.FriendProfile
import com.example.voxo.session.UserManagement
import com.example.voxo.viewmodel.ContactViewModel
import com.example.voxo.viewmodel.TalkieViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun MainContactListScreen(
    viewModel: TalkieViewModel,
    contactViewModel: ContactViewModel,
    onContactClick: (String, String) -> Unit
) {
    val context = LocalContext.current
    val userManager = remember { UserManagement(context) }
    val colorconst = Colorconstant()


    // 1. Gestion de la permission de manière isolée
    val contactPermissionState = rememberPermissionState(
        permission = android.Manifest.permission.READ_CONTACTS
    )

    // 2. Déclenchement du chargement dès que la permission passe à "true"
    LaunchedEffect(contactPermissionState.status.isGranted) {
        if (contactPermissionState.status.isGranted) {
            val phoneNumbers = getLocalPhoneContacts(context)
            contactViewModel.handleIntent(ContactLocalIntent.loadContact(phoneNumbers))
        }
    }

    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val stateLocal by contactViewModel.localContact.collectAsStateWithLifecycle()

    // 3. Si la permission n'est pas accordée, on bloque l'écran ici avec un joli bouton
    if (!contactPermissionState.status.isGranted) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorconst.WhatsAppDarkBg),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "L'accès aux contacts est nécessaire",
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                Button(onClick = { contactPermissionState.launchPermissionRequest() }) {
                    Text("Autoriser l'accès")
                }
            }
        }
        return // IMPORTANT : On s'arrête ici tant qu'on n'a pas la permission
    }

    // 4. L'écran principal (Scaffold) ne s'affiche QUE si la permission est accordée
    Scaffold(
        topBar = {
            if (isSearchActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(colorconst.WhatsAppSurface)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        placeholder = { Text("Rechercher un contact...", color = Color.Gray) },
                        leadingIcon = {
                            IconButton(onClick = { viewModel.setSearchActive(false) }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Fermer", tint = Color.LightGray)
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                TopAppBar(
                    title = { Text("Voxo", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                    actions = {
                        IconButton(onClick = { viewModel.setSearchActive(true) }) {
                            Icon(Icons.Default.Search, contentDescription = "Rechercher", tint = Color.LightGray)
                        }
                        IconButton(onClick = { /* Menu options */ }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = Color.LightGray)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colorconst.WhatsAppSurface)
                )
            }
        },
        containerColor = colorconst.WhatsAppDarkBg
    ) { paddingValues ->

        when {
            stateLocal.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.Green) // Vert style WhatsApp
                }
            }
            stateLocal.error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Erreur de chargement : ${stateLocal.error}", color = Color.Red)
                }
            }
            else -> {
                Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                    UserStatusBanner()
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(stateLocal.listContact) { contact ->
                            ContactRowItem(
                                contact = contact,
                                onRowClick = { onContactClick(contact.name,contact.phone) },
                                onMicActionClick = { /* Action rapide */ }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp),
                                color = Color(0xFF222D34),
                                thickness = 0.5.dp
                            )
                        }
                    }
                }

            }
        }
    }
}

