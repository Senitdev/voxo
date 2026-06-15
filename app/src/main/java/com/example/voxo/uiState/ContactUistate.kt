package com.example.voxo.uiState

import com.example.voxo.model.TalkieContact
import com.example.voxo.response.FriendProfile


data class ContactUistate (
    val isLoading: Boolean=false,
    val error : String ? = null,
    val success : List<TalkieContact> =  emptyList(),
    val listContact :List<FriendProfile> =  emptyList()
)