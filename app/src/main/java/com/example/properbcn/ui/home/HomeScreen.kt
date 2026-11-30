@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.properbcn.ui.home

import android.content.res.Configuration
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.core.Animatable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath
import com.example.properbcn.domain.model.MetroArrival
import com.example.properbcn.domain.model.MetroArrivalResult
import com.example.properbcn.ui.metro.MetroUiError
import com.example.properbcn.ui.metro.MetroUiState
import com.example.properbcn.ui.metro.MetroViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sign

@Composable
private fun LegacyHomeScreen(
    viewModel: MetroViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    var selectedDestination by remember { mutableStateOf(HomeDestination.Home) }
    var message by remember { mutableStateOf<String?>(null) }
    var isFavorite by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadArrivals() }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Box(modifier = Modifier.weight(1f)) {
            when (selectedDestination) {
                HomeDestination.Home -> HomeContent(
                state = state,
                onRefresh = viewModel::refreshArrivals,
                onFavorite = { isFavorite = !isFavorite },
                onSettings = { message = "Ajustes estará disponible próximamente" },
                onMessageShown = { message = null },
                message = message,
                    isRefreshing = isRefreshing,
                    isFavorite = isFavorite,
                modifier = Modifier.fillMaxSize()
            )
                HomeDestination.Stations,
                HomeDestination.Favorites -> PlaceholderDestinationScreen(selectedDestination)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            FloatingNavigationBar(
                selectedDestination = selectedDestination,
                onDestinationSelected = { destination -> selectedDestination = destination }
            )
        }
    }
}

