package com.example.voxo.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButtonDefaults.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.voxo.api.VoxoApiClient
import com.example.voxo.color.Colorconstant
import com.example.voxo.session.UserManagement
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(onNavigateClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val userManager = remember { UserManagement(context) }
    val apiClient = remember { VoxoApiClient(userManager) }
    val colorconst = Colorconstant()

    var myName by remember { mutableStateOf("") }
    var myPhone by remember { mutableStateOf("") }

    // États pour la UI
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorconst.WhatsAppDarkBg)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- HEADER / LOGO ---
            Text(
                text = "VOXO",
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                color = colorconst.WhatsAppTeal,
                letterSpacing = 4.sp
            )

            Text(
                text = "Créer votre compte Talkie-Walkie",
                fontSize = 14.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 4.dp, bottom = 40.dp)
            )

            // --- CHAMP : NOM ---
            OutlinedTextField(
                value = myName,
                onValueChange = {
                    myName = it
                    if (errorMessage != null) errorMessage = null
                },
                label = { Text("Votre Nom") },
                leadingIcon = {
                    Icon(Icons.Default.Person, contentDescription = null, tint = colorconst.WhatsAppTeal)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colorconst.WhatsAppTeal,
                    unfocusedBorderColor = Color(0xFF222D34),
                    focusedLabelColor = colorconst.WhatsAppTeal,
                    unfocusedLabelColor = Color.Gray,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                   // containerColor = colorconst.WhatsAppSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // --- CHAMP : NUMÉRO ---
            OutlinedTextField(
                value = myPhone,
                onValueChange = {
                    myPhone = it
                    if (errorMessage != null) errorMessage = null
                },
                label = { Text("Numéro de téléphone") },
                leadingIcon = {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = colorconst.WhatsAppTeal)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colorconst.WhatsAppTeal,
                    unfocusedBorderColor = Color(0xFF222D34),
                    focusedLabelColor = colorconst.WhatsAppTeal,
                    unfocusedLabelColor = Color.Gray,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                  //  containerColor = colorconst.WhatsAppSurface,
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // --- AFFICHAGE ERREUR ---
            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color.Red,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 12.dp),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // --- BOUTON D'ACTION ---
            Button(
                onClick = {
                    if (myName.isBlank() || myPhone.isBlank()) {
                        errorMessage = "Veuillez remplir tous les champs"
                        return@Button
                    }

                    isLoading = true
                    scope.launch {
                        try {
                            val success = apiClient.registerUser(myPhone, myName)
                            if (success) {
                                // L'inscription a marché, on navigue vers l'écran suivant
                                onNavigateClick()
                            } else {
                                errorMessage = "Échec de l'enregistrement. Vérifiez votre réseau."
                            }
                        } catch (e: Exception) {
                            errorMessage = "Erreur : ${e.localizedMessage}"
                        } finally {
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorconst.WhatsAppTeal,
                    disabledContainerColor = colorconst.WhatsAppTeal.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = "Commencer l'expérience",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}