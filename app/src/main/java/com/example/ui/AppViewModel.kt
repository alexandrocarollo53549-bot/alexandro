package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.Channel
import com.example.data.Playlist
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AppViewModel(private val repository: AppRepository) : ViewModel() {

    // Synchronization / Loading States
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    // Active Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedPlaylistId = MutableStateFlow<Int?>(null) // null = check all playlists
    val selectedPlaylistId: StateFlow<Int?> = _selectedPlaylistId.asStateFlow()

    // Core Data Streams from Room
    val playlists: StateFlow<List<Playlist>> = repository.allPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChannels: StateFlow<List<Channel>> = repository.allChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteChannels: StateFlow<List<Channel>> = repository.favoriteChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentChannels: StateFlow<List<Channel>> = repository.recentChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Currently Playing Channel State
    private val _selectedChannel = MutableStateFlow<Channel?>(null)
    val selectedChannel: StateFlow<Channel?> = _selectedChannel.asStateFlow()

    // Dynamic Category lists combined with a default "All" category
    val categories: StateFlow<List<String>> = repository.allCategories
        .map { list -> listOf("All") + list }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    // Combined filtered channel flow for the search tab and primary screens
    val filteredChannels: StateFlow<List<Channel>> = combine(
        allChannels,
        _searchQuery,
        _selectedCategory,
        _selectedPlaylistId
    ) { channels, query, category, playlistId ->
        channels.filter { channel ->
            val matchesSearch = query.isEmpty() ||
                    channel.name.contains(query, ignoreCase = true) ||
                    channel.category.contains(query, ignoreCase = true)
            
            val matchesCategory = category == "All" ||
                    channel.category.equals(category, ignoreCase = true)
            
            val matchesPlaylist = playlistId == null ||
                    channel.playlistId == playlistId

            matchesSearch && matchesCategory && matchesPlaylist
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Safely check if database is empty by querying the first state of repository's channel flow
        viewModelScope.launch {
            try {
                val initial = repository.allChannels.first()
                if (initial.isEmpty()) {
                    Log.d("AppViewModel", "No channels found. Preseeding defaults...")
                    repository.preseedDefaultChannels()
                }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Error checking/preseeding channels: ${e.message}", e)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun filterByPlaylist(playlistId: Int?) {
        _selectedPlaylistId.value = playlistId
    }

    fun selectChannel(channel: Channel) {
        _selectedChannel.value = channel
        viewModelScope.launch {
            repository.markChannelPlayed(channel.id)
        }
    }

    fun toggleFavorite(channel: Channel) {
        viewModelScope.launch {
            repository.toggleFavorite(channel.id, !channel.isFavorite)
            // If the favorited channel is currently playing, update local UI state holding it
            if (_selectedChannel.value?.id == channel.id) {
                _selectedChannel.value = _selectedChannel.value?.copy(isFavorite = !channel.isFavorite)
            }
        }
    }

    fun addPlaylist(name: String, url: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = "Downloading and parsing IPTV Playlist..."
            val success = repository.addPlaylistAndSync(name, url)
            if (success) {
                _syncMessage.value = "Playlist '$name' synchronized successfully!"
            } else {
                _syncMessage.value = "Failed to parse M3U. Check network, format, or URL."
            }
            _isSyncing.value = false
        }
    }

    fun deletePlaylist(playlistId: Int) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            // If playing a channel that belonged to this deleted playlist, stop playback
            val currentPlayback = _selectedChannel.value
            if (currentPlayback != null && currentPlayback.playlistId == playlistId) {
                _selectedChannel.value = null
            }
            // Reset playlist filters if active
            if (_selectedPlaylistId.value == playlistId) {
                _selectedPlaylistId.value = null
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }
}

class AppViewModelFactory(private val repository: AppRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AppViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