@Composable
private fun PlaceholderDestinationScreen(
    destination: HomeDestination,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Pantalla ${destination.label}",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

enum class HomeDestination(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Home("Inicio", Icons.Rounded.Home),
    Stations("Estaciones", Icons.AutoMirrored.Rounded.List),
    Favorites("Favoritos", Icons.Rounded.FavoriteBorder)
}

@Composable
fun FloatingNavigationBar(
    selectedDestination: HomeDestination,
    onDestinationSelected: (HomeDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    val destinations = HomeDestination.entries
    val selectedIndex = destinations.indexOf(selectedDestination)
    val motionScheme = MaterialTheme.motionScheme
    var initialized by remember { mutableStateOf(false) }
    var direction by remember { mutableStateOf(0f) }
    val pillPosition = remember { Animatable(0f) }
    val pillStretch = remember { Animatable(1f) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        BoxWithConstraints(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            val itemWidth = (maxWidth - 8.dp) / destinations.size.toFloat()
        val pillWidth = itemWidth * 0.94f
        val targetX = (itemWidth + 4.dp) * selectedIndex.toFloat() + (itemWidth - pillWidth) / 2

        LaunchedEffect(targetX) {
            if (!initialized) {
                pillPosition.snapTo(targetX.value)
                initialized = true
                return@LaunchedEffect
            }

            val travel = targetX.value - pillPosition.value
            if (travel == 0f) return@LaunchedEffect
            direction = sign(travel)

            launch {
                pillPosition.animateTo(
                    targetValue = targetX.value,
                    animationSpec = motionScheme.fastSpatialSpec()
                )
            }
            pillStretch.animateTo(1.04f, motionScheme.fastSpatialSpec())
            pillStretch.animateTo(1f, motionScheme.fastSpatialSpec())
        }

        Box(
            modifier = Modifier
                .offset {
                    val leadingOffset = direction * pillWidth.value * (pillStretch.value - 1f) * 0.12f
                    androidx.compose.ui.unit.IntOffset(
                        x = (pillPosition.value + leadingOffset).dp.roundToPx(),
                        y = 0
                    )
                }
                .width(pillWidth * pillStretch.value)
                .height(56.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.tertiaryContainer)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { destination ->
                FloatingNavigationItem(
                    destination = destination,
                    selected = selectedDestination == destination,
                    onClick = { onDestinationSelected(destination) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        }
    }
}

@Composable
private fun FloatingNavigationItem(
    destination: HomeDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (selected) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .height(56.dp)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab
            )
            .semantics {
                contentDescription = destination.label
                stateDescription = if (selected) "Seleccionado" else "No seleccionado"
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(destination.icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(26.dp))
            Text(destination.label, color = contentColor, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
fun HomeScreen(
    viewModel: MetroViewModel,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    var message by remember { mutableStateOf<String?>(null) }
    var isFavorite by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadArrivals() }

    HomeContent(
        state = state,
        onRefresh = viewModel::refreshArrivals,
        onFavorite = { isFavorite = !isFavorite },
        onSettings = onOpenSettings,
        onMessageShown = { message = null },
        message = message,
        isRefreshing = isRefreshing,
        isFavorite = isFavorite,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    )
}

@Composable
private fun HomeContent(
    state: MetroUiState,
    onRefresh: () -> Unit,
    onFavorite: () -> Unit,
    onSettings: () -> Unit,
    onMessageShown: () -> Unit,
    message: String?,
    isRefreshing: Boolean = false,
    isFavorite: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Header(onSettings)
        Text(
            text = "Tu próximo metro",
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.padding(top = 8.dp, start = 8.dp, bottom = 8.dp)
        )
        when (state) {
            MetroUiState.Loading -> LoadingContent()
            is MetroUiState.Success -> ArrivalContent(state.result, onRefresh, onFavorite, isRefreshing, isFavorite)
            is MetroUiState.Empty -> EmptyContent(state.result, onRefresh)
            is MetroUiState.Error -> ErrorContent(state.type, onRefresh)
        }
        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { contentDescription = message }
            )
            LaunchedEffect(message) {
                delay(2500)
                onMessageShown()
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Header(onSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        MetroLogo()
        Spacer(Modifier.width(14.dp))
        Text("Proper BCN", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        IconButton(
            onClick = onSettings,
            modifier = Modifier.size(48.dp).semantics { contentDescription = "Ajustes" }
        ) { Icon(Icons.Rounded.Settings, contentDescription = null) }
    }
}

@Composable
private fun MetroLogo() {
    Box(
        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(4.dp)).background(ProperBrandColors.violet),
        contentAlignment = Alignment.Center
    ) {
        Text("M", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun ArrivalContent(
    result: MetroArrivalResult,
    onRefresh: () -> Unit,
    onFavorite: () -> Unit,
    isRefreshing: Boolean = false,
    isFavorite: Boolean = false
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            nowMillis = System.currentTimeMillis()
        }
    }
    JourneySelector(result)
    NextArrivalCard(result.arrivals.first(), nowMillis)
    result.arrivals.getOrNull(1)?.let { arrival ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FollowingArrivalCard(arrival, nowMillis)
            ActionButtons(onRefresh, onFavorite, isRefreshing, isFavorite)
        }
    } ?: ActionButtons(onRefresh, onFavorite, isRefreshing, isFavorite)
}

@Composable
private fun ActionButtons(
    onRefresh: () -> Unit,
    onFavorite: () -> Unit,
    isRefreshing: Boolean,
    isFavorite: Boolean
) {
    val refreshMorph = remember { Morph(MaterialShapes.Cookie4Sided, MaterialShapes.Circle) }
    val favoriteMorph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie4Sided) }
    val refreshProgress by animateFloatAsState(
        targetValue = if (isRefreshing) 1f else 0f,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "refresh shape morph"
    )
    val favoriteProgress by animateFloatAsState(
        targetValue = if (isFavorite) 1f else 0f,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "favorite shape morph"
    )
    val refreshRotation = remember { Animatable(0f) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            while (isActive) {
                refreshRotation.animateTo(
                    targetValue = refreshRotation.value + 360f,
                    animationSpec = tween(1000, easing = FastOutSlowInEasing)
                )
            }
        } else {
            refreshRotation.animateTo(0f, tween(1000, easing = FastOutSlowInEasing))
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MorphActionButton(
            morph = refreshMorph,
            progress = refreshProgress,
            containerColor = ProperBrandColors.refreshPurple,
            contentColor = Color.White,
            contentDescription = if (isRefreshing) "Actualizando llegadas" else "Actualizar llegadas",
            stateDescription = if (isRefreshing) "Actualizando llegadas" else null,
            onClick = onRefresh,
            enabled = !isRefreshing,
            icon = {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp).graphicsLayer { rotationZ = refreshRotation.value }
                )
            }
        )
        MorphActionButton(
            morph = favoriteMorph,
            progress = favoriteProgress,
            containerColor = ProperBrandColors.favoriteLavender,
            contentColor = ProperBrandColors.favoriteIconPurple,
            contentDescription = if (isFavorite) "Quitar trayecto de favoritos" else "Guardar trayecto como favorito",
            stateDescription = if (isFavorite) "Seleccionado" else "No seleccionado",
            onClick = onFavorite,
            icon = {
                val iconScale by animateFloatAsState(
                    targetValue = if (isFavorite) 1.12f else 1f,
                    animationSpec = tween(1000, easing = FastOutSlowInEasing),
                    label = "favorite icon scale"
                )
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Rounded.StarBorder,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                )
            }
        )
    }
}

@Composable
private fun MorphActionButton(
    morph: Morph,
    progress: Float,
    containerColor: Color,
    contentColor: Color,
    contentDescription: String,
    stateDescription: String?,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    enabled: Boolean = true
) {
    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                stateDescription?.let { this.stateDescription = it }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(containerColor, MorphShape(morph, progress)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides contentColor,
                content = icon
            )
        }
    }
}

