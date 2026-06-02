package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.ui.AppViewModel
import com.example.ui.AppViewModelFactory
import com.example.ui.components.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.elegantDarkBackground

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 1. Edge to Edge mandatory configuration
        enableEdgeToEdge()

        // 2. Initialize Database & Repository
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = AppRepository(database.appDao())
        
        // 3. Setup Custom ViewModel Factory
        val factory = AppViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[AppViewModel::class.java]

        setContent {
            // Apply customized midnight theme
            MyApplicationTheme(darkTheme = true) {
                MainContentScreen(viewModel)
            }
        }
    }
}

enum class NavigationTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    DIRECTORY("Channels", Icons.Default.Tv),
    FAVORITES("Favorites", Icons.Default.Star),
    PLAYLISTS("Playlists", Icons.Default.ListAlt),
    HISTORY("History", Icons.Default.History)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContentScreen(viewModel: AppViewModel) {
    // Collect ViewModel States
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val filteredChannels by viewModel.filteredChannels.collectAsStateWithLifecycle()
    val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val recentChannels by viewModel.recentChannels.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    
    val selectedChannel by viewModel.selectedChannel.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedPlaylistId by viewModel.selectedPlaylistId.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(NavigationTab.DIRECTORY) }
    var isShowAddDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Sync Messages Alert
    LaunchedEffect(syncMessage) {
        syncMessage?.let { msg ->
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            viewModel.clearSyncMessage()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .elegantDarkBackground(),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Stream,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Carollo Stream",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                        
                        // Active Badge
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "IPTV PLAYER",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.statusBarsPadding()
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.navigationBarsPadding(),
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
            ) {
                NavigationTab.entries.forEach { tab ->
                    val isSelected = activeTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding(), bottom = innerPadding.calculateBottomPadding())
        ) {
            // Live Player Screen (Display at the top if channel is selected)
            AnimatedVisibility(
                visible = selectedChannel != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                selectedChannel?.let { channel ->
                    Column {
                        ChannelPlayer(
                            channel = channel,
                            allChannels = allChannels,
                            onChannelSelected = { viewModel.selectChannel(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16 / 9f)
                                .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            // Tab Navigation Switcher
            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    NavigationTab.DIRECTORY -> {
                        ChannelsTab(
                            channels = filteredChannels,
                            categories = categories,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            onCategorySelected = { viewModel.setSelectedCategory(it) },
                            onSearchChanged = { viewModel.setSearchQuery(it) },
                            onChannelSelected = { viewModel.selectChannel(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            playlists = playlists,
                            selectedPlaylistId = selectedPlaylistId,
                            onPlaylistFilterSelected = { viewModel.filterByPlaylist(it) }
                        )
                    }

                    NavigationTab.FAVORITES -> {
                        FavoritesTab(
                            channels = favoriteChannels,
                            onChannelSelected = { viewModel.selectChannel(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) }
                        )
                    }

                    NavigationTab.PLAYLISTS -> {
                        PlaylistsTab(
                            playlists = playlists,
                            channels = allChannels,
                            isSyncing = isSyncing,
                            onAddPlaylistClick = { isShowAddDialog = true },
                            onDeletePlaylist = { viewModel.deletePlaylist(it) }
                        )
                    }

                    NavigationTab.HISTORY -> {
                        HistoryTab(
                            recents = recentChannels,
                            onChannelSelected = { viewModel.selectChannel(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) }
                        )
                    }
                }
            }
        }
    }

    // Modal Add Playlist Dialog
    if (isShowAddDialog) {
        AddPlaylistDialog(
            onDismiss = { isShowAddDialog = false },
            onAddPlaylist = { name, url ->
                isShowAddDialog = false
                viewModel.addPlaylist(name, url)
            }
        )
    }
}
