package com.example.voxo.session

import android.content.Context

class UserManagement(context: Context) {
    private val prefs = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
    fun saveNom(nom: String){
        prefs.edit().putString("nom", nom).apply()
    }
    fun savePhone(phone: String){
        prefs.edit().putString("phone", phone).apply()
    }
    fun getNom(): String?{
        return prefs.getString("nom",null)
    }
    fun getPhone():String?{
        return prefs.getString("phone",null)
    }
}