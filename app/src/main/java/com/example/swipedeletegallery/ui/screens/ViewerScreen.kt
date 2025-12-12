package com.example.swipedeletegallery.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.swipedeletegallery.data.model.MediaKind
import com.example.swipedeletegallery.util.DateFormatUtil
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ViewerScreen(
    startIndex: Int,
    bucketId: Long,
    onExit: () -> Unit,
    viewModel: ViewerViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pendingApproval by remember { mutableStateOf<IntentSenderRequest?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var exitRequested by remember { mutableStateOf(false) }

    val approvalLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        onResult = { result ->
            val ok = result.resultCode == android.app.Activity.RESULT_OK
            viewModel.onMoveApprovalResult(ok)
            pendingApproval = null
            if (exitRequested) onExit()
        },
    )

    LaunchedEffect(bucketId) {
        viewModel.load(bucketId)
    }

    LaunchedEffect(state.moveApprovalRequest) {
        val req = state.moveApprovalRequest
        if (req != null) {
            pendingApproval = req
            approvalLauncher.launch(req)
        }
    }

    val pagerState = rememberPagerState(
        initialPage = startIndex.coerceIn(0, (state.media.size - 1).coerceAtLeast(0)),
        pageCount = { maxOf(1, state.media.size) },
    )

    LaunchedEffect(pagerState.currentPage) {
        viewModel.onViewedPage(pagerState.currentPage)
    }

    val current = state.media.getOrNull(pagerState.currentPage)

    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            delay(2000)
            controlsVisible = false
        }
    }

    LaunchedEffect(exitRequested, state.moveApprovalRequest) {
        if (exitRequested && state.moveApprovalRequest == null) {
            // Give the VM a moment to decide whether a system approval prompt is needed.
            delay(250)
            if (exitRequested && state.moveApprovalRequest == null) {
                onExit()
            }
        }
    }

    Scaffold(
        topBar = if (controlsVisible) {
            {
                TopAppBar(
                    title = {
                        Text(
                            text = current?.let { DateFormatUtil.formatDateTime(it.dateTakenMillis) } ?: "Viewer",
                            maxLines = 1,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            viewModel.flushOnExit()
                            exitRequested = true
                        }) { Text("Back") }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                current?.let {
                                    val intent = Intent(Intent.ACTION_VIEW)
                                        .setDataAndType(it.uri, it.mimeType)
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    viewModel.launchExternal(intent)
                                }
                            },
                        ) { Text("Open") }

                        IconButton(
                            onClick = {
                                current?.let { viewModel.openContainingFolder(it) }
                            },
                            enabled = current?.relativePath != null,
                        ) { Text("Folder") }
                    },
                )
            }
        } else {
            {}
        },
        bottomBar = if (controlsVisible) {
            {
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { viewModel.jump(pagerState, -1) }, enabled = pagerState.currentPage > 0) {
                        Text("←")
                    }
                    IconButton(
                        onClick = {
                            val entry = current ?: return@IconButton
                            viewModel.queueDelete(entry)
                            viewModel.jump(pagerState, +1)
                        },
                        enabled = current != null,
                    ) {
                        Text("Queue")
                    }
                    IconButton(
                        onClick = { viewModel.jump(pagerState, +1) },
                        enabled = pagerState.currentPage < (state.media.size - 1),
                    ) {
                        Text("→")
                    }
                }
            }
        } else {
            {}
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { controlsVisible = !controlsVisible })
                },
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
            ) { page ->
                val item = state.media.getOrNull(page)
                if (item == null) {
                    Box(Modifier.fillMaxSize())
                } else {
                    when (item.kind) {
                        MediaKind.Image -> ZoomableImage(uri = item.uri)
                        MediaKind.Video -> VideoPlayer(uri = item.uri)
                    }
                }
            }
        }

        if (pendingApproval != null) {
            // The system dialog will show; this is just a fallback.
        }

        if (state.showMoveBlockedDialog) {
            AlertDialog(
                onDismissRequest = viewModel::dismissMoveBlocked,
                title = { Text("Move needs approval") },
                text = {
                    Text(
                        if (Build.VERSION.SDK_INT >= 30) {
                            "Android requires approval to move media. Approve the prompt next time to flush the queue, or enable All Files Access for instant moves."
                        } else {
                            "Unable to move media right now."
                        },
                    )
                },
                confirmButton = {
                    TextButton(onClick = viewModel::dismissMoveBlocked) { Text("OK") }
                },
            )
        }
    }
}

@Composable
private fun ZoomableImage(uri: Uri) {
    // Implemented in a separate file for clarity.
    com.example.swipedeletegallery.ui.screens.zoom.ZoomableImage(uri)
}

@Composable
private fun VideoPlayer(uri: Uri) {
    com.example.swipedeletegallery.ui.screens.video.VideoPlayer(uri)
}
