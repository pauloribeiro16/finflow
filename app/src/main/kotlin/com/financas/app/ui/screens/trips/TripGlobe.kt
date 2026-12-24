package com.financas.app.ui.screens.trips

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlin.math.hypot
import com.financas.app.ui.theme.FinflowShapes
import com.financas.app.ui.components.BlockButton
import com.financas.app.domain.usecase.GlobeVector
import com.financas.app.domain.usecase.GlobePoint
import com.financas.app.domain.model.Countries
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.runtime.produceState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financas.app.core.i18n.tr
import com.financas.app.domain.model.AppDesign
import com.financas.app.domain.model.Country
import com.financas.app.domain.model.GeoPoint
import com.financas.app.domain.model.MoneyCents
import com.financas.app.domain.model.WorldMap
import com.financas.app.domain.usecase.GlobeProjection
import com.financas.app.domain.usecase.TravelCountry
import com.financas.app.domain.usecase.TravelStats
import com.financas.app.ui.components.BlockCard
import com.financas.app.ui.components.BlockChip
import com.financas.app.ui.components.BlockChipRow
import com.financas.app.ui.components.BlockSection
import com.financas.app.ui.i18n.AppLanguage
import com.financas.app.ui.i18n.LocalAppLanguage
import com.financas.app.ui.i18n.LocalPrivacyMode
import com.financas.app.ui.theme.BlockPalette
import com.financas.app.ui.theme.FinflowTextPrimary
import com.financas.app.ui.theme.FinflowTextSecondary
import com.financas.app.ui.theme.FinflowTheme
import com.financas.app.ui.theme.LocalAppDesign
import java.util.Locale
import kotlin.math.min
import kotlinx.coroutines.launch

private val HOME = GeoPoint(39.6, -8.0)
private const val DEGREES_PER_RADIUS = 60f
private const val MAX_TILT = 65f
private const val MAX_ZOOM = 9f
private const val MAX_FOCUS_ZOOM = 5f
private const val FOCUS_SPAN = 34.0
private const val TINY_SPAN = 2.5

@Composable
internal fun countryLocale(): Locale =
    if (LocalAppLanguage.current == AppLanguage.EN) Locale.ENGLISH else Locale.forLanguageTag("pt-PT")

private data class GlobeStyle(val ocean: Color, val land: Color, val border: Color, val visited: Color, val outline: Color, val badge: Color)

@Composable
private fun globeStyle(): GlobeStyle {
    val colors = FinflowTheme.colors
    val badge = colors.surface
    fun style(ocean: Color, content: Color, visited: Color, land: Float = 0.3f, outline: Color = Color.Transparent) =
        GlobeStyle(ocean, content.copy(alpha = land).compositeOver(ocean), ocean, visited, outline, badge)
    return when (LocalAppDesign.current) {
        AppDesign.BLOCKS -> style(BlockPalette.Sky.container, BlockPalette.Sky.content, BlockPalette.Tomato.container)
        AppDesign.CLASSIC -> style(colors.primary, colors.textInverse, BlockPalette.Sun.container)
        AppDesign.STATEMENT -> style(colors.surface, colors.textPrimary, colors.coral, land = 0.2f, outline = colors.textPrimary)
        AppDesign.LEVEL -> style(BlockPalette.Plum.container, BlockPalette.Plum.content, colors.coral)
    }
}

@Composable
private fun rememberWorldMap(): WorldMap? {
    val assets = LocalContext.current.applicationContext.assets
    val map by produceState<WorldMap?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching { assets.open(WorldMap.ASSET).bufferedReader().use { WorldMap.parse(it.readText()) } }.getOrNull()
        }
    }
    return map
}

