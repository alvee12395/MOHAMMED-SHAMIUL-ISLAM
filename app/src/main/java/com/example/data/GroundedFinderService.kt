package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LatLng
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import com.google.firebase.ai.type.retrievalConfig
import kotlinx.coroutines.withTimeout

data class MapsGroundedSource(
    val title: String,
    val uri: String,
    val placeId: String?
)

data class WebGroundedSource(
    val title: String,
    val uri: String
)

enum class GroundedMode {
    MAPS,
    SEARCH
}

data class GroundedFinderResult(
    val mode: GroundedMode,
    val query: String,
    val summaryText: String,
    val mapsSources: List<MapsGroundedSource> = emptyList(),
    val webSources: List<WebGroundedSource> = emptyList(),
    val searchWidgetHtml: String? = null
)

class GroundedFinderService {

    private val searchModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            tools = listOf(Tool.googleSearch())
        )
    }

    suspend fun searchNearbyWithGoogleMaps(
        query: String,
        areaLabel: String,
        latitude: Double,
        longitude: Double
    ): GroundedFinderResult {
        val config = retrievalConfig {
            latLng = LatLng(latitude = latitude, longitude = longitude)
            languageCode = "en"
        }
        val mapsModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            toolConfig = ToolConfig(retrievalConfig = config),
            tools = listOf(Tool.googleMaps())
        )

        val prompt = """
            You are assisting a user in $areaLabel, Bangladesh looking for medical care or blood services.
            Query: "$query"
            Provide a concise, helpful list of relevant hospitals, clinics, or blood banks nearby with addresses or practical details.
        """.trimIndent()

        val response = withTimeout(TIMEOUT_MS) {
            mapsModel.generateContent(prompt)
        }
        val text = response.text?.trim().orEmpty()
        if (text.isBlank()) {
            throw IllegalStateException("No response received from Google Maps grounding.")
        }

        val groundingMetadata = response.candidates.firstOrNull()?.groundingMetadata
        val mapSources = groundingMetadata?.groundingChunks
            ?.mapNotNull { chunk ->
                val maps = chunk.maps ?: return@mapNotNull null
                val title = maps.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val uri = maps.uri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                MapsGroundedSource(
                    title = title,
                    uri = uri,
                    placeId = maps.placeId
                )
            }
            ?.distinctBy { it.uri }
            .orEmpty()

        return GroundedFinderResult(
            mode = GroundedMode.MAPS,
            query = query,
            summaryText = text,
            mapsSources = mapSources
        )
    }

    suspend fun searchWithGoogleSearch(
        query: String,
        areaLabel: String
    ): GroundedFinderResult {
        val prompt = """
            Answer this query accurately for a user in $areaLabel, Bangladesh using current information:
            "$query"
            Keep the answer concise, well-structured, and include verified phone numbers, hours, or official guidelines when available.
        """.trimIndent()

        val response = withTimeout(TIMEOUT_MS) {
            searchModel.generateContent(prompt)
        }
        val text = response.text?.trim().orEmpty()
        if (text.isBlank()) {
            throw IllegalStateException("No response received from Google Search grounding.")
        }

        val groundingMetadata = response.candidates.firstOrNull()?.groundingMetadata
        val webSources = groundingMetadata?.groundingChunks
            ?.mapNotNull { chunk ->
                val web = chunk.web ?: return@mapNotNull null
                val title = web.title?.takeIf { it.isNotBlank() } ?: "Web Source"
                val uri = web.uri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                WebGroundedSource(title = title, uri = uri)
            }
            ?.distinctBy { it.uri }
            .orEmpty()

        return GroundedFinderResult(
            mode = GroundedMode.SEARCH,
            query = query,
            summaryText = text,
            webSources = webSources,
            searchWidgetHtml = groundingMetadata?.searchEntryPoint?.renderedContent
        )
    }

    private companion object {
        const val MODEL_NAME = "gemini-4-hydrogen"
        const val TIMEOUT_MS = 60_000L
    }
}
