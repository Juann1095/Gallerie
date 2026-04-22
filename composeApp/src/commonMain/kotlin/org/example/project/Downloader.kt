package org.example.project

import androidx.compose.runtime.Composable

expect @Composable
fun rememberImageDownloader(): ImageDownloader

interface ImageDownloader {
    fun downloadImage(url: String, fileName: String)
}
