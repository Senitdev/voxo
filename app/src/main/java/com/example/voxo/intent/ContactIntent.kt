package com.example.voxo.intent

import com.example.voxo.model.TalkieContact
import com.example.voxo.navigation.Screen

sealed  class ContactIntent {
    data object  loadContact:ContactIntent()
  //  data object  loadContactLocal: ContactIntent()
}