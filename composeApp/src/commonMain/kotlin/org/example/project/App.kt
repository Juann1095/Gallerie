package org.example.project

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class Screen(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Home : Screen("Home", Icons.Default.Home)
    object Downloads : Screen("Downloads", Icons.Default.CloudDownload)
    object Settings : Screen("Settings", Icons.Default.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview
fun App() {
    val customGreen = Color(0xFF2E7D32) // A nice dark green
    val customPurple = Color(0xFFE1BEE7) // A light purple for cards

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = customGreen,
            onPrimary = Color.White,
            secondary = customGreen,
            onSecondary = Color.White,
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val repository = remember { PexelsRepository() }
            var photos by remember { mutableStateOf(emptyList<Photo>()) }
            var isLoading by remember { mutableStateOf(true) }
            var isRefreshing by remember { mutableStateOf(false) }
            var errorMessage by remember { mutableStateOf<String?>(null) }
            var searchQuery by remember { mutableStateOf("") }
            var isSearchActive by remember { mutableStateOf(false) }
            var selectedPhoto by remember { mutableStateOf<Photo?>(null) }
            var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
            
            val persistence = rememberDownloadPersistence()
            val downloadedPhotos = remember { mutableStateListOf<Photo>() }

            val focusManager = LocalFocusManager.current
            val scope = rememberCoroutineScope()
            val downloader = rememberImageDownloader()
            val sharingManager = rememberSharingManager()

            val performSearch = { isRefresh: Boolean ->
                focusManager.clearFocus()
                if (isRefresh) isRefreshing = true else isLoading = true
                errorMessage = null
                scope.launch {
                    try {
                        photos = if (searchQuery.isBlank()) {
                            repository.getCuratedPhotos()
                        } else {
                            repository.searchPhotos(searchQuery)
                        }
                    } catch (e: Exception) {
                        errorMessage = e.message
                    } finally {
                        isLoading = false
                        isRefreshing = false
                    }
                }
            }

            LaunchedEffect(Unit) {
                // Load persisted downloads
                val saved = persistence.loadDownloads()
                downloadedPhotos.addAll(saved)
                performSearch(false)
            }

            Scaffold(
                topBar = {
                    if (currentScreen == Screen.Home) {
                        TopAppBar(
                            title = {
                                if (isSearchActive) {
                                    TextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        placeholder = { Text("Search images...") },
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            disabledContainerColor = Color.Transparent,
                                        ),
                                        maxLines = 1,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { performSearch(false) })
                                    )
                                } else {
                                    Text("Gallerie")
                                }
                            },
                            navigationIcon = {
                                if (isSearchActive) {
                                    IconButton(onClick = { 
                                        isSearchActive = false
                                        searchQuery = ""
                                        performSearch(false)
                                    }) {
                                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                                    }
                                }
                            },
                            actions = {
                                if (isSearchActive) {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                } else {
                                    IconButton(onClick = { isSearchActive = true }) {
                                        Icon(Icons.Default.Search, contentDescription = "Search")
                                    }
                                }
                            }
                        )
                    } else {
                        TopAppBar(title = { Text(currentScreen.title) })
                    }
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = customGreen.copy(alpha = 0.05f) // Subtle green background
                    ) {
                        listOf(Screen.Home, Screen.Downloads, Screen.Settings).forEach { screen ->
                            NavigationBarItem(
                                icon = { Icon(screen.icon, contentDescription = screen.title) },
                                label = { Text(screen.title) },
                                selected = currentScreen == screen,
                                onClick = { 
                                    currentScreen = screen
                                    isSearchActive = false 
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = customGreen,
                                    selectedTextColor = customGreen,
                                    indicatorColor = customGreen.copy(alpha = 0.1f),
                                    unselectedIconColor = Color.Gray,
                                    unselectedTextColor = Color.Gray
                                )
                            )
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    when (currentScreen) {
                        Screen.Home -> {
                            HomeScreen(
                                isLoading = isLoading,
                                isRefreshing = isRefreshing,
                                errorMessage = errorMessage,
                                photos = photos,
                                onPhotoClick = { selectedPhoto = it },
                                onDownloadClick = { photo ->
                                    downloader.downloadImage(photo.src.original, "pexels-${photo.id}.jpg")
                                    if (!downloadedPhotos.any { it.id == photo.id }) {
                                        downloadedPhotos.add(0, photo)
                                        persistence.saveDownloads(downloadedPhotos)
                                    }
                                },
                                onShareClick = { photo ->
                                    sharingManager.shareText("Check out this photo by ${photo.photographer} on Gallerie: ${photo.url}")
                                },
                                onRefresh = { performSearch(true) },
                                onRetry = { performSearch(false) },
                                cardColor = customPurple
                            )
                        }
                        Screen.Downloads -> {
                            DownloadsScreen(
                                photos = downloadedPhotos,
                                onPhotoClick = { selectedPhoto = it },
                                onShareClick = { photo ->
                                    sharingManager.shareText("Check out this photo by ${photo.photographer} on Gallerie: ${photo.url}")
                                },
                                cardColor = customPurple
                            )
                        }
                        Screen.Settings -> {
                            SettingsScreen()
                        }
                    }

                    // Full Screen Overlay (Accessible from Home or Downloads)
                    AnimatedVisibility(
                        visible = selectedPhoto != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        selectedPhoto?.let { photo ->
                            FullScreenImage(
                                photo = photo,
                                onDismiss = { selectedPhoto = null },
                                onDownload = { 
                                    downloader.downloadImage(photo.src.original, "pexels-${photo.id}.jpg")
                                    if (!downloadedPhotos.any { it.id == photo.id }) {
                                        downloadedPhotos.add(0, photo)
                                        persistence.saveDownloads(downloadedPhotos)
                                    }
                                },
                                onShare = {
                                    sharingManager.shareText("Check out this photo by ${photo.photographer} on Gallerie: ${photo.url}")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    isLoading: Boolean,
    isRefreshing: Boolean,
    errorMessage: String?,
    photos: List<Photo>,
    onPhotoClick: (Photo) -> Unit,
    onDownloadClick: (Photo) -> Unit,
    onShareClick: (Photo) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    cardColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        if (isLoading && photos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (errorMessage != null && photos.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Connection Error",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Unable to reach Pexels. Please check your internet connection.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRetry) {
                    Text("Retry")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(photos) { photo ->
                    PhotoItem(
                        photo = photo,
                        showDownloadIcon = true,
                        onClick = { onPhotoClick(photo) },
                        onDownload = { onDownloadClick(photo) },
                        onShare = { onShareClick(photo) },
                        containerColor = cardColor
                    )
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(
    photos: List<Photo>, 
    onPhotoClick: (Photo) -> Unit,
    onShareClick: (Photo) -> Unit,
    cardColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    if (photos.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No recent downloads")
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(photos) { photo ->
                PhotoItem(
                    photo = photo,
                    showDownloadIcon = false,
                    onClick = { onPhotoClick(photo) },
                    onDownload = { /* No-op */ },
                    onShare = { onShareClick(photo) },
                    containerColor = cardColor
                )
            }
        }
    }
}

@Composable
fun SettingsScreen() {
    var isSubscribed by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Preferences",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .toggleable(
                    value = isSubscribed,
                    onValueChange = { isSubscribed = it },
                    role = Role.Checkbox
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSubscribed,
                onCheckedChange = null // null because the row is toggleable
            )
            Text(
                text = "Subscribe to Newsletter",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 16.dp)
            )
        }
    }
}

@Composable
fun PhotoItem(
    photo: Photo, 
    showDownloadIcon: Boolean,
    onClick: () -> Unit, 
    onDownload: () -> Unit,
    onShare: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column {
            Box {
                AsyncImage(
                    model = photo.src.medium,
                    contentDescription = photo.url,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    contentScale = ContentScale.Crop
                )
                
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                    }

                    if (showDownloadIcon) {
                        IconButton(
                            onClick = onDownload,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Download", tint = Color.White)
                        }
                    }
                }
            }
            Text(
                text = "By ${photo.photographer}",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
fun FullScreenImage(
    photo: Photo, 
    onDismiss: () -> Unit, 
    onDownload: () -> Unit,
    onShare: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onDismiss)
    ) {
        AsyncImage(
            model = photo.src.large,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small)
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
            }

            IconButton(
                onClick = onDownload,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small)
            ) {
                Icon(Icons.Default.Download, contentDescription = "Download", tint = Color.White)
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        Text(
            text = "Photographer: ${photo.photographer}",
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(24.dp)
                .background(Color.Black.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small)
                .padding(8.dp)
        )
    }
}
