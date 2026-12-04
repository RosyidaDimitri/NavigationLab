package com.example.navigationlab.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.navigationlab.data.preferences.UserPreferencesRepository
import com.example.navigationlab.data.repository.FavoriteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class FavoritesViewModel(
    private val favoriteRepository: FavoriteRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    init {
        observeFavorites()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            combine(
                favoriteRepository.observeFavorites(),
                preferencesRepository.sortAscending
            ) { favorites, ascending ->

                val sortedFavorites = if (ascending) {
                    favorites.sortedBy { it.firstName.lowercase() }
                } else {
                    favorites.sortedByDescending { it.firstName.lowercase() }
                }

                FavoritesUiState(
                    favorites = sortedFavorites,
                    sortAscending = ascending
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun setSortAscending(value: Boolean) {
        viewModelScope.launch {
            preferencesRepository.saveSortAscending(value)
        }
    }
}