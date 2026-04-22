package org.example.project

import androidx.compose.runtime.Composable

expect @Composable
fun rememberDownloadPersistence(): DownloadPersistence

interface DownloadPersistence {
    fun saveDownloads(photos: List<Photo>)
    fun loadDownloads(): List<Photo>
}
