package com.example.swipedeletegallery.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTopAppBarState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.swipedeletegallery.data.MediaSort
import com.example.swipedeletegallery.data.model.MediaKind
import com.example.swipedeletegallery.util.AllFilesAccess
import com.example.swipedeletegallery.util.DateFormatUtil
import com.example.swipedeletegallery.util.MediaPermissions

private enum class HomeTab { Timeline, Folders }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onOpenViewer: (startIndex: Int, bucketId: Long) -> Unit,
    onOpenFolder: (bucketId: Long) -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(HomeTab.Timeline) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { grantedMap ->
            val granted = grantedMap.values.all { it }
            if (granted) viewModel.refresh()
        },
    )

    val allFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { /* no-op */ },
    )

    val hasReadPermission = remember { mutableStateOf(MediaPermissions.hasAllReadPermissions(context)) }

    LaunchedEffect(Unit) {
        hasReadPermission.value = MediaPermissions.hasAllReadPermissions(context)
        if (hasReadPermission.value) {
            viewModel.refresh()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("SwipeDeleteGallery")
                        if (state.pendingCount > 0) {
                            Text(
                                text = "${state.pendingCount} queued",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showSortMenu = true }) {
                        Text("Sort")
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Newest first") },
                            onClick = { showSortMenu = false; viewModel.setSort(MediaSort.NewestFirst) },
                        )
                        DropdownMenuItem(
                            text = { Text("Oldest first") },
                            onClick = { showSortMenu = false; viewModel.setSort(MediaSort.OldestFirst) },
                        )
                        DropdownMenuItem(
                            text = { Text("Largest first") },
                            onClick = { showSortMenu = false; viewModel.setSort(MediaSort.LargestFirst) },
                        )
                    }

                    IconButton(onClick = { showFilterDialog = true }) {
                        Text("Filter")
                    }
                },
                scrollBehavior = androidx.compose.material3.TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState()),
            )
        },
    ) { padding ->
        if (!MediaPermissions.hasAllReadPermissions(context)) {
            PermissionRequestPanel(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                onRequest = {
                    permissionLauncher.launch(MediaPermissions.requiredReadPermissions())
                },
                onRequestAllFiles = {
                    allFilesLauncher.launch(AllFilesAccess.manageAllFilesIntent(context))
                },
            )
            return@Scaffold
        }

        Column(modifier = Modifier.padding(padding)) {
            TabRow(selectedTabIndex = selectedTab.ordinal) {
                Tab(
                    selected = selectedTab == HomeTab.Timeline,
                    onClick = { selectedTab = HomeTab.Timeline },
                    text = { Text("Timeline") },
                )
                Tab(
                    selected = selectedTab == HomeTab.Folders,
                    onClick = { selectedTab = HomeTab.Folders },
                    text = { Text("Folders") },
                )
            }

            when (selectedTab) {
                HomeTab.Timeline -> TimelineGrid(
                    items = state.timeline,
                    isLoading = state.isLoading,
                    onOpenViewer = { startIndex -> onOpenViewer(startIndex, -1L) },
                )

                HomeTab.Folders -> FolderGrid(
                    folders = state.folders,
                    isLoading = state.isLoading,
                    onOpenFolder = onOpenFolder,
                )
            }
        }

        if (showFilterDialog) {
            FilterDialog(
                imagesEnabled = state.filter.kinds.contains(MediaKind.Image),
                videosEnabled = state.filter.kinds.contains(MediaKind.Video),
                onImagesChanged = viewModel::toggleImages,
                onVideosChanged = viewModel::toggleVideos,
                onDismiss = { showFilterDialog = false },
            )
        }
    }
}

@Composable
private fun PermissionRequestPanel(
    modifier: Modifier,
    onRequest: () -> Unit,
    onRequestAllFiles: () -> Unit,
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Allow access to your photos and videos to browse and queue deletions.",
            style = MaterialTheme.typography.bodyLarge,
        )
        TextButton(onClick = onRequest) {
            Text("Grant media permissions")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Optional: enable All Files Access for instant background moves on Android 11+. Without it, moves may require a one-time approval prompt later.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onRequestAllFiles) {
            Text("Enable All Files Access")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineGrid(
    items: List<com.example.swipedeletegallery.data.model.MediaEntry>,
    isLoading: Boolean,
    onOpenViewer: (startIndex: Int) -> Unit,
) {
    val gridState = rememberLazyGridState()

    val currentDayLabel by remember(items, gridState) {
        derivedStateOf {
            val idx = gridState.firstVisibleItemIndex
            val millis = items.getOrNull(idx)?.dateTakenMillis ?: 0L
            DateFormatUtil.formatDay(millis)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(96.dp),
            state = gridState,
            contentPadding = PaddingValues(6.dp),
        ) {
            items(items.size) { index ->
                val item = items[index]
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onOpenViewer(index) },
                ) {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                    )
                    if (item.kind == MediaKind.Video) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text("VIDEO", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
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

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun FolderGrid(
    folders: List<com.example.swipedeletegallery.data.model.MediaFolder>,
    isLoading: Boolean,
    onOpenFolder: (bucketId: Long) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(folders.size) { index ->
                val folder = folders[index]
                Row(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onOpenFolder(folder.bucketId) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = folder.coverUri,
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(MaterialTheme.shapes.small),
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${folder.count} items",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun FilterDialog(
    imagesEnabled: Boolean,
    videosEnabled: Boolean,
    onImagesChanged: (Boolean) -> Unit,
    onVideosChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onImagesChanged(!imagesEnabled) }) {
                        Text(if (imagesEnabled) "Images: ON" else "Images: OFF")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onVideosChanged(!videosEnabled) }) {
                        Text(if (videosEnabled) "Videos: ON" else "Videos: OFF")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
