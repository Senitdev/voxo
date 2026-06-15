package com.example.voxo.viewmodel

import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.voxo.contact.getLocalPhoneContacts
import com.example.voxo.intent.ContactIntent
import com.example.voxo.model.ContactStatus
import com.example.voxo.model.TalkieContact
import com.example.voxo.repository.ContactRepository
import com.example.voxo.response.FriendProfile
import com.example.voxo.uiState.ContactUistate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class TalkieViewModel(
) : ViewModel() {
    // Liste brute des contacts de l'application
    val repo= ContactRepository()
    private val _allcontactList = MutableStateFlow(ContactUistate())
    val contactList : StateFlow <ContactUistate> = _allcontactList
    fun handleIntent(intent: ContactIntent){
        when(intent){
            ContactIntent.loadContact -> fetchContact()
           //ContactIntent.loadContactLocal->getContact()
        }
    }
    private fun fetchContact(){
      viewModelScope.launch {
          _allcontactList.value=_allcontactList.value.copy(
              isLoading = true,
              error = null,

          )
          try {
              _allcontactList.value=_allcontactList.value.copy(
                  isLoading = false,
               //   success = result
              )

          }catch (e: Exception){
              _allcontactList.value=_allcontactList.value.copy(
                  error=e.localizedMessage
              )
          }
      }
    }



    // État du champ de recherche (vide par défaut)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // État d'activation de la barre de recherche en haut
    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = "" // Réinitialise la recherche si on ferme
    }
}
