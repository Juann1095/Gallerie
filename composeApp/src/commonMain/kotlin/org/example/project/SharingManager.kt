package org.example.project

import androidx.compose.runtime.Composable

expect @Composable
fun rememberSharingManager(): SharingManager

interface SharingManager {
    fun shareText(text: String, title: String = "Share via")
}
