package org.example.project

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class PexelsResponse(
    val photos: List<Photo>
)

@Serializable
data class Photo(
    val id: Int,
    val url: String,
    val photographer: String,
    val src: PhotoSource
)

@Serializable
data class PhotoSource(
    val medium: String,
    val large: String,
    val original: String
)

class PexelsRepository {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
            })
        }
    }

    private val apiKey = "Y9u4p4o6S65F0YC8hnlsmDQ3RHpVwOBmYDVaMquBTIMNASucgUZtOphq"

    suspend fun getCuratedPhotos(): List<Photo> {
        val response: PexelsResponse = client.get("https://api.pexels.com/v1/curated?per_page=20") {
            header("Authorization", apiKey)
        }.body()
        return response.photos
    }

    suspend fun searchPhotos(query: String): List<Photo> {
        val response: PexelsResponse = client.get("https://api.pexels.com/v1/search?query=$query&per_page=20") {
            header("Authorization", apiKey)
        }.body()
        return response.photos
    }
}
