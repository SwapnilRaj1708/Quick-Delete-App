package com.example.swipedeletegallery.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.swipedeletegallery.data.MediaFilter
import com.example.swipedeletegallery.data.MediaSort
import com.example.swipedeletegallery.data.model.MediaEntry
import com.example.swipedeletegallery.data.repo.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FolderUiState(
    val isLoading: Boolean = false,
    val sort: MediaSort = MediaSort.NewestFirst,
    val filter: MediaFilter = MediaFilter(),
    val media: List<MediaEntry> = emptyList(),
)

class FolderViewModel(app: Application) : AndroidViewModel(app) {
    private val mediaRepo = MediaRepository(app)

    private val _state = MutableStateFlow(FolderUiState())
    val state: StateFlow<FolderUiState> = _state

    fun refresh(bucketId: Long) {
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val filter = state.value.filter
            val sort = state.value.sort
            val media = mediaRepo.loadBucketMedia(bucketId, filter, sort)
            _state.update { it.copy(isLoading = false, media = media) }
        }
    }

    fun setSort(bucketId: Long, sort: MediaSort) {
        _state.update { it.copy(sort = sort) }
        refresh(bucketId)
    }
}
