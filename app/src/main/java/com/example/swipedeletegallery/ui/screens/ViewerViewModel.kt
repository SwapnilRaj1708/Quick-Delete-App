package com.example.swipedeletegallery.ui.screens

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.pager.PagerState
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.swipedeletegallery.data.MediaFilter
import com.example.swipedeletegallery.data.MediaSort
import com.example.swipedeletegallery.data.model.MediaEntry
import com.example.swipedeletegallery.data.repo.MediaRepository
import com.example.swipedeletegallery.data.repo.MoveEngine
import com.example.swipedeletegallery.data.repo.QueueRepository
import com.example.swipedeletegallery.util.AllFilesAccess
import com.example.swipedeletegallery.worker.FlushMovesWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ViewerUiState(
    val media: List<MediaEntry> = emptyList(),
    val hasQueuedSinceLastFlush: Boolean = false,
    val stepsSinceLastQueueAction: Int = 0,
    val moveApprovalRequest: IntentSenderRequest? = null,
    val showMoveBlockedDialog: Boolean = false,
)

class ViewerViewModel(app: Application) : AndroidViewModel(app) {
    private val mediaRepo = MediaRepository(app)
    private val queueRepo = QueueRepository(app)

    private val _state = MutableStateFlow(ViewerUiState())
    val state: StateFlow<ViewerUiState> = _state

    private suspend fun tryFlushMovesForeground(): Boolean {
        val pending = queueRepo.getPending()
        val result = MoveEngine.flushPendingMoves(getApplication(), pending)
        return when (result) {
            is com.example.swipedeletegallery.data.repo.FlushMovesResult.Success -> {
                queueRepo.deleteByLocalIds(pending.map { it.localId })
                true
            }
            is com.example.swipedeletegallery.data.repo.FlushMovesResult.Blocked -> {
                // Keep queue for retry.
                false
            }
        }
    }

    fun load(bucketId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val media = if (bucketId == -1L) {
                mediaRepo.loadAllMedia(MediaFilter(), MediaSort.NewestFirst)
            } else {
                mediaRepo.loadBucketMedia(bucketId, MediaFilter(), MediaSort.NewestFirst)
            }
            _state.update { it.copy(media = media) }
        }
    }

    fun onViewedPage(page: Int) {
        _state.update { s ->
            if (!s.hasQueuedSinceLastFlush) s else s.copy(stepsSinceLastQueueAction = s.stepsSinceLastQueueAction + 1)
        }
        val steps = state.value.stepsSinceLastQueueAction
        if (state.value.hasQueuedSinceLastFlush && steps >= 10) {
            viewModelScope.launch(Dispatchers.IO) {
                flushIfNeeded(resetCounter = true)
            }
        }
    }

    fun queueDelete(entry: MediaEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            queueRepo.enqueue(entry)
            FlushMovesWorker.schedule(getApplication())
            _state.update { it.copy(hasQueuedSinceLastFlush = true, stepsSinceLastQueueAction = 0) }
        }
    }

    fun flushOnExit() {
        viewModelScope.launch(Dispatchers.IO) {
            flushIfNeeded(resetCounter = true)
        }
    }

    private suspend fun flushIfNeeded(resetCounter: Boolean) {
        if (queueRepo.pendingCount() <= 0) {
            if (resetCounter) _state.update { it.copy(hasQueuedSinceLastFlush = false, stepsSinceLastQueueAction = 0) }
            return
        }

        if (AllFilesAccess.hasAllFilesAccess()) {
            val ok = tryFlushMovesForeground()
            if (ok && resetCounter) _state.update { it.copy(hasQueuedSinceLastFlush = false, stepsSinceLastQueueAction = 0) }
            if (!ok) _state.update { it.copy(showMoveBlockedDialog = true) }
            return
        }

        if (Build.VERSION.SDK_INT >= 30) {
            val uris = queueRepo.getPendingUris()
            val intentSender = MediaStore.createWriteRequest(getApplication<Application>().contentResolver, uris).intentSender
            _state.update {
                it.copy(
                    moveApprovalRequest = IntentSenderRequest.Builder(intentSender).build(),
                )
            }
        } else {
            _state.update { it.copy(showMoveBlockedDialog = true) }
        }

        if (resetCounter) _state.update { it.copy(hasQueuedSinceLastFlush = false, stepsSinceLastQueueAction = 0) }
    }

    fun onMoveApprovalResult(approved: Boolean) {
        _state.update { it.copy(moveApprovalRequest = null) }
        if (!approved) {
            _state.update { it.copy(showMoveBlockedDialog = true) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val ok = tryFlushMovesForeground()
            if (!ok) _state.update { it.copy(showMoveBlockedDialog = true) }
        }
    }

    fun dismissMoveBlocked() {
        _state.update { it.copy(showMoveBlockedDialog = false) }
    }

    fun launchExternal(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        getApplication<Application>().startActivity(Intent.createChooser(intent, "Open with"))
    }

    fun openContainingFolder(entry: MediaEntry) {
        val rel = entry.relativePath?.trim()?.trimStart('/')?.trimEnd('/') ?: return
        // Best-effort: many OEM file managers understand this DocumentsProvider folder URI.
        val docUri = Uri.parse("content://com.android.externalstorage.documents/document/primary:$rel")
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(docUri, "vnd.android.document/directory")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            getApplication<Application>().startActivity(intent)
        } catch (_: Throwable) {
            // Ignore if device doesn't support opening folders this way.
        }
    }

    fun jump(pagerState: PagerState, delta: Int) {
        viewModelScope.launch {
            val target = (pagerState.currentPage + delta).coerceIn(0, (state.value.media.size - 1).coerceAtLeast(0))
            pagerState.scrollToPage(target)
        }
    }
}
