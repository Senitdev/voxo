package com.example.voxo.uiState
import com.example.voxo.model.TalkieContact
import com.example.voxo.response.FriendProfile

data class ContactLocalUiState (
    val isLoading: Boolean=false,
    val error : String ? = null,
    val listContact :List<TalkieContact> =  emptyList()
)