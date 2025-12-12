package com.example.swipedeletegallery.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.swipedeletegallery.data.MediaSort
import com.example.swipedeletegallery.util.DateFormatUtil

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FolderScreen(
    bucketId: Long,
    onBack: () -> Unit,
    onOpenViewer: (startIndex: Int) -> Unit,
    viewModel: FolderViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showSortMenu by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val currentDayLabel by remember(state.media, gridState) {
        derivedStateOf {
            val idx = gridState.firstVisibleItemIndex
            val millis = state.media.getOrNull(idx)?.dateTakenMillis ?: 0L
            DateFormatUtil.formatDay(millis)
        }
    }

    LaunchedEffect(bucketId) {
        viewModel.refresh(bucketId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Folder") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Text("Back") }
                },
                actions = {
                    IconButton(onClick = { showSortMenu = true }) {
                        Text("Sort")
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Newest first") },
                            onClick = { showSortMenu = false; viewModel.setSort(bucketId, MediaSort.NewestFirst) },
                        )
                        DropdownMenuItem(
                            text = { Text("Oldest first") },
                            onClick = { showSortMenu = false; viewModel.setSort(bucketId, MediaSort.OldestFirst) },
                        )
                        DropdownMenuItem(
                            text = { Text("Largest first") },
                            onClick = { showSortMenu = false; viewModel.setSort(bucketId, MediaSort.LargestFirst) },
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(96.dp),
                state = gridState,
                contentPadding = PaddingValues(6.dp),
            ) {
                items(state.media.size) { index ->
                    val item = state.media[index]
                    AsyncImage(
                        model = item.uri,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(2.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onOpenViewer(index) }
                            .fillMaxWidth()
                            .height(96.dp),
                    )
                }
            }

            if (gridState.isScrollInProgress && currentDayLabel.isNotBlank()) {
                AssistChip(
                    onClick = { /* no-op */ },
                    label = { Text(currentDayLabel) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp),
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    ),
                )
            }

            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}
