package org.example.project

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
actual fun rememberDownloadPersistence(): DownloadPersistence {
    val context = LocalContext.current
    return remember(context) {
        AndroidDownloadPersistence(context)
    }
}

class AndroidDownloadPersistence(context: Context) : DownloadPersistence {
    private val prefs = context.getSharedPreferences("downloads_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override fun saveDownloads(photos: List<Photo>) {
        val serialized = json.encodeToString(photos)
        prefs.edit().putString("downloaded_photos", serialized).apply()
    }

    override fun loadDownloads(): List<Photo> {
        val serialized = prefs.getString("downloaded_photos", null) ?: return emptyList()
        return try {
            json.decodeFromString<List<Photo>>(serialized)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
