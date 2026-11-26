package com.example.ui

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.GroundedFinderResult
import com.example.data.GroundedMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroundedFinderBottomSheet(
    initialMode: GroundedMode,
    userLocation: UserLocationAnchor,
    groundedState: UiState<GroundedFinderResult>?,
    onRunMapsLookup: (String) -> Unit,
    onRunSearchLookup: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }
    var query by remember(initialMode) {
        mutableStateOf(
            if (initialMode == GroundedMode.MAPS) {
                "24/7 hospitals with ICU and blood banks near ${userLocation.label}"
            } else {
                "Bangladesh Red Crescent and Sandhani blood bank emergency hotlines"
            }
        )
    }

    val mapsPresets = remember(userLocation.label) {
        listOf(
            "Hospitals with ICU near ${userLocation.label}",
            "Blood banks near ${userLocation.label}",
            "24/7 emergency clinics in ${userLocation.division}"
        )
    }
    val searchPresets = remember(userLocation.label) {
        listOf(
            "Bangladesh Red Crescent blood bank phone and address",
            "National emergency 999 ambulance and hospital helpline Bangladesh",
            "Blood donation eligibility rules in Bangladesh"
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Live Care & Places Lookup",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Get verified locations via Google Maps or up-to-date Bangladesh healthcare info via Google Search.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                GroundedMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = activeMode == mode,
                        onClick = {
                            activeMode = mode
                            query = if (mode == GroundedMode.MAPS) {
                                mapsPresets.first()
                            } else {
                                searchPresets.first()
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = GroundedMode.entries.size
                        ),
                        icon = {
                            Icon(
                                imageVector = if (mode == GroundedMode.MAPS) Icons.Filled.Map else Icons.Filled.Public,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    ) {
                        Text(if (mode == GroundedMode.MAPS) "Google Maps" else "Google Search")
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = if (activeMode == GroundedMode.MAPS) mapsPresets else searchPresets
                presets.forEach { preset ->
                    AssistChip(
                        onClick = {
                            query = preset
                            if (activeMode == GroundedMode.MAPS) onRunMapsLookup(preset)
                            else onRunSearchLookup(preset)
                        },
                        label = {
                            Text(
                                text = preset,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = {
                    Text(if (activeMode == GroundedMode.MAPS) "Search nearby hospitals or blood banks" else "Ask for live healthcare info")
                },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grounded_query_input")
            )

            Button(
                onClick = {
                    val trimmed = query.trim()
                    if (trimmed.isNotEmpty()) {
                        if (activeMode == GroundedMode.MAPS) onRunMapsLookup(trimmed)
                        else onRunSearchLookup(trimmed)
                    }
                },
                enabled = groundedState !is UiState.Loading && query.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("run_grounded_lookup_button")
            ) {
                Text(if (activeMode == GroundedMode.MAPS) "Search with Google Maps" else "Search with Google")
            }

            when (groundedState) {
                null -> Unit
                UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    ErrorCard(message = groundedState.message)
                }
                is UiState.Success -> {
                    val result = groundedState.data
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = result.summaryText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (result.mapsSources.isNotEmpty()) {
                                Text(
                                    text = "Google Maps",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                result.mapsSources.forEach { place ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(place.uri)))
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = place.title,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "Google Maps",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "Open ${place.title} in Google Maps",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (result.webSources.isNotEmpty()) {
                                Text(
                                    text = "Verified Search Sources",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    result.webSources.forEach { src ->
                                        AssistChip(
                                            onClick = {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.uri)))
                                            },
                                            label = {
                                                Text(
                                                    text = src.title,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                    contentDescription = "Open source",
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            if (!result.searchWidgetHtml.isNullOrBlank()) {
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            settings.javaScriptEnabled = false
                                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                            loadDataWithBaseURL(
                                                "https://www.google.com",
                                                result.searchWidgetHtml,
                                                "text/html",
                                                "UTF-8",
                                                null
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
