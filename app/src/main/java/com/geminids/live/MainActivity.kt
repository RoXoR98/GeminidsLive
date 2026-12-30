package com.geminids.live

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.geminids.live.astronomy.SkyMath
import com.geminids.live.data.ObservationStore
import com.geminids.live.data.SightingEntry
import com.geminids.live.sensors.SkySensors
import com.geminids.live.ui.components.HourlyRateChart
import com.geminids.live.ui.components.LiquidGlassSurface
import com.geminids.live.ui.components.SkyTrackerCanvas
import com.geminids.live.ui.components.TargetMode
import com.geminids.live.ui.components.ViewMode
import com.geminids.live.ui.icons.AppIcons
import com.geminids.live.ui.theme.AppType
import com.geminids.live.ui.theme.AppType.tabular
import com.geminids.live.ui.theme.LocalPalette
import com.geminids.live.ui.theme.NightVisionPalette
import com.geminids.live.ui.theme.Radii
import com.geminids.live.ui.theme.Space
import com.geminids.live.ui.theme.StandardPalette
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var sensors: SkySensors
    private lateinit var observationStore: ObservationStore

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fine || coarse) {
            sensors.startGpsIfPermitted()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sensors = SkySensors(this)
        observationStore = ObservationStore(this)

        setContent {
            GeminidsLiveApp(
                sensors = sensors,
                observationStore = observationStore,
                onRequestLocation = { requestGpsPermission() }
            )
        }
    }

    private fun requestGpsPermission() {
        val hasFine = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            sensors.startGpsIfPermitted()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }
}

