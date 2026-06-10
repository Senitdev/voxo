package com.example.voxo.contact

import android.content.Context
import android.provider.ContactsContract
fun getLocalPhoneContacts(context: Context): List<String> {
    val contactList = mutableListOf<String>()
    val contentResolver = context.contentResolver
    val cursor = contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
        null, null, null
    )
    cursor?.use {
        val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
        while (it.moveToNext()) {
            val rawNumber = it.getString(numberIndex)
            // Nettoyage basique : enlever les espaces, tirets et parenthèses
            val cleanedNumber = rawNumber.replace(Regex("[\\s\\-\\(\\)]"), "")
            if (cleanedNumber.isNotEmpty() && !contactList.contains(cleanedNumber)) {
                contactList.add(cleanedNumber)
            }
        }
    }
    return contactList
}
