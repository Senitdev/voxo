package com.example.voxo.model

enum class ContactStatus {
    AVAILABLE,  // Vert : Prêt pour le talkie-walkie en direct
    BUSY,       // Rouge/Orange : En cours, reçoit le flux mais ne peut pas répondre
    OFFLINE     // Gris : Hors ligne (le flux sera transformé en note vocale différée)
}