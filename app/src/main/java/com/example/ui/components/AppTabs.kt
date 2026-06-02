package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.Channel
import com.example.data.Playlist
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ChannelsTab(
    channels: List<Channel>,
    categories: List<String>,
    selectedCategory: String,
    searchQuery: String,
    onCategorySelected: (String) -> Unit,
    onSearchChanged: (String) -> Unit,
    onChannelSelected: (Channel) -> Unit,
    onToggleFavorite: (Channel) -> Unit,
    playlists: List<Playlist>,
    selectedPlaylistId: Int?,
    onPlaylistFilterSelected: (Int?) -> Unit
) {
    var selectedType by remember { mutableStateOf("Canais") } // "Canais", "Filmes", "Séries"

    // Grouping counts dynamically
    val typeCounts = remember(channels) {
        var canaisCount = 0
        var filmesCount = 0
        var seriesCount = 0
        
        channels.forEach { channel ->
            when (channel.determineStreamType()) {
                "Canais" -> canaisCount++
                "Filmes" -> filmesCount++
                "Séries" -> seriesCount++
            }
        }
        Triple(canaisCount, filmesCount, seriesCount)
    }

    // Filter list according to modern sub-tabs
    val filteredByType = remember(channels, selectedType) {
        channels.filter { it.determineStreamType() == selectedType }
    }

    // Adapt category tags based on the active stream type (Canais / Filmes / Séries)
    val availableCategoriesForType = remember(filteredByType) {
        val uniqueCategories = filteredByType.map { it.category }.distinct().filter { it.isNotBlank() }
        listOf("All") + uniqueCategories
    }

    // Sync query results or fallback categories
    val displayedChannels = remember(filteredByType, selectedCategory) {
        if (selectedCategory == "All") {
            filteredByType
        } else {
            filteredByType.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChanged,
            placeholder = { Text("Search 1000+ live streams...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchChanged("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear Search")
                    }
                }
            } else null,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("channel_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            singleLine = true
        )

        // Playlists filter chips (if multiple playlists exist)
        if (playlists.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedPlaylistId == null,
                        onClick = { onPlaylistFilterSelected(null) },
                        label = { Text("All Playlists") }
                    )
                }
                items(playlists) { playlist ->
                    FilterChip(
                        selected = selectedPlaylistId == playlist.id,
                        onClick = { onPlaylistFilterSelected(playlist.id) },
                        label = { Text(playlist.name) }
                    )
                }
            }
        }

        // --- SECTION SWITCHER CANAIS / FILMES / SÉRIES ---
        // Clean high-fidelity layout for selecting active view category
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val types = listOf(
                Triple("Canais", Icons.Default.LiveTv, typeCounts.first),
                Triple("Filmes", Icons.Default.Movie, typeCounts.second),
                Triple("Séries", Icons.Default.MovieFilter, typeCounts.third)
            )
            
            types.forEach { (type, icon, count) ->
                val isSelected = selectedType == type
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .clickable { 
                            selectedType = type
                            // Reset local category to All to ensure content renders immediately
                            onCategorySelected("All")
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                        }
                    ),
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        }
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = type,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = type,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = "$count item${if (count != 1) "s" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Categories selector row (filtered for current selectType)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(availableCategoriesForType) { category ->
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Channels response grid
        if (displayedChannels.isEmpty()) {
            EmptyStatePlaceholder(
                icon = if (selectedType == "Filmes") Icons.Default.Movie else if (selectedType == "Séries") Icons.Default.MovieFilter else Icons.Default.Tv,
                title = "No $selectedType found",
                description = "Try expanding your category parameters, editing your search query, or importing an IPTV playlist."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayedChannels, key = { it.id }) { channel ->
                    ChannelCard(
                        channel = channel,
                        onClick = { onChannelSelected(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                        modifier = Modifier.testTag("channel_grid_item_${channel.id}")
                    )
                }
            }
        }
    }
}

@Composable
fun FavoritesTab(
    channels: List<Channel>,
    onChannelSelected: (Channel) -> Unit,
    onToggleFavorite: (Channel) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Your Favorite Streams",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        if (channels.isEmpty()) {
            EmptyStatePlaceholder(
                icon = Icons.Default.Star,
                title = "No Favorites Starred",
                description = "Tap the star icon on any channel in other lists to add it here for ultra-fast, customized streaming access."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                items(channels, key = { it.id }) { channel ->
                    ChannelCard(
                        channel = channel,
                        onClick = { onChannelSelected(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                        modifier = Modifier.testTag("favorite_grid_item_${channel.id}")
                    )
                }
            }
        }
    }
}

