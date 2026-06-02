package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
) : Serializable

@Entity(tableName = "channels")
data class Channel(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val playlistId: Int = -1, // -1 for preloaded free channels
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val category: String = "General",
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long? = null,
    val clickCount: Int = 0
) : Serializable