@Composable
private fun GeminidsLiveApp(
    sensors: SkySensors,
    observationStore: ObservationStore,
    onRequestLocation: () -> Unit
) {
    var nightVision by remember { mutableStateOf(false) }
    val palette = if (nightVision) NightVisionPalette else StandardPalette

    var viewMode by remember { mutableStateOf(ViewMode.SKY) }
    var targetMode by remember { mutableStateOf(TargetMode.OPTIMUM) }
    var showConstellations by remember { mutableStateOf(true) }
    var sheetExpanded by remember { mutableStateOf(false) }
    var useLiveClock by remember { mutableStateOf(false) }
    var scrubSlotIndex by remember { mutableIntStateOf(7) } // 02:00 IST peak default
    var bortle by remember { mutableIntStateOf(8) } // Realistic central Mumbai default
    var useManualPan by remember { mutableStateOf(false) }
    var manualAz by remember { mutableDoubleStateOf(115.0) }
    var manualAlt by remember { mutableDoubleStateOf(48.0) }
    var sightings by remember { mutableStateOf(observationStore.load()) }
    var lastHapticLocked by remember { mutableStateOf(false) }

    val sensorOrientation by sensors.orientation.collectAsState()
    val locationState by sensors.location.collectAsState()

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(useLiveClock) {
        while (useLiveClock) {
            nowMs = System.currentTimeMillis()
            delay(5000L)
        }
    }

    DisposableEffect(Unit) {
        sensors.startOrientation()
        onDispose {
            sensors.stopOrientation()
            sensors.stopGps()
        }
    }

    val forecastSlots = remember(locationState.lat, locationState.lon, bortle) {
        SkyMath.buildPeakNightForecast(locationState.lat, locationState.lon, bortle)
    }

    val activeUtcMs = if (useLiveClock) {
        nowMs
    } else {
        forecastSlots.getOrNull(scrubSlotIndex)?.utcMillis ?: SkyMath.PEAK_BEST_UTC_MS
    }

    val snapshot = remember(locationState.lat, locationState.lon, activeUtcMs, bortle) {
        SkyMath.computeSnapshot(locationState.lat, locationState.lon, activeUtcMs, bortle)
    }

    val phoneAz = if (useManualPan || !sensorOrientation.hasLiveSensor) manualAz else sensorOrientation.azimuthDeg
    val phoneAlt = if (useManualPan || !sensorOrientation.hasLiveSensor) manualAlt else sensorOrientation.altitudeDeg

    val activeTarget = if (targetMode == TargetMode.OPTIMUM) snapshot.optimum else snapshot.radiant
    val sepDeg = SkyMath.distanceToTarget(phoneAz, phoneAlt, activeTarget)
    val isLocked = sepDeg <= 12.0

    LaunchedEffect(isLocked) {
        if (isLocked && !lastHapticLocked) {
            sensors.triggerLockHaptic()
        }
        lastHapticLocked = isLocked
    }

    val azDelta = SkyMath.shortestAngleDiff(activeTarget.azimuthDeg, phoneAz)
    val altDelta = activeTarget.altitudeDeg - phoneAlt

    CompositionLocalProvider(LocalPalette provides palette) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.surface)
        ) {
            // 1. Dominant full-bleed live Sky / Radar canvas
            SkyTrackerCanvas(
                mode = viewMode,
                targetMode = targetMode,
                lat = locationState.lat,
                lon = locationState.lon,
                utcMillis = activeUtcMs,
                phoneAzDeg = phoneAz,
                phoneAltDeg = phoneAlt,
                radiant = snapshot.radiant,
                optimum = snapshot.optimum,
                showConstellations = showConstellations,
                isLocked = isLocked,
                onManualPan = { dAz, dAlt ->
                    if (!useManualPan) {
                        manualAz = phoneAz
                        manualAlt = phoneAlt
                        useManualPan = true
                    }
                    manualAz = SkyMath.normalize360(manualAz + dAz)
                    manualAlt = (manualAlt + dAlt).coerceIn(-10.0, 90.0)
                },
                modifier = Modifier.fillMaxSize()
            )

            // 2. Top floating header + Liquid Glass mode/utility controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = Space.sm, vertical = Space.sm),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = "Geminids Live",
                            style = AppType.title,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${locationState.label} · ${SkyMath.formatIstTime(activeUtcMs)}",
                            style = AppType.caption.tabular(),
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Floating Liquid Glass utility actions (48dp touch targets)
                    LiquidGlassSurface(cornerRadius = Radii.outer) {
                        Row(
                            modifier = Modifier.padding(Space.xs),
                            horizontalArrangement = Arrangement.spacedBy(Space.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassIconButton(
                                icon = AppIcons.Eye,
                                contentDescription = "Toggle night vision",
                                active = nightVision,
                                onClick = { nightVision = !nightVision }
                            )
                            GlassIconButton(
                                icon = AppIcons.Location,
                                contentDescription = "Toggle live GPS",
                                active = locationState.isLiveGps,
                                onClick = {
                                    if (locationState.isLiveGps) {
                                        sensors.resetToPinnedCoordinates()
                                    } else {
                                        onRequestLocation()
                                    }
                                }
                            )
                        }
                    }
                }

                // Floating Liquid Glass view mode switcher + telemetry cue
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassSurface(cornerRadius = Radii.outer) {
                        Row(
                            modifier = Modifier.padding(Space.xs),
                            horizontalArrangement = Arrangement.spacedBy(Space.xs)
                        ) {
                            SegmentedGlassTab(
                                label = "Sky",
                                icon = AppIcons.Compass,
                                selected = viewMode == ViewMode.SKY,
                                onClick = { viewMode = ViewMode.SKY }
                            )
                            SegmentedGlassTab(
                                label = "Radar",
                                icon = AppIcons.Radar,
                                selected = viewMode == ViewMode.RADAR,
                                onClick = { viewMode = ViewMode.RADAR }
                            )
                        }
                    }

                    // Calibration or live sensor re-center pill
                    if (useManualPan && sensorOrientation.hasLiveSensor) {
                        LiquidGlassSurface(cornerRadius = Radii.outer) {
                            Row(
                                modifier = Modifier
                                    .clickable { useManualPan = false }
                                    .height(Radii.touchMin)
                                    .padding(horizontal = Space.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.xs)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Refresh,
                                    contentDescription = "Resume compass",
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Live",
                                    style = AppType.caption,
                                    color = palette.accent
                                )
                            }
                        }
                    } else if (sensorOrientation.needsCalibration) {
                        LiquidGlassSurface(cornerRadius = Radii.outer) {
                            Text(
                                text = "Wave 8 to calibrate",
                                style = AppType.caption,
                                color = palette.accent,
                                modifier = Modifier.padding(horizontal = Space.sm, vertical = Space.xs)
                            )
                        }
                    }
                }
            }

            // 3. Bottom floating Liquid Glass telemetry sheet + ONE solid primary CTA
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = Space.sm, vertical = Space.sm),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                LiquidGlassSurface(
                    cornerRadius = Radii.sheet,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.sm),
                        verticalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        // 1. The headline answers the main task: where to look
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (targetMode == TargetMode.OPTIMUM) "Best viewing patch" else "Meteor radiant",
                                    style = AppType.caption,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = if (isLocked) {
                                        "On target"
                                    } else {
                                        "Turn ${SkyMath.bearingLabel(azDelta)} · Tilt ${SkyMath.elevationLabel(altDelta)}"
                                    },
                                    style = AppType.title.tabular(),
                                    color = if (isLocked) palette.accent else palette.textPrimary,
                                    maxLines = 2
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(Radii.touchMin)
                                    .clip(RoundedCornerShape(Radii.inner))
                                    .border(1.dp, palette.border, RoundedCornerShape(Radii.inner))
                                    .clickable(
                                        role = Role.Button,
                                        onClick = { sheetExpanded = !sheetExpanded }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (sheetExpanded) AppIcons.ChevronDown else AppIcons.ChevronUp,
                                    contentDescription = if (sheetExpanded) "Collapse details" else "Expand details",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // 2. Supporting facts, equal columns
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.sm)
                        ) {
                            TelemetryItem(
                                label = "Direction",
                                value = "${activeTarget.azimuthDeg.roundToInt()}° ${SkyMath.compassCardinal(activeTarget.azimuthDeg)}",
                                accent = false,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryItem(
                                label = "Height",
                                value = "${activeTarget.altitudeDeg.roundToInt()}°",
                                accent = false,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryItem(
                                label = "Est. per hour",
                                value = "${snapshot.expectedRate}",
                                accent = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (useLiveClock && abs(nowMs - SkyMath.PEAK_BEST_UTC_MS) > 48 * 3_600_000L) {
                            Text(
                                text = "Simulated rate: today is outside the peak week",
                                style = AppType.caption,
                                color = palette.accent
                            )
                        }

                        // Progressive disclosure secondary controls
                        AnimatedVisibility(
                            visible = sheetExpanded,
                            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(200)) + fadeOut(tween(140))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.36f).dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(Space.sm)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(palette.border)
                                )

                                // Target & overlay toggles
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Space.xs)
                                ) {
                                    SecondaryChip(
                                        label = "Optimum",
                                        selected = targetMode == TargetMode.OPTIMUM,
                                        onClick = { targetMode = TargetMode.OPTIMUM },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SecondaryChip(
                                        label = "Radiant",
                                        selected = targetMode == TargetMode.RADIANT,
                                        onClick = { targetMode = TargetMode.RADIANT },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SecondaryChip(
                                        label = "Stars",
                                        selected = showConstellations,
                                        onClick = { showConstellations = !showConstellations },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Text(
                                    text = "Ideal dark-sky rate (ZHR): ${snapshot.idealZhr}",
                                    style = AppType.caption.tabular(),
                                    color = palette.textSecondary
                                )

                                // Night forecast timeline scrubber
                                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (useLiveClock) "Live Clock" else "Dec 13–14 Peak Forecast",
                                            style = AppType.headline,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = if (useLiveClock) "Use Peak" else "Live Now",
                                            style = AppType.caption,
                                            color = palette.accent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(Radii.inner))
                                                .clickable {
                                                    useLiveClock = !useLiveClock
                                                    nowMs = System.currentTimeMillis()
                                                }
                                                .heightIn(min = Radii.touchMin)
                                                .wrapContentHeight(Alignment.CenterVertically)
                                                .padding(horizontal = Space.sm)
                                        )
                                    }

                                    HourlyRateChart(
                                        slots = forecastSlots,
                                        selectedIndex = if (useLiveClock) -1 else scrubSlotIndex
                                    )

                                    if (!useLiveClock) {
                                        Slider(
                                            value = scrubSlotIndex.toFloat(),
                                            onValueChange = { scrubSlotIndex = it.roundToInt().coerceIn(0, forecastSlots.lastIndex) },
                                            valueRange = 0f..forecastSlots.lastIndex.toFloat(),
                                            steps = forecastSlots.size - 2,
                                            colors = SliderDefaults.colors(
                                                thumbColor = palette.accent,
                                                activeTrackColor = palette.accent,
                                                inactiveTrackColor = palette.border
                                            )
                                        )
                                    }
                                    Text(
                                        text = "Peak window ${snapshot.peakTimeLabel} · Radiant hits max elevation near 02:00 IST",
                                        style = AppType.caption,
                                        color = palette.textSecondary
                                    )
                                }

                                // Light pollution / Bortle setting
                                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Sky Darkness (Bortle $bortle)",
                                            style = AppType.body,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = if (bortle >= 7) "City glow" else if (bortle >= 5) "Suburban" else "Dark site",
                                            style = AppType.caption,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Slider(
                                        value = bortle.toFloat(),
                                        onValueChange = { bortle = it.roundToInt().coerceIn(2, 9) },
                                        valueRange = 2f..9f,
                                        steps = 6,
                                        colors = SliderDefaults.colors(
                                            thumbColor = palette.accent,
                                            activeTrackColor = palette.accent,
                                            inactiveTrackColor = palette.border
                                        )
                                    )
                                }

                                // Observation log
                                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sightings (${sightings.size})",
                                            style = AppType.headline,
                                            color = palette.textPrimary
                                        )
                                        if (sightings.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(Radii.touchMin)
                                                    .clip(RoundedCornerShape(Radii.inner))
                                                    .clickable {
                                                        observationStore.clear()
                                                        sightings = emptyList()
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Trash,
                                                    contentDescription = "Clear sightings",
                                                    tint = palette.textSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (sightings.isEmpty()) {
                                        Text(
                                            text = "Tap the primary button whenever you spot a meteor to record time and direction.",
                                            style = AppType.caption,
                                            color = palette.textSecondary
                                        )
                                    } else {
                                        sightings.take(3).forEach { entry ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${entry.label} · ${SkyMath.formatIstTime(entry.timestampMs)}",
                                                    style = AppType.body.tabular(),
                                                    color = palette.textPrimary
                                                )
                                                Text(
                                                    text = "AZ ${entry.azimuthDeg}° · ALT ${entry.altitudeDeg}°",
                                                    style = AppType.caption.tabular(),
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ONE SOLID PRIMARY CTA (no glass, no shadow, high contrast >= 4.5:1)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(Radii.touchMin)
                                .clip(RoundedCornerShape(Radii.inner))
                                .background(palette.accent)
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        if (isLocked) {
                                            val next = observationStore.add(
                                                SightingEntry(
                                                    timestampMs = System.currentTimeMillis(),
                                                    azimuthDeg = phoneAz.roundToInt(),
                                                    altitudeDeg = phoneAlt.roundToInt(),
                                                    label = "Geminid"
                                                )
                                            )
                                            sightings = next
                                            sensors.triggerLockHaptic()
                                        } else {
                                            manualAz = activeTarget.azimuthDeg
                                            manualAlt = activeTarget.altitudeDeg
                                            useManualPan = true
                                            sensors.triggerLockHaptic()
                                        }
                                    }
                                )
                                .padding(horizontal = Space.sm),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isLocked) AppIcons.Plus else AppIcons.Target,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.xs))
                            Text(
                                text = if (isLocked) "Log Meteor Sighting" else "Lock ${if (targetMode == TargetMode.OPTIMUM) "Optimum Sky" else "Radiant"}",
                                style = AppType.headline,
                                color = palette.onAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryItem(
    label: String,
    value: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Text(
            text = label,
            style = AppType.caption,
            color = palette.textSecondary
        )
        Text(
            text = value,
            style = AppType.headline.tabular(),
            color = if (accent) palette.accent else palette.textPrimary
        )
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radii.inner)
    Box(
        modifier = Modifier
            .size(Radii.touchMin)
            .clip(shape)
            .background(if (active) palette.accent.copy(alpha = 0.16f) else Color.Transparent, shape)
            .border(
                width = 1.dp,
                color = if (active) palette.accent else Color.Transparent,
                shape = shape
            )
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) palette.accent else palette.textPrimary,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun SegmentedGlassTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radii.inner)
    Row(
        modifier = Modifier
            .height(Radii.touchMin)
            .clip(shape)
            .background(if (selected) palette.accent else Color.Transparent, shape)
            .clickable(
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.onAccent else palette.textPrimary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = AppType.body,
            color = if (selected) palette.onAccent else palette.textPrimary
        )
    }
}

@Composable
private fun SecondaryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radii.inner)
    Box(
        modifier = modifier
            .height(Radii.touchMin)
            .clip(shape)
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else Color.Transparent, shape)
            .border(
                width = 1.dp,
                color = if (selected) palette.accent else palette.border,
                shape = shape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = AppType.body,
            color = if (selected) palette.accent else palette.textSecondary,
            maxLines = 1
        )
    }
}