@Composable
internal fun TripGlobeSection(
    travel: TravelStats,
    trips: List<TripWithSummary>,
    onOpenTrip: (String) -> Unit,
    onToggleVisited: (String) -> Unit,
    onSetVisited: (Set<String>) -> Unit
) {
    val locale = countryLocale()
    val map = rememberWorldMap()
    var selectedIso by rememberSaveable { mutableStateOf<String?>(null) }
    var marking by remember { mutableStateOf(false) }
    val selected = selectedIso?.let { Countries.find(it) }
    val toggle: (String) -> Unit = { iso -> selectedIso = iso.takeIf { it != selectedIso } }
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BlockSection(tr("Por onde andaste", "Where you have been"), trailing = tr("toca num país", "tap a country"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TravelNumber(travel.visitedCount, if (travel.visitedCount == 1) tr("país", "country") else tr("países", "countries"), Modifier.weight(1f))
            TravelNumber(travel.continentCount, if (travel.continentCount == 1) tr("continente", "continent") else tr("continentes", "continents"), Modifier.weight(1f))
            TravelNumber(travel.daysAway, tr("dias em viagem", "days away"), Modifier.weight(1f))
        }
        TripGlobe(map, travel.countries, selected) { toggle(it) }
        selected?.let { country ->
            CountryCard(country, travel.countries.find { it.country == country }, trips, locale, onOpenTrip) { onToggleVisited(country.iso) }
        }
        BlockChipRow {
            BlockChip(tr("Marcar países", "Mark countries"), leading = Icons.Outlined.Checklist) { marking = true }
            travel.countries.forEach { item ->
                val name = item.country.name(locale)
                BlockChip(
                    "${item.country.flag} " + if (item.isPlanned) tr("$name, a planear", "$name, planned") else name,
                    selected = item.country.iso == selectedIso
                ) { toggle(item.country.iso) }
            }
        }
    }
    if (marking) {
        CountryPickerDialog(
            title = tr("Onde já estiveste?", "Where have you been?"),
            subtitle = tr("Os países das tuas viagens já contam.", "Countries from your trips already count."),
            initial = travel.countries.filter { it.isMarked }.map { it.country },
            onDismiss = { marking = false },
            onConfirm = { chosen ->
                onSetVisited(chosen.map { it.iso }.toSet())
                marking = false
            }
        )
    }
}

@Composable
private fun TravelNumber(value: Int, label: String, modifier: Modifier) {
    Column(modifier) {
        Text(value.toString(), fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = FinflowTextPrimary)
        Text(label, fontSize = 13.sp, color = FinflowTextSecondary)
    }
}

@Composable
private fun CountryCard(
    country: Country,
    travel: TravelCountry?,
    trips: List<TripWithSummary>,
    locale: Locale,
    onOpenTrip: (String) -> Unit,
    onToggleVisited: () -> Unit
) {
    val isPrivacy = LocalPrivacyMode.current
    val countryTrips = trips.filter { it.trip.id in travel?.tripIds.orEmpty() }
    val isVisited = travel != null && !travel.isPlanned
    BlockCard {
        Text("${country.flag} ${country.name(locale)}", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = FinflowTextPrimary)
        Text(
            when {
                travel?.isPlanned == true -> tr("Viagem a planear", "Trip planned")
                isVisited -> tr("Já visitaste", "Visited")
                else -> tr("Ainda não visitaste", "Not visited yet")
            },
            fontSize = 14.sp,
            color = FinflowTextSecondary
        )
        countryTrips.forEach { item ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) { onOpenTrip(item.trip.id) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(item.trip.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
                    Text(tripDateLabel(item.trip, item.summary.firstEpochDay, item.summary.lastEpochDay), fontSize = 13.sp, color = FinflowTextSecondary)
                }
                Text(MoneyCents.formatCents(item.summary.totalCents, isPrivacy), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = FinflowTextPrimary)
            }
        }
        if (travel?.isMarked == true || !isVisited) {
            BlockButton(
                if (travel?.isMarked == true) tr("Tirar a marca", "Remove mark") else tr("Já visitei", "I have been here"),
                onClick = onToggleVisited,
                colors = if (travel?.isMarked == true) BlockPalette.Neutral else BlockPalette.Strong,
                height = 48.dp,
                fontSize = 15.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
        }
    }
}

private class GlobeRing(val iso: String, val points: List<GlobeVector>)