@Composable
fun PlaylistsTab(
    playlists: List<Playlist>,
    channels: List<Channel>,
    isSyncing: Boolean,
    onAddPlaylistClick: () -> Unit,
    onDeletePlaylist: (Int) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Imported Playlists (${playlists.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onAddPlaylistClick,
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("playlist_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Playlist")
                }
            }

            if (isSyncing) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(strokeWidth = 3.dp, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Processing playlist, please wait...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (playlists.isEmpty()) {
                EmptyStatePlaceholder(
                    icon = Icons.Default.ListAlt,
                    title = "No Custom Playlists",
                    description = "We pre-installed a variety of active global channels for you! Add custom M3U playlists to import your personal subscriptions."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        val streamCount = channels.count { it.playlistId == playlist.id }
                        PlaylistCard(
                            playlist = playlist,
                            count = streamCount,
                            onDelete = { onDeletePlaylist(playlist.id) },
                            modifier = Modifier.testTag("playlist_item_card_${playlist.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTab(
    recents: List<Channel>,
    onChannelSelected: (Channel) -> Unit,
    onToggleFavorite: (Channel) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Recently Streams History",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        if (recents.isEmpty()) {
            EmptyStatePlaceholder(
                icon = Icons.Default.History,
                title = "History is Empty",
                description = "Any live channels you stream will appear here so you can rapidly jump back in later."
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                items(recents, key = { it.id }) { channel ->
                    HistoryRowItem(
                        channel = channel,
                        onClick = { onChannelSelected(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) }
                    )
                }
            }
        }
    }
}

// Low-Level Composables

@Composable
fun ChannelCard(
    channel: Channel,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Logo & Category row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = null,
                        error = coil.compose.rememberAsyncImagePainter(
                            model = "https://cdn-icons-png.flaticon.com/512/3172/3172558.png"
                        ),
                        placeholder = coil.compose.rememberAsyncImagePainter(
                            model = "https://cdn-icons-png.flaticon.com/512/3172/3172558.png"
                        ),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                    )

                    // Category label
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = channel.category,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Name & Type indicators
                Column {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val streamType = channel.determineStreamTypePortuguese()
                    Text(
                        text = streamType,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (streamType == "FILME") {
                            MaterialTheme.colorScheme.secondary
                        } else if (streamType == "SÉRIE") {
                            Color(0xFFFF9800)
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Favorite overlay button in top corner
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .testTag("star_button_${channel.id}")
            ) {
                Icon(
                    imageVector = if (channel.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Favorite star",
                    tint = if (channel.isFavorite) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun PlaylistCard(
    playlist: Playlist,
    count: Int,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Dvr,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = playlist.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$count Live Channels Loaded",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "•",
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val dateFormatted = remember(playlist.createdAt) {
                        try {
                            val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                            sdf.format(Date(playlist.createdAt))
                        } catch (e: Exception) {
                            "Imported"
                        }
                    }
                    Text(
                        text = "Added $dateFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_playlist_btn_${playlist.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Delete Playlist",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun HistoryRowItem(
    channel: Channel,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AsyncImage(
                    model = channel.logoUrl,
                    contentDescription = null,
                    error = coil.compose.rememberAsyncImagePainter(
                        model = "https://cdn-icons-png.flaticon.com/512/3172/3172558.png"
                    ),
                    placeholder = coil.compose.rememberAsyncImagePainter(
                        model = "https://cdn-icons-png.flaticon.com/512/3172/3172558.png"
                    ),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Last watched: " + remember(channel.lastPlayedAt) {
                            val time = channel.lastPlayedAt ?: System.currentTimeMillis()
                            val diff = System.currentTimeMillis() - time
                            when {
                                diff < 60_000 -> "Just now"
                                diff < 3600_000 -> "${diff / 60_000} mins ago"
                                diff < 86400_000 -> "${diff / 3600_000} hours ago"
                                else -> {
                                    val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                                    sdf.format(Date(time))
                                }
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (channel.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                    contentDescription = null,
                    tint = if (channel.isFavorite) Color(0xFFFFC107) else MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun EmptyStatePlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.7f)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

/**
 * Helper extension functions to determine whether a channel is a live TV Channel ("Canais"),
 * a Movie ("Filmes"), or a TV Show/Series ("Séries") based on its attributes.
 */
fun Channel.determineStreamType(): String {
    val categoryLower = this.category.lowercase(Locale.ROOT)
    val nameLower = this.name.lowercase(Locale.ROOT)
    
    return when {
        // Series matches
        categoryLower.contains("series") || categoryLower.contains("série") || categoryLower.contains("show") || 
        categoryLower.contains("episode") || nameLower.contains("série") || nameLower.contains("series") || 
        nameLower.contains("temporada") -> "Séries"
        
        // Movies matches
        categoryLower.contains("movie") || categoryLower.contains("filme") || categoryLower.contains("cinema") || 
        categoryLower.contains("cine") || nameLower.contains("movies") || nameLower.contains("filme") || 
        nameLower.contains("cinema") -> "Filmes"
        
        // Live channels default
        else -> "Canais"
    }
}

fun Channel.determineStreamTypePortuguese(): String {
    return when (this.determineStreamType()) {
        "Séries" -> "SÉRIE"
        "Filmes" -> "FILME"
        else -> "CANAL TV"
    }
}
