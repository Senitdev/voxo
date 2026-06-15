package com.example.voxo.intent

sealed class ContactLocalIntent {
    data class loadContact(val phoneNumbers: List<String>): ContactLocalIntent()
}