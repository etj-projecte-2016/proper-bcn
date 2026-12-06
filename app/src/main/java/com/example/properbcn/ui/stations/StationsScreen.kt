@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.properbcn.ui.stations

import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.properbcn.domain.model.MetroLine
import com.example.properbcn.domain.model.MetroStation
import com.example.properbcn.ui.home.TmbLineColors
import com.example.properbcn.ui.home.UrbanContrastLineColors
import com.example.properbcn.ui.home.properStationsBackgroundColor

@Composable
fun StationsScreen(viewModel: StationsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val errorMessage = state.errorMessage
    Column(
        modifier.fillMaxSize()
            .background(properStationsBackgroundColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
            .padding(top = 20.dp)
    ) {
        LineSelector(state.lines, state.selectedLineId, viewModel::selectLine)
        Spacer(Modifier.height(28.dp))
        ExpressiveTitle()
        Spacer(Modifier.height(20.dp))
        StationSearch(state.query, viewModel::setQuery)
        if (state.isOffline && errorMessage != null) {
            Text(errorMessage, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.fillMaxSize()) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.stations.isNotEmpty() -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.stations, key = { it.id }) { station ->
                        StationRow(station, state.lines, station.id in state.favoriteStationIds, viewModel::toggleFavorite)
                    }
                }
                errorMessage != null -> MessageState(errorMessage, "Reintentar") { viewModel.refreshCatalog(true) }
                else -> MessageState("No se han encontrado estaciones", "Limpiar filtros") { viewModel.clearFilters() }
            }
        }
    }
}

@Composable
private fun LineSelector(lines: List<MetroLine>, selectedId: Int?, onSelect: (Int?) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterPill("TODAS", selectedId == null) { onSelect(null) }
        lines.sortedBy { it.id }.forEach { line ->
            FilterPill(line.name.uppercase(), selectedId == line.id) { onSelect(line.id) }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    val background by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.inverseSurface else MaterialTheme.colorScheme.surfaceContainerLowest,
        animationSpec = motion.defaultEffectsSpec(),
        label = "line filter color"
    )
    val contentColor = if (selected) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurface
    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 16.dp else 14.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "line filter padding"
    )
    Box(
        modifier = Modifier
            .height(48.dp)
            .wrapContentWidth()
            .widthIn(min = 64.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { stateDescription = if (selected) "Seleccionado" else "No seleccionado" },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.height(30.dp),
            shape = RoundedCornerShape(50),
            color = background,
            contentColor = contentColor
        ) {
            Box(Modifier.padding(horizontal = horizontalPadding), contentAlignment = Alignment.Center) {
                Text(label, style = MaterialTheme.typography.titleMedium, fontSize = 20.sp, fontWeight = FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

@Composable
private fun StationSearch(query: String, onQueryChange: (String) -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.height(52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, contentDescription = "Buscar estaciones", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.size(10.dp))
            BasicTextField(value = query, onValueChange = onQueryChange, modifier = Modifier.fillMaxWidth(), singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface), decorationBox = { field -> if (query.isEmpty()) Text("Buscar estación", color = MaterialTheme.colorScheme.onSurfaceVariant); field() })
        }
    }
}

@Composable
fun StationRow(station: MetroStation, lines: List<MetroLine>, isFavorite: Boolean, onFavoriteToggle: (Int) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier.widthIn(max = 96.dp),
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                station.lines.distinctBy { it.lineId }.sortedBy { it.lineId }.forEach { relation ->
                    val line = lines.firstOrNull { it.id == relation.lineId }
                    LineBadge(line?.name ?: "L${relation.lineId}", line)
                }
            }
            Spacer(Modifier.size(12.dp))
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            FavoriteButton(
                stationName = station.name,
                contentDescription = "Abrir estación ${station.name}",
                isFavorite = isFavorite,
                onClick = { onFavoriteToggle(station.id) }
            )
        }
    }
}

@Composable
private fun FavoriteButton(
    stationName: String,
    contentDescription: String? = null,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isFavorite) 1.12f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "favorite icon scale"
    )
    androidx.compose.material3.IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .semantics {
                this.contentDescription = if (isFavorite) "Quitar ${stationName} de favoritos" else "Añadir ${stationName} a favoritos"
                stateDescription = if (isFavorite) "Favorita" else "No favorita"
            }
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = null,
            tint = if (isFavorite) com.example.properbcn.ui.home.ProperBrandColors.violet else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(26.dp).graphicsLayer { scaleX = scale; scaleY = scale }
        )
    }
}

@Composable
private fun LineBadge(label: String, line: MetroLine?) {
    val color = line?.let(UrbanContrastLineColors::forLine) ?: MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(14.dp),
        color = color,
        contentColor = UrbanContrastLineColors.contentColor(color)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun MessageState(message: String, action: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(message, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onClick) { Text(action) }
    }
}

@Composable
private fun lineColor(line: MetroLine): Color = try { Color(AndroidColor.parseColor("#${line.colorHex ?: "495DFE"}")) } catch (_: IllegalArgumentException) { MaterialTheme.colorScheme.primary }