@Composable
private fun TripGlobe(map: WorldMap?, countries: List<TravelCountry>, selected: Country?, onSelect: (String) -> Unit) {
    val style = globeStyle()
    val start = remember { countries.firstOrNull()?.country?.position ?: HOME }
    val longitude = remember { Animatable(start.longitude.toFloat()) }
    val latitude = remember { Animatable(start.latitude.toFloat().coerceIn(-MAX_TILT, MAX_TILT)) }
    val zoom = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val rings = remember(map) { map?.shapes.orEmpty().flatMap { shape -> shape.rings.map { ring -> GlobeRing(shape.iso, ring.map { GlobeProjection.vectorOf(it) }) } } }
    val withTrips = remember(countries) { countries.filter { it.tripIds.isNotEmpty() } }
    val arcs = remember(withTrips) { withTrips.filter { it.country.iso != "PT" }.map { it to GlobeProjection.arc(HOME, it.country.position) } }
    val flags = remember(withTrips, measurer, density) { withTrips.associate { it.country.iso to measurer.measure(it.country.flag, TextStyle(fontSize = 15.sp)) } }
    val visited = remember(countries) { countries.filterNot { it.isPlanned }.map { it.country.iso }.toSet() }
    val planned = remember(countries) { countries.filter { it.isPlanned }.map { it.country.iso }.toSet() }
    val paths = remember { List(4) { Path().apply { fillType = PathFillType.EvenOdd } } }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentWithTrips by rememberUpdatedState(withTrips)
    val isZoomed by remember { derivedStateOf { zoom.value > 1.2f } }
    val description = tr("Globo com ${visited.size} países visitados. Usa a lista por baixo para escolher um país.", "Globe with ${visited.size} visited countries. Use the list below to choose a country.")

    LaunchedEffect(selected?.iso, map) {
        val country = selected ?: return@LaunchedEffect
        val turn = tween<Float>(900, easing = FastOutSlowInEasing)
        val span = map?.spanOf(country.iso)?.coerceAtLeast(1.0) ?: 30.0
        launch { latitude.animateTo(country.latitude.toFloat().coerceIn(-MAX_TILT, MAX_TILT), turn) }
        launch { zoom.animateTo((FOCUS_SPAN / span).toFloat().coerceIn(1f, MAX_FOCUS_ZOOM), turn) }
        longitude.animateTo(GlobeProjection.shortestTurn(longitude.value, country.longitude.toFloat()), turn)
    }

    fun drag(amount: Offset, canvas: IntSize) {
        val radius = globeRadius(canvas.toSize()) * zoom.value
        scope.launch {
            longitude.snapTo(longitude.value - amount.x / radius * DEGREES_PER_RADIUS)
            latitude.snapTo((latitude.value + amount.y / radius * DEGREES_PER_RADIUS).coerceIn(-MAX_TILT, MAX_TILT))
        }
    }

    Box(Modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(330.dp)
                .clipToBounds()
                .semantics { contentDescription = description }
                .pointerInput(isZoomed) {
                    if (isZoomed) {
                        detectDragGestures { change, amount ->
                            change.consume()
                            drag(amount, size)
                        }
                    } else {
                        detectHorizontalDragGestures { change, amount ->
                            change.consume()
                            drag(Offset(amount, 0f), size)
                        }
                    }
                }
                .pointerInput(map) {
                    detectTapGestures { tap ->
                        val canvas = size.toSize()
                        val radius = globeRadius(canvas) * zoom.value
                        val projection = GlobeProjection(latitude.value.toDouble(), longitude.value.toDouble())
                        fun nearest(options: List<Country>, reach: Float): Country? = options
                            .map { it to projection.project(it.position) }
                            .filter { it.second.depth > 0.05 }
                            .map { it.first to (it.second.toOffset(canvas, radius) - tap).getDistance() }
                            .filter { it.second <= reach }
                            .minByOrNull { it.second }?.first
                        val point = projection.unproject(((tap.x - canvas.width / 2f) / radius).toDouble(), ((canvas.height / 2f - tap.y) / radius).toDouble())
                        val hit = nearest(currentWithTrips.map { it.country }, 16.dp.toPx())
                            ?: point?.let { map?.countryAt(it) }
                            ?: nearest(Countries.all, 20.dp.toPx())
                        hit?.let { currentOnSelect(it.iso) }
                    }
                }
        ) {
            val radius = globeRadius(size) * zoom.value
            val projection = GlobeProjection(latitude.value.toDouble(), longitude.value.toDouble())
            drawCircle(style.ocean, radius)
            if (style.outline != Color.Transparent) drawCircle(style.outline, radius, style = Stroke(1.5.dp.toPx()))

            paths.forEach { it.rewind() }
            val (landPath, visitedPath, plannedPath, selectedPath) = paths
            rings.forEach { ring ->
                val points = ring.points.map { projection.project(it) }
                if (points.none { it.depth > 0.0 }) return@forEach
                val path = when (ring.iso) {
                    in visited -> visitedPath
                    in planned -> plannedPath
                    else -> landPath
                }
                path.addRing(points, size, radius)
                if (ring.iso == selected?.iso) selectedPath.addRing(points, size, radius)
            }
            val borderStroke = Stroke(0.8.dp.toPx(), join = StrokeJoin.Round)
            drawPath(landPath, style.land)
            drawPath(visitedPath, style.visited)
            drawPath(plannedPath, style.visited.copy(alpha = 0.45f).compositeOver(style.land))
            listOf(landPath, visitedPath, plannedPath).forEach { drawPath(it, style.border, style = borderStroke) }
            drawPath(selectedPath, style.badge, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))

            arcs.forEach { (item, arc) ->
                val dash = if (item.isPlanned) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())) else null
                val line = Path()
                var isDrawing = false
                arc.forEach { vector ->
                    val point = projection.project(vector)
                    val offset = point.toOffset(size, radius)
                    if (!point.isVisible) isDrawing = false
                    else if (isDrawing) line.lineTo(offset.x, offset.y)
                    else {
                        line.moveTo(offset.x, offset.y)
                        isDrawing = true
                    }
                }
                drawPath(line, style.badge, style = Stroke((if (item.country == selected) 3.dp else 1.5.dp).toPx(), cap = StrokeCap.Round, pathEffect = dash))
            }

            countries.filter { it.tripIds.isEmpty() && (map?.spanOf(it.country.iso) ?: 0.0) * zoom.value < TINY_SPAN }.forEach { item ->
                val point = projection.project(item.country.position)
                if (point.depth > 0.05) drawCircle(style.visited, 4.dp.toPx(), point.toOffset(size, radius))
            }

            val placed = ArrayList<Offset>()
            val badgeRadius = 13.dp.toPx()
            withTrips.sortedByDescending { it.country == selected }.forEach { item ->
                val point = projection.project(item.country.position)
                if (point.depth <= 0.05) return@forEach
                val center = point.toOffset(size, radius)
                val flag = flags[item.country.iso]
                if (flag == null || placed.any { (it - center).getDistance() < badgeRadius * 2.1f }) {
                    drawCircle(style.badge, 5.dp.toPx(), center)
                    drawCircle(style.visited, 3.5.dp.toPx(), center)
                    return@forEach
                }
                placed += center
                drawCircle(style.visited, badgeRadius + 2.dp.toPx(), center)
                drawCircle(style.badge, badgeRadius, center)
                drawText(flag, topLeft = center - Offset(flag.size.width / 2f, flag.size.height / 2f), alpha = if (item.isPlanned) 0.6f else 1f)
            }
        }
        Column(Modifier.align(Alignment.BottomEnd)) {
            ZoomButton(Icons.Outlined.Add, tr("Aproximar", "Zoom in")) { scope.launch { zoom.animateTo((zoom.targetValue * 1.6f).coerceAtMost(MAX_ZOOM)) } }
            ZoomButton(Icons.Outlined.Remove, tr("Afastar", "Zoom out")) { scope.launch { zoom.animateTo((zoom.targetValue / 1.6f).coerceAtLeast(1f)) } }
        }
    }
}

@Composable
private fun ZoomButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Box(Modifier.size(36.dp).clip(FinflowShapes.Control).background(FinflowTheme.colors.surface), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = FinflowTextPrimary)
        }
    }
}

private fun globeRadius(size: Size): Float = min(size.width, size.height) * 0.47f

private fun GlobePoint.toOffset(size: Size, radius: Float): Offset =
    Offset(size.width / 2f + x.toFloat() * radius, size.height / 2f - y.toFloat() * radius)

private fun Path.addRing(points: List<GlobePoint>, size: Size, radius: Float) {
    points.forEachIndexed { index, point ->
        val reach = if (point.depth > 0.0) 1.0 else 1.0 / hypot(point.x, point.y).coerceAtLeast(1e-6)
        val x = size.width / 2f + (point.x * reach * radius).toFloat()
        val y = size.height / 2f - (point.y * reach * radius).toFloat()
        if (index == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