private class MorphShape(
    private val morph: Morph,
    private val progress: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress = progress, path = android.graphics.Path())
        path.transform(android.graphics.Matrix().apply { setScale(size.width, size.height) })
        return Outline.Generic(path.asComposePath())
    }
}

@Composable
private fun JourneySelector(result: MetroArrivalResult) {
    val lineColor = TmbLineColors.forLine(result.lineCode)
    val lineContentColor = TmbLineColors.contentColor(lineColor)
    val secondaryTextColor = properSecondaryTextColor()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(percent = 50),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Trayecto ${result.stationName}, ${result.lineName}, dirección ${result.destination}" }
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).clip(RoundedCornerShape(18.dp)).background(lineColor), contentAlignment = Alignment.Center) {
                Text(result.lineName, color = lineContentColor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    result.stationName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium
                )
                Text("Dirección ${result.destination}", style = MaterialTheme.typography.titleMedium, color = secondaryTextColor, fontWeight = FontWeight.Normal)
            }
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.size(32.dp))
        }
    }
}

@Composable
private fun NextArrivalCard(arrival: MetroArrival, nowMillis: Long) {
    val remaining = remainingSeconds(arrival, nowMillis)
    val cardColor = MaterialTheme.colorScheme.primaryContainer
    val cardContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    Card(colors = CardDefaults.cardColors(containerColor = cardColor), shape = MaterialTheme.shapes.extraLargeIncreased, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(260.dp).padding(24.dp)) {
            Column(modifier = Modifier.fillMaxSize().padding(end = 28.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Próxima llegada", color = cardContentColor, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp), fontWeight = FontWeight.Normal)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Rounded.Train, contentDescription = "Metro en camino", tint = cardContentColor, modifier = Modifier.size(38.dp))
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    ArrivalCountdown(
                        remainingSeconds = remaining,
                        contentColor = cardContentColor,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    Icon(
                        painter = painterResource(com.example.properbcn.R.drawable.ic_chevron_next),
                        contentDescription = null,
                        tint = cardContentColor,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(40.dp, 64.dp)
                            .clearAndSetSemantics { }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArrivalCountdown(
    remainingSeconds: Long,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    BoxWithConstraints(modifier = modifier) {
        val compact = maxWidth < 260.dp
        val minutesSize = if (compact) 145.sp else 170.sp
        val secondsSize = if (compact) 106.sp else 124.sp
        val secondsText = "%02d".format(seconds)
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                text = minutes.toString(),
                color = contentColor,
                fontFamily = ProperBcnCounterTypography.minutes,
                fontSize = minutesSize,
                lineHeight = if (compact) 126.sp else 148.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-5).sp
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = secondsText,
                    color = contentColor,
                    fontFamily = ProperBcnCounterTypography.seconds,
                    fontSize = secondsSize,
                    lineHeight = if (compact) 96.sp else 112.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-3).sp
                )
                Text(
                    text = "min",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = contentColor,
                        fontSize = 22.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
    }
}

@Composable
private fun FollowingArrivalCard(arrival: MetroArrival, nowMillis: Long) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest), shape = RoundedCornerShape(percent = 50), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Siguiente tren", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Normal, modifier = Modifier.weight(1f))
            Text(formatRemaining(remainingSeconds(arrival, nowMillis)), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Normal)
        }
    }
}

