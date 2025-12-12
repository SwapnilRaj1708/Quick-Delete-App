package com.example.swipedeletegallery.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.swipedeletegallery.data.MediaFilter
import com.example.swipedeletegallery.data.MediaSort
import com.example.swipedeletegallery.data.model.MediaEntry
import com.example.swipedeletegallery.data.model.MediaFolder
import com.example.swipedeletegallery.data.repo.MediaRepository
import com.example.swipedeletegallery.data.repo.QueueRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val sort: MediaSort = MediaSort.NewestFirst,
    val filter: MediaFilter = MediaFilter(),
    val folders: List<MediaFolder> = emptyList(),
    val timeline: List<MediaEntry> = emptyList(),
    val pendingCount: Int = 0,
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val mediaRepo = MediaRepository(app)
    private val queueRepo = QueueRepository(app)

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state

    fun refresh() {
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val filter = state.value.filter
            val sort = state.value.sort
            val folders = mediaRepo.loadFolders(filter, sort)
            val timeline = mediaRepo.loadAllMedia(filter, sort)
            val pendingCount = queueRepo.pendingCount()

            _state.update {
                it.copy(
                    isLoading = false,
                    folders = folders,
                    timeline = timeline,
                    pendingCount = pendingCount,
                )
            }
        }
    }

    fun setSort(sort: MediaSort) {
        _state.update { it.copy(sort = sort) }
        refresh()
    }

    fun toggleImages(enabled: Boolean) {
        val kinds = state.value.filter.kinds.toMutableSet()
        if (enabled) kinds.add(com.example.swipedeletegallery.data.model.MediaKind.Image) else kinds.remove(com.example.swipedeletegallery.data.model.MediaKind.Image)
        _state.update { it.copy(filter = it.filter.copy(kinds = kinds)) }
        refresh()
    }

    fun toggleVideos(enabled: Boolean) {
        val kinds = state.value.filter.kinds.toMutableSet()
        if (enabled) kinds.add(com.example.swipedeletegallery.data.model.MediaKind.Video) else kinds.remove(com.example.swipedeletegallery.data.model.MediaKind.Video)
        _state.update { it.copy(filter = it.filter.copy(kinds = kinds)) }
        refresh()
    }
}
