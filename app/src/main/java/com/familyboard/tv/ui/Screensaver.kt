package com.familyboard.tv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.familyboard.tv.R
import com.familyboard.tv.data.CalendarEvent
import com.familyboard.tv.data.WallpaperItem
import com.familyboard.tv.data.WeatherInfo
import com.familyboard.tv.data.localizedDateFormat
import com.familyboard.tv.data.upcomingEvents
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val SCREENSAVER_FADE_IN_MS = 1200
private const val SCREENSAVER_FADE_OUT_MS = 800
private const val SCREENSAVER_CROSSFADE_MS = 1800
private val ScreensaverFadeIn = tween<Float>(SCREENSAVER_FADE_IN_MS, easing = LinearOutSlowInEasing)
private val ScreensaverFadeOut = tween<Float>(SCREENSAVER_FADE_OUT_MS, easing = LinearOutSlowInEasing)

@Composable
fun ScreensaverLayer(
    active: Boolean,
    wallpapers: List<WallpaperItem>,
    startIndex: Int,
    weather: WeatherInfo,
    events: List<CalendarEvent>
) {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(active) {
        alpha.animateTo(if (active) 1f else 0f, if (active) ScreensaverFadeIn else ScreensaverFadeOut)
    }
    if (alpha.value > 0f || active) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(alpha.value)
        ) {
            ScreensaverContent(
                wallpapers = wallpapers,
                startIndex = startIndex,
                weather = weather,
                events = events
            )
        }
    }
}

@Composable
private fun ScreensaverContent(
    wallpapers: List<WallpaperItem>,
    startIndex: Int,
    weather: WeatherInfo,
    events: List<CalendarEvent>
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070C))
    ) {
        WallpaperSlideshow(wallpapers = wallpapers, startIndex = startIndex)
        ScreensaverInfoStrip(weather = weather, events = events, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun WallpaperSlideshow(wallpapers: List<WallpaperItem>, startIndex: Int) {
    val listState = rememberUpdatedState(wallpapers)
    var current by remember {
        mutableStateOf(wallpapers.getOrNull(startIndex.coerceIn(0, (wallpapers.size - 1).coerceAtLeast(0))))
    }
    var incoming by remember { mutableStateOf<WallpaperItem?>(null) }
    val overlayAlpha = remember { Animatable(0f) }

    LaunchedEffect(startIndex, wallpapers.size) {
        val target = listState.value.getOrNull(startIndex) ?: return@LaunchedEffect
        if (target == current) return@LaunchedEffect
        incoming = target
        overlayAlpha.snapTo(0f)
        overlayAlpha.animateTo(1f, tween(SCREENSAVER_CROSSFADE_MS, easing = LinearOutSlowInEasing))
        current = target
        incoming = null
    }

    val displayed = current ?: return
    AsyncImage(
        model = displayed.assetPath,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
    val pending = incoming
    if (pending != null) {
        AsyncImage(
            model = pending.assetPath,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(overlayAlpha.value)
        )
    }
}

@Composable
private fun ScreensaverInfoStrip(weather: WeatherInfo, events: List<CalendarEvent>, modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            now = Date()
        }
    }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dayFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val today = dayFormat.format(now)
    val tomorrow = dayFormat.format(
        Calendar.getInstance().apply {
            time = now
            add(Calendar.DAY_OF_YEAR, 1)
        }.time
    )
    val upcoming = events.upcomingEvents(today, timeFormat.format(now), limit = 2)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD905070C))))
            .padding(horizontal = 56.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = timeFormat.format(now),
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = screensaverDateLabel(now),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 14.sp
            )
        }
        Spacer(modifier = Modifier.width(40.dp))
        Column {
            Text(
                text = "${weather.iconEmoji} ${weather.tempC}°",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(weather.conditionRes),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(40.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            upcoming.forEachIndexed { i, next ->
                val label = stringResource(if (i == 0) R.string.day_next else R.string.day_then)
                val day = screensaverDayLabel(next.dateStr, today, tomorrow)
                val time = next.event.time?.let { stringResource(R.string.day_at_time, it) } ?: ""
                Text(
                    text = stringResource(R.string.event_line, label, next.event.title, day, time),
                    color = Color.White.copy(alpha = if (i == 0) 0.8f else 0.6f),
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun screensaverDateLabel(now: Date): String =
    SimpleDateFormat(localizedDateFormat("EEEE, d 'de' MMMM"), Locale.getDefault()).format(now).replaceFirstChar { it.uppercase() }

@Composable
private fun screensaverDayLabel(dateStr: String, today: String, tomorrow: String): String = when (dateStr) {
    today -> stringResource(R.string.day_today)
    tomorrow -> stringResource(R.string.day_tomorrow)
    else -> try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr)
        SimpleDateFormat(localizedDateFormat("EEEE d 'de' MMMM"), Locale.getDefault()).format(parsed!!)
            .replaceFirstChar { it.uppercase() }
    } catch (e: Exception) {
        dateStr
    }
}