@Composable
private fun LoadingContent() {
    Box(Modifier.fillMaxWidth().height(340.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LoadingIndicator()
            Text("Actualizando datos de TMB…", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun EmptyContent(result: MetroArrivalResult, onRefresh: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("No hay llegadas disponibles", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("No se han recibido trenes próximos para ${result.stationName}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onRefresh) { Text("Actualizar") }
        }
    }
}

@Composable
private fun ErrorContent(error: MetroUiError, onRefresh: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("No se han podido cargar las llegadas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
            Text(errorMessage(error), color = MaterialTheme.colorScheme.onErrorContainer)
            TextButton(onClick = onRefresh) { Text("Reintentar", color = MaterialTheme.colorScheme.onErrorContainer) }
        }
    }
}

private fun errorMessage(error: MetroUiError): String = when (error) {
    MetroUiError.Network -> "Comprueba tu conexión a internet."
    MetroUiError.Authentication -> "Las credenciales de TMB no son válidas."
    MetroUiError.Http -> "El servicio de TMB no está disponible ahora."
    MetroUiError.MalformedResponse -> "La respuesta de TMB no se ha podido interpretar."
    MetroUiError.LineNotFound, MetroUiError.StationNotFound, MetroUiError.DestinationNotFound -> "El trayecto configurado no está disponible."
    MetroUiError.Unknown -> "Ha ocurrido un error inesperado."
}

private fun remainingSeconds(arrival: MetroArrival, nowMillis: Long): Long = ((arrival.arrivalTimestamp - nowMillis) / 1_000L).coerceAtLeast(0L)

private fun formatRemaining(seconds: Long): String = "%d:%02d".format(seconds / 60, seconds % 60)

private val previewResult = MetroArrivalResult(
    stationCode = 516,
    stationName = "Collblanc",
    lineCode = 5,
    lineName = "L5",
    destination = "Vall d’Hebron",
    updatedAtMillis = System.currentTimeMillis(),
    arrivals = listOf(
        MetroArrival(1, System.currentTimeMillis() + 151_000L),
        MetroArrival(2, System.currentTimeMillis() + 342_000L)
    )
)

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun HomeSuccessPreview() {
    ProperBcnTheme {
        ArrivalContent(previewResult, onRefresh = {}, onFavorite = {})
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun HomeLoadingPreview() {
    ProperBcnTheme { LoadingContent() }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun HomeErrorPreview() {
    ProperBcnTheme { ErrorContent(MetroUiError.Network, onRefresh = {}) }
}

@Composable
private fun HomePreviewContent() {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        HomeContent(
            state = MetroUiState.Success(previewResult),
            onRefresh = {},
            onFavorite = {},
            onSettings = {},
            onMessageShown = {},
            message = null,
            modifier = Modifier.weight(1f)
        )
        FloatingNavigationBar(
            selectedDestination = HomeDestination.Home,
            onDestinationSelected = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun HomeLightPreview() {
    ProperBcnTheme { HomePreviewContent() }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeDarkPreview() {
    ProperBcnTheme { HomePreviewContent() }
}

