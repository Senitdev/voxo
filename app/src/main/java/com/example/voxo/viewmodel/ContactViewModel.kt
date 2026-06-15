package com.example.voxo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.voxo.intent.ContactLocalIntent
import com.example.voxo.repository.ContactRepository
import com.example.voxo.uiState.ContactLocalUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ContactViewModel(
    private val repository: ContactRepository
): ViewModel() {
    private val _localContact = MutableStateFlow(ContactLocalUiState())
    val localContact: StateFlow<ContactLocalUiState> = _localContact
    fun handleIntent(intent: ContactLocalIntent) {
        when (intent) {
           is  ContactLocalIntent.loadContact-> getContact(intent.phoneNumbers)
        }
    }

    private fun getContact(phoneNumbers: List<String>) {
        _localContact.value = _localContact.value.copy(
            isLoading = true,
            error = null
        )
        viewModelScope.launch {
            try {
                val result = repository.syncContacts(phoneNumbers)
                _localContact.value= _localContact.value.copy(
                    isLoading = false,
                    listContact = result,
                    error = null
                )
            } catch (e: Exception) {
              _localContact.value=_localContact.value.copy(
                  isLoading = false,
                  error = e.localizedMessage
              )
            }
        }
    }
}

