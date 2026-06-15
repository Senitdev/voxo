package com.example.voxo.composant

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.voxo.color.Colorconstant
import com.example.voxo.model.ContactStatus
import com.example.voxo.model.TalkieContact

@Composable
fun ContactRowItem(
    contact: TalkieContact,
    onRowClick: () -> Unit,
    onMicActionClick: () -> Unit
) {
    val colorconst = Colorconstant()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onRowClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Zone Avatar + Badge de statut
        Box(modifier = Modifier.size(52.dp)) {
            // Avatar de l'utilisateur
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF6A7B83)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.name.take(1),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Badge de statut (Superposé en bas à droite)
            val statusColor = when (contact.status) {
                ContactStatus.AVAILABLE -> colorconst.StatusGreen
                ContactStatus.BUSY -> Color(0xFFFF9800) // Orange
                ContactStatus.OFFLINE -> Color.Gray
            }

            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(colorconst.WhatsAppDarkBg) // Contour pour détacher le badge
                    .padding(2.dp)
                    .align(Alignment.BottomEnd)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(statusColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Zone centrale : Nom et détails de l'état
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = contact.name,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Texte dynamique selon l'activité (s'il parle, le texte s'anime ou change de couleur)
            Text(
                text = if (contact.isSpeakingRightNow) "🔊 Parle en direct..." else contact.lastActive,
                color = if (contact.isSpeakingRightNow) colorconst.StatusGreen else Color.Gray,
                fontSize = 14.sp,
                fontWeight = if (contact.isSpeakingRightNow) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Zone Droite : Bouton d'action rapide "Push-to-Talk" sans ouvrir le chat
        IconButton(
            onClick = onMicActionClick,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (contact.status == ContactStatus.AVAILABLE) colorconst.WhatsAppTealDark.copy(alpha = 0.3f) else Color.Transparent)
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Talkie rapide",
                tint = if (contact.status == ContactStatus.AVAILABLE) colorconst.StatusGreen else Color.DarkGray
            )
        }
    }
}
