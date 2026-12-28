package com.familyboard.tv.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.familyboard.tv.R
import com.familyboard.tv.data.*
import com.familyboard.tv.ui.theme.*
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.*

private val DrawerSlideIn = tween<androidx.compose.ui.unit.IntOffset>(170, easing = FastOutSlowInEasing)
private val DrawerSlideOut = tween<androidx.compose.ui.unit.IntOffset>(120, easing = FastOutSlowInEasing)
private val DrawerFadeIn = tween<Float>(150, easing = LinearOutSlowInEasing)
private val DrawerFadeOut = tween<Float>(100, easing = FastOutLinearInEasing)

data class WatchState(
    val movies: List<WatchItem> = emptyList(),
    val shows: List<WatchItem> = emptyList(),
    val focusedColumn: Int = 0,
    val movieIndex: Int = 0,
    val showIndex: Int = 0,
    val focusedActionIndex: Int = 0,
    val whoOptions: List<String> = emptyList()
)

data class WatchActions(
    val onActionMovie: (Int, Int) -> Unit = { _, _ -> },
    val onActionShow: (Int, Int) -> Unit = { _, _ -> },
    val onDiceMovie: () -> Unit = {},
    val onDiceShow: () -> Unit = {},
    val onDictateMovie: () -> Unit = {},
    val onDictateShow: () -> Unit = {},
    val onTypeMovie: () -> Unit = {},
    val onTypeShow: () -> Unit = {}
)

data class DiceOverlayUi(
    val winner: WatchItem,
    val isShow: Boolean,
    val isRolling: Boolean = false,
    val candidateTitle: String = ""
)

data class SearchUi(
    val isShow: Boolean,
    val query: String,
    val results: List<TmdbResult>?,
    val failed: Boolean = false
)

data class ProvidersUi(
    val title: String,
    val isShow: Boolean,
    val providers: List<TmdbProvider>,
    val installedNames: Set<String>,
    val loading: Boolean = false,
    val failed: Boolean = false
) {
    fun kindLabelRes(index: Int): Int = when (providers.getOrNull(index)?.kind) {
        "flatrate", "sub" -> R.string.provider_included
        "rent" -> R.string.provider_rent
        "buy" -> R.string.provider_buy
        "free" -> R.string.provider_free
        "tve" -> R.string.provider_channel
        else -> R.string.provider_kind_none
    }
}

@Composable
fun HomeScreen(
    installedApps: List<InstalledApp>,
    dockApps: List<InstalledApp>,
    favoritePackages: List<String>,
    appsEditMode: Boolean,
    favoritesMessage: String?,
    onToggleAppsEditMode: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    events: List<CalendarEvent>,
    todos: List<FamilyTask>,
    groceries: List<GroceryItem>,
    changeBadge: ChangeBadge? = null,
    onDismissChangeBadge: () -> Unit = {},
    weather: WeatherInfo,
    weatherCity: String = "",
    cityPickerOpen: Boolean = false,
    cityPickerIndex: Int = 0,
    onCityPick: (Int) -> Unit = {},
    onDismissCityPicker: () -> Unit = {},
    onOpenCityPicker: () -> Unit = {},
    staleData: Boolean = false,
    syncing: Boolean = false,
    onSync: () -> Unit = {},
    activeSection: ActiveSection,
    onActiveSectionChange: (ActiveSection) -> Unit,
    centerFocus: CenterFocusArea,
    onCenterFocusChange: (CenterFocusArea) -> Unit,
    dockFocusedIndex: Int,
    onDockIndexChange: (Int) -> Unit,
    settingsFocusedIndex: Int,
    appsGridFocusedIndex: Int,
    monthDayFocusedIndex: Int,
    monthOffset: Int = 0,
    onChangeMonth: (Int) -> Unit = {},
    listFocusedColumn: Int,
    taskFocusedIndex: Int,
    groceryFocusedIndex: Int,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    currentWallpaper: String,
    wallpapers: List<WallpaperItem>,
    wallpapersEditMode: Boolean = false,
    onWallpaperClick: (WallpaperItem) -> Unit = {},
    onToggleWallpapersEdit: () -> Unit = {},
    onSearchWallpapers: () -> Unit = {},
    onDictateWallpapers: () -> Unit = {},
    wallpaperSearch: WallpaperSearchUi? = null,
    wallpaperSearchIndex: Int = 0,
    onWallpaperPick: (Int) -> Unit = {},
    onWallpaperDismiss: () -> Unit = {},
    onLaunchApp: (String) -> Unit,
    onToggleTask: (Int) -> Unit,
    onToggleGrocery: (Int) -> Unit,
    voiceInputMode: VoiceInputMode = VoiceInputMode.None,
    voiceListening: Boolean = false,
    onStartVoiceTask: () -> Unit = {},
    onStartVoiceGrocery: () -> Unit = {},
    onDismissVoice: () -> Unit = {},
    onStartTextTask: () -> Unit = {},
    onStartTextGrocery: () -> Unit = {},
    tasksEditMode: Boolean = false,
    groceriesEditMode: Boolean = false,
    onToggleTasksEdit: () -> Unit = {},
    onToggleGroceriesEdit: () -> Unit = {},
    onEditTask: (Int) -> Unit = {},
    onEditGrocery: (Int) -> Unit = {},
    listActionIndex: Int = 0,
    onActionTask: (Int, Int) -> Unit = { _, _ -> },
    onActionGrocery: (Int, Int) -> Unit = { _, _ -> },
    watch: WatchState = WatchState(),
    watchActions: WatchActions = WatchActions(),
    diceOverlay: DiceOverlayUi? = null,
    diceIndex: Int = 0,
    onDiceWatch: () -> Unit = {},
    onDiceReroll: () -> Unit = {},
    onDismissDice: () -> Unit = {},
    search: SearchUi? = null,
    searchIndex: Int = 0,
    onSearchPick: (Int) -> Unit = {},
    onSearchDismiss: () -> Unit = {},
    providers: ProvidersUi? = null,
    providersIndex: Int = 0,
    onProviderPick: (Int) -> Unit = {},
    onProviderDismiss: () -> Unit = {},
    onOpenCalendarChoice: (String) -> Unit = {},
    calendarChoiceDate: String? = null,
    calendarChoiceIndex: Int = 0,
    calendarChoiceActionIndex: Int = 0,
    calendarChoiceEvents: List<CalendarEvent> = emptyList(),
    calendarChoiceTasks: List<FamilyTask> = emptyList(),
    onCalendarAction: (Int, Int) -> Unit = { _, _ -> },
    onDismissCalendarChoice: () -> Unit = {},
    entryForm: EntryForm? = null,
    taskWhoOptions: List<String> = emptyList(),
    groceryTypeOptions: List<String> = emptyList(),
    eventTypeOptions: List<String> = emptyList(),
    onSubmitEntry: (String, String, Boolean, String?, String?) -> Unit = { _, _, _, _, _ -> },
    onCancelEntry: () -> Unit = {},
    notionSettings: NotionSettingsUi? = null,
    onOpenNotionSettings: () -> Unit = {},
    onSubmitNotionSettings: (NotionDbIds, String) -> Unit = { _, _ -> },
    onCancelNotionSettings: () -> Unit = {},
    creditsOpen: Boolean = false,
    onOpenCredits: () -> Unit = {},
    onDismissCredits: () -> Unit = {},
    screensaverActive: Boolean = false,
    screensaverWallpapers: List<WallpaperItem> = emptyList(),
    screensaverIndex: Int = 0
) {
    val primaryTextColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val secondaryTextColor = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569)
    val defaultArrowColor = if (isDarkMode) Color.White.copy(alpha = 0.7f) else Color(0xFF0F172A).copy(alpha = 0.75f)
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkMode) Color(0xFF070B12) else Color(0xFFF1F5F9))
    ) {
        AsyncImage(
            model = currentWallpaper,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDarkMode) {
                        Brush.verticalGradient(listOf(Color(0x66000000), Color(0x22000000), Color(0x77000000)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0x44FFFFFF), Color(0x11FFFFFF), Color(0x55FFFFFF)))
                    }
                )
        )

        if (activeSection == ActiveSection.CENTER) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 64.dp, end = 64.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EdgeArrow("▲", centerFocus == CenterFocusArea.ARROW_UP, defaultArrowColor) {
                        onActiveSectionChange(ActiveSection.MONTH)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    WeekStrip(weather = weather, events = events, isDarkMode = isDarkMode)
                    if (weather.hourly.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        HourlyStrip(hourly = weather.hourly, isDarkMode = isDarkMode)
                    }
                }

                NextEventBanner(events = events, isDarkMode = isDarkMode)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AmbientClockHero(textColor = primaryTextColor)
                    if (staleData) StaleDataBadge(isDarkMode = isDarkMode)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RefinedFavoritesDock(
                        apps = dockApps,
                        isDockFocused = centerFocus == CenterFocusArea.DOCK,
                        focusedIndex = dockFocusedIndex,
                        primaryTextColor = primaryTextColor,
                        onSelectIndex = {
                            onCenterFocusChange(CenterFocusArea.DOCK)
                            onDockIndexChange(it)
                        },
                        onLaunch = onLaunchApp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    EdgeArrow("▼", centerFocus == CenterFocusArea.ARROW_DOWN, defaultArrowColor) {
                        onActiveSectionChange(ActiveSection.APPS)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EdgeArrow("◀", centerFocus == CenterFocusArea.ARROW_LEFT, defaultArrowColor) {
                    onActiveSectionChange(ActiveSection.WATCH)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountBubble("🎬", watch.movies.visibleWatch().count { !it.watched }, isDarkMode)
                    CountBubble("📺", watch.shows.visibleWatch().count { !it.watched }, isDarkMode)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    changeBadge?.label(context)?.let {
                        ChangesBadge(label = it, isDarkMode = isDarkMode, onDismiss = onDismissChangeBadge)
                    }
                    CountBubble("📋", todos.count { !it.completed }, isDarkMode)
                    CountBubble("🛒", groceries.count { !it.completed }, isDarkMode)
                }
                EdgeArrow("▶", centerFocus == CenterFocusArea.ARROW_RIGHT, defaultArrowColor) {
                    onActiveSectionChange(ActiveSection.LISTS)
                }
            }
        }

        AnimatedVisibility(
            visible = activeSection == ActiveSection.WATCH,
            enter = slideInHorizontally(DrawerSlideIn) { -it / 4 } + fadeIn(DrawerFadeIn),
            exit = slideOutHorizontally(DrawerSlideOut) { -it / 4 } + fadeOut(DrawerFadeOut)
        ) {
            WatchScreen(watch = watch, actions = watchActions, isDarkMode = isDarkMode)
        }

        AnimatedVisibility(
            visible = activeSection == ActiveSection.SETTINGS,
            enter = slideInVertically(DrawerSlideIn) { it / 4 } + fadeIn(DrawerFadeIn),
            exit = slideOutVertically(DrawerSlideOut) { it / 4 } + fadeOut(DrawerFadeOut)
        ) {
            SettingsWallpaperScreen(
                isDarkMode = isDarkMode,
                focusedIndex = settingsFocusedIndex,
                currentWallpaper = currentWallpaper,
                wallpapers = wallpapers,
                wallpapersEditMode = wallpapersEditMode,
                syncing = syncing,
                onSync = onSync,
                weatherCity = weatherCity,
                onOpenCityPicker = onOpenCityPicker,
                onOpenNotionSettings = onOpenNotionSettings,
                onOpenCredits = onOpenCredits,
                onToggleDarkMode = onToggleDarkMode,
                onWallpaperClick = onWallpaperClick,
                onToggleWallpapersEdit = onToggleWallpapersEdit,
                onSearchWallpapers = onSearchWallpapers,
                onDictateWallpapers = onDictateWallpapers
            )
        }

        AnimatedVisibility(
            visible = activeSection == ActiveSection.MONTH,
            enter = slideInVertically(DrawerSlideIn) { -it / 4 } + fadeIn(DrawerFadeIn),
            exit = slideOutVertically(DrawerSlideOut) { -it / 4 } + fadeOut(DrawerFadeOut)
        ) {
            MonthCalendarScreen(
                events = events,
                tasks = todos,
                isDarkMode = isDarkMode,
                focusedDay = monthDayFocusedIndex,
                monthOffset = monthOffset,
                onChangeMonth = onChangeMonth,
                onOpenCalendarChoice = onOpenCalendarChoice
            )
        }

        AnimatedVisibility(
            visible = activeSection == ActiveSection.LISTS,
            enter = slideInHorizontally(DrawerSlideIn) { it / 4 } + fadeIn(DrawerFadeIn),
            exit = slideOutHorizontally(DrawerSlideOut) { it / 4 } + fadeOut(DrawerFadeOut)
        ) {
            FamilyListsScreen(
                todos = todos,
                groceries = groceries,
                isDarkMode = isDarkMode,
                focusedColumn = listFocusedColumn,
                focusedTaskIndex = taskFocusedIndex,
                focusedGroceryIndex = groceryFocusedIndex,
                focusedActionIndex = listActionIndex,
                onActionTask = onActionTask,
                onActionGrocery = onActionGrocery,
                onStartVoiceTask = onStartVoiceTask,
                onStartVoiceGrocery = onStartVoiceGrocery,
                onStartTextTask = onStartTextTask,
                onStartTextGrocery = onStartTextGrocery
            )
        }

        AnimatedVisibility(
            visible = activeSection == ActiveSection.APPS,
            enter = slideInVertically(DrawerSlideIn) { it / 4 } + fadeIn(DrawerFadeIn),
            exit = slideOutVertically(DrawerSlideOut) { it / 4 } + fadeOut(DrawerFadeOut)
        ) {
            AllAppsDrawerScreen(
                apps = installedApps,
                isDarkMode = isDarkMode,
                focusedAppIndex = appsGridFocusedIndex,
                favoritePackages = favoritePackages,
                editMode = appsEditMode,
                message = favoritesMessage,
                onToggleEditMode = onToggleAppsEditMode,
                onToggleFavorite = onToggleFavorite,
                onOpenSettings = { onActiveSectionChange(ActiveSection.SETTINGS) },
                onLaunch = onLaunchApp
            )
        }

        if (voiceListening) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
                    .clickable { onDismissVoice() },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                        .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                        .padding(horizontal = 48.dp, vertical = 36.dp)
                ) {
                    Text(text = "🎙️", fontSize = 48.sp)
                    Text(
                        text = when (voiceInputMode) {
                            is VoiceInputMode.AddTask -> stringResource(R.string.voice_prompt_task)
                            is VoiceInputMode.AddGrocery -> stringResource(R.string.voice_prompt_grocery)
                            is VoiceInputMode.AddMovie -> stringResource(R.string.voice_prompt_movie)
                            is VoiceInputMode.AddShow -> stringResource(R.string.voice_prompt_show)
                            is VoiceInputMode.SearchWallpaper -> stringResource(R.string.voice_prompt_wallpaper)
                            is VoiceInputMode.AddCalendarEvent -> stringResource(R.string.voice_prompt_event, voiceInputMode.dateStr)
                            else -> stringResource(R.string.voice_listening)
                        },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                    Text(
                        text = stringResource(R.string.voice_hint),
                        fontSize = 15.sp,
                        color = secondaryTextColor
                    )
                }
            }
        }

        if (calendarChoiceDate != null) {
            CalendarChoiceOverlay(
                dateStr = calendarChoiceDate,
                events = calendarChoiceEvents,
                tasks = calendarChoiceTasks,
                selectedIndex = calendarChoiceIndex,
                actionIndex = calendarChoiceActionIndex,
                isDarkMode = isDarkMode,
                onAction = onCalendarAction,
                onDismiss = onDismissCalendarChoice
            )
        }

        if (cityPickerOpen) {
            CityPickerOverlay(
                cities = WeatherCities.all,
                selectedIndex = cityPickerIndex,
                isDarkMode = isDarkMode,
                onPick = onCityPick,
                onDismiss = onDismissCityPicker
            )
        }

        if (entryForm != null) {
            EntryFormOverlay(
                form = entryForm,
                options = when (entryForm.kind) {
                    EntryKind.TASK -> taskWhoOptions
                    EntryKind.GROCERY -> groceryTypeOptions
                    EntryKind.EVENT -> eventTypeOptions
                    EntryKind.MOVIE, EntryKind.SHOW -> watch.whoOptions
                    EntryKind.WALLPAPER -> emptyList()
                },
                isDarkMode = isDarkMode,
                onSubmit = onSubmitEntry,
                onCancel = onCancelEntry
            )
        }

        if (notionSettings != null) {
            NotionSettingsOverlay(
                ui = notionSettings,
                isDarkMode = isDarkMode,
                onSubmit = onSubmitNotionSettings,
                onCancel = onCancelNotionSettings
            )
        }

        if (wallpaperSearch != null) {
            WallpaperSearchOverlay(
                ui = wallpaperSearch,
                selectedIndex = wallpaperSearchIndex,
                isDarkMode = isDarkMode,
                onPick = onWallpaperPick,
                onDismiss = onWallpaperDismiss
            )
        }

        if (search != null) {
            SearchOverlay(
                ui = search,
                selectedIndex = searchIndex,
                isDarkMode = isDarkMode,
                onPick = onSearchPick,
                onDismiss = onSearchDismiss
            )
        }

        if (providers != null) {
            ProvidersOverlay(
                ui = providers,
                selectedIndex = providersIndex,
                isDarkMode = isDarkMode,
                onPick = onProviderPick,
                onDismiss = onProviderDismiss
            )
        }

        if (creditsOpen) {
            CreditsOverlay(isDarkMode = isDarkMode, onDismiss = onDismissCredits)
        }

        if (diceOverlay != null) {
            DiceOverlay(
                ui = diceOverlay,
                focusedIndex = diceIndex,
                isDarkMode = isDarkMode,
                onWatch = onDiceWatch,
                onReroll = onDiceReroll,
                onDismiss = onDismissDice
            )
        }

        ScreensaverLayer(
            active = screensaverActive,
            wallpapers = screensaverWallpapers,
            startIndex = screensaverIndex,
            weather = weather,
            events = events
        )
    }
}

private fun formatDate(dateStr: String): String = try {
    val locale = Locale.getDefault()
    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr)
    SimpleDateFormat(localizedDateFormat("EEEE d 'de' MMMM"), locale).format(parsed!!).replaceFirstChar { it.uppercase() }
} catch (e: Exception) {
    dateStr
}

@Composable
internal fun OverlayButton(
    label: String,
    focused: Boolean,
    isDarkMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .scale(if (focused) 1.06f else 1f)
            .clip(RoundedCornerShape(50.dp))
            .background(if (focused) FocusCyan else if (isDarkMode) Color(0x33FFFFFF) else Color(0x18000000))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) FocusCyan else if (isDarkMode) Color(0x44FFFFFF) else Color(0x22000000),
                shape = RoundedCornerShape(50.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) Color.Black else if (isDarkMode) Color.White else Color(0xFF0F172A)
        )
    }
}

@Composable
private fun CalendarChoiceOverlay(
    dateStr: String,
    events: List<CalendarEvent>,
    tasks: List<FamilyTask>,
    selectedIndex: Int,
    actionIndex: Int,
    isDarkMode: Boolean,
    onAction: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBorder = if (isDarkMode) Color(0x22FFFFFF) else Color(0x18000000)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA000000))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                .padding(horizontal = 40.dp, vertical = 24.dp)
        ) {
            Text(text = formatDate(dateStr), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Text(
                text = stringResource(R.string.calendar_choice_hint),
                fontSize = 12.sp,
                color = subtextColor
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OverlayButton(stringResource(R.string.common_dictate), selectedIndex == -2, isDarkMode, onClick = { onAction(-2, 0) })
                OverlayButton(stringResource(R.string.calendar_choice_type), selectedIndex == -1, isDarkMode, onClick = { onAction(-1, 0) })
            }
            events.forEachIndexed { index, ev ->
                val isFocused = selectedIndex == index
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(if (isFocused) 1.02f else 1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isFocused) Color(0x3338BDF8) else if (isDarkMode) Color(0x18FFFFFF) else Color(0xE8FFFFFF))
                        .border(
                            width = if (isFocused) 2.dp else 1.dp,
                            color = if (isFocused) FocusCyan else cardBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = eventEmoji(ev.type) + ev.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detail = listOfNotNull(
                            ev.time,
                            ev.type.ifBlank { null },
                            if (ev.repeatsYearly) stringResource(R.string.calendar_repeats) else null
                        ).joinToString("  ·  ")
                        if (detail.isNotEmpty()) {
                            Text(text = detail, fontSize = 12.sp, color = subtextColor, maxLines = 1)
                        }
                    }
                    if (isFocused) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ActionIconButton("✎", actionIndex == 0, isDarkMode) { onAction(index, 0) }
                            ActionIconButton("✕", actionIndex == 1, isDarkMode, accentColor = Color(0xFFEF4444)) { onAction(index, 1) }
                        }
                    }
                }
            }
            tasks.forEach { task ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDarkMode) Color(0x18FFFFFF) else Color(0xE8FFFFFF))
                        .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.text,
                            fontSize = 15.sp,
                            fontWeight = if (task.completed) FontWeight.Normal else FontWeight.Medium,
                            color = if (task.completed) subtextColor else titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detail = listOfNotNull(
                            task.assignee.ifBlank { null },
                            if (task.completed) "✓" else null
                        ).joinToString("  ·  ")
                        if (detail.isNotEmpty()) {
                            Text(text = detail, fontSize = 12.sp, color = subtextColor, maxLines = 1)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x40F59E0B))
                            .border(1.dp, Color(0x99F59E0B), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.calendar_task_chip),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF59E0B)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CityPickerOverlay(
    cities: List<WeatherCity>,
    selectedIndex: Int,
    isDarkMode: Boolean,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBorder = if (isDarkMode) Color(0x22FFFFFF) else Color(0x18000000)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA000000))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                .padding(horizontal = 40.dp, vertical = 24.dp)
        ) {
            Text(text = stringResource(R.string.city_picker_title), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Text(
                text = stringResource(R.string.city_picker_hint),
                fontSize = 12.sp,
                color = subtextColor
            )
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cities.forEachIndexed { index, city ->
                    val isFocused = index == selectedIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(if (isFocused) 1.02f else 1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isFocused) Color(0x3338BDF8) else if (isDarkMode) Color(0x18FFFFFF) else Color(0xE8FFFFFF))
                            .border(
                                width = if (isFocused) 2.dp else 1.dp,
                                color = if (isFocused) FocusCyan else cardBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onPick(index) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = city.name,
                            fontSize = 15.sp,
                            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                            color = if (isFocused) FocusCyan else titleColor
                        )
                        if (isFocused) {
                            Text(text = "✓", color = FocusCyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HourlyStrip(hourly: List<HourForecast>, isDarkMode: Boolean) {
    val textColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val mutedColor = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        hourly.forEach { hour ->
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDarkMode) Color(0x990F172A) else Color(0xE6FFFFFF))
                    .border(
                        width = 1.dp,
                        color = if (isDarkMode) Color(0x33FFFFFF) else Color(0x18000000),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = hour.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = mutedColor
                )
                Text(text = hour.iconEmoji, fontSize = 18.sp)
                Text(
                    text = "${hour.tempC}°",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                if (hour.rainPct >= 30) {
                    Text(
                        text = "💧${hour.rainPct}%",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkMode) FocusCyan else Color(0xFF0369A1)
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun EntryFormOverlay(
    form: EntryForm,
    options: List<String>,
    isDarkMode: Boolean,
    onSubmit: (String, String, Boolean, String?, String?) -> Unit,
    onCancel: () -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    var text by remember { mutableStateOf(form.initialText) }
    var timeText by remember { mutableStateOf(form.initialTime ?: "") }
    var dueText by remember { mutableStateOf(form.initialDueDate ?: "") }
    var repeat by remember { mutableStateOf(form.initialRepeat) }
    var repeatTouched by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(form.initialOption) }
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var fieldFocused by remember { mutableStateOf(false) }
    var addFocused by remember { mutableStateOf(false) }
    var cancelFocused by remember { mutableStateOf(false) }
    val optionList = remember(options) { listOf("") + options }
    val chipRequesters = remember(options) { optionList.associateWith { androidx.compose.ui.focus.FocusRequester() } }
    val addRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val cancelRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val toggleRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val timeRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val dueRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val stop = androidx.compose.ui.focus.FocusRequester.Cancel
    val isEvent = form.kind == EntryKind.EVENT
    val isTask = form.kind == EntryKind.TASK
    val selectedChip = if (options.isNotEmpty()) chipRequesters[selected] else null
    val belowTitle = when {
        isEvent -> timeRequester
        isTask -> dueRequester
        else -> selectedChip ?: addRequester
    }
    val belowChips = if (isEvent) toggleRequester else addRequester
    val belowTime = selectedChip ?: toggleRequester
    val belowDue = selectedChip ?: addRequester
    val aboveButtons = if (isEvent) toggleRequester else if (isTask) dueRequester else (selectedChip ?: focusRequester)
    val chipCount = if (options.isNotEmpty()) optionList.size else 0
    val extraPoint = if (isEvent || isTask) 1 else 0
    val firstChipPoint = extraPoint + 1
    val lastChipPoint = extraPoint + chipCount
    val togglePoint = if (isEvent) lastChipPoint + 1 else Int.MIN_VALUE
    val addPoint = if (isEvent) lastChipPoint + 2 else lastChipPoint + 1
    val cancelPoint = addPoint + 1
    val belowButtonsPoint = if (isEvent) togglePoint else addPoint
    val aboveButtonsPoint = if (isEvent) togglePoint else if (isTask) extraPoint else firstChipPoint
    val chipUpPoint = extraPoint
    var focusPoint by remember { mutableStateOf(0) }

    val isEdit = form.editId != null
    val isWatch = form.kind == EntryKind.MOVIE || form.kind == EntryKind.SHOW
    val optionLabel = if (form.kind == EntryKind.TASK || isWatch) {
        stringResource(R.string.entry_option_who)
    } else {
        stringResource(R.string.entry_option_type)
    }
    val heading = when (form.kind) {
        EntryKind.WALLPAPER -> stringResource(R.string.entry_wallpaper)
        EntryKind.MOVIE -> if (isEdit) stringResource(R.string.entry_movie_edit) else stringResource(R.string.entry_movie_new)
        EntryKind.SHOW -> if (isEdit) stringResource(R.string.entry_show_edit) else stringResource(R.string.entry_show_new)
        EntryKind.TASK -> if (isEdit) stringResource(R.string.entry_task_edit) else stringResource(R.string.entry_task_new)
        EntryKind.GROCERY -> if (isEdit) stringResource(R.string.entry_grocery_edit) else stringResource(R.string.entry_grocery_new)
        EntryKind.EVENT -> stringResource(
            if (isEdit) R.string.entry_event_edit else R.string.entry_event_new,
            formatDate(form.dateStr ?: "")
        )
    }

    fun submit() {
        val value = text.trim()
        if (value.isNotEmpty()) onSubmit(value, selected, repeat && isEvent, timeText, dueText) else onCancel()
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .onPreviewKeyEvent { event: androidx.compose.ui.input.key.KeyEvent ->
                val native = event.nativeKeyEvent
                if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                fun request(point: Int) {
                    when {
                        point == 0 -> focusRequester.requestFocus()
                        point == extraPoint && isEvent -> timeRequester.requestFocus()
                        point == extraPoint && isTask -> dueRequester.requestFocus()
                        point in firstChipPoint..lastChipPoint -> chipRequesters.getValue(optionList[point - extraPoint - 1]).requestFocus()
                        point == togglePoint -> toggleRequester.requestFocus()
                        point == addPoint -> addRequester.requestFocus()
                        point == cancelPoint -> cancelRequester.requestFocus()
                    }
                }
                when (native.keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_DOWN -> when (focusPoint) {
                        0, extraPoint -> request(if (chipCount > 0) firstChipPoint else belowButtonsPoint)
                        in firstChipPoint..lastChipPoint -> request(belowButtonsPoint)
                        togglePoint -> request(addPoint)
                        else -> {}
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_UP -> when (focusPoint) {
                        in firstChipPoint..lastChipPoint -> request(chipUpPoint)
                        togglePoint -> request(if (chipCount > 0) extraPoint + 1 + optionList.indexOf(selected) else chipUpPoint)
                        addPoint, cancelPoint -> request(aboveButtonsPoint)
                        else -> {}
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT -> when (focusPoint) {
                        in (firstChipPoint + 1)..lastChipPoint -> request(focusPoint - 1)
                        cancelPoint -> request(addPoint)
                        else -> {}
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> when (focusPoint) {
                        in firstChipPoint..(lastChipPoint - 1) -> request(focusPoint + 1)
                        addPoint -> request(cancelPoint)
                        else -> {}
                    }
                    else -> return@onPreviewKeyEvent false
                }
                true
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .padding(top = 28.dp)
                .fillMaxWidth(0.78f)
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                .padding(24.dp)
        ) {
            Text(text = heading, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = titleColor)

            androidx.compose.foundation.text.BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = titleColor, fontSize = 22.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(FocusCyan),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Next,
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onNext = {
                    keyboard?.hide()
                    belowTitle.requestFocus()
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusProperties {
                        down = belowTitle
                        up = stop
                        left = stop
                        right = stop
                    }
                    .focusRequester(focusRequester)
                    .onFocusChanged {
                        fieldFocused = it.isFocused
                        if (it.isFocused) focusPoint = 0
                        if (!it.isFocused) keyboard?.hide()
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDarkMode) Color(0x22FFFFFF) else Color(0x0F000000))
                    .border(
                        width = if (fieldFocused) 2.5.dp else 1.dp,
                        color = if (fieldFocused) FocusCyan else subtextColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                decorationBox = { inner ->
                    Box {
                        if (text.isEmpty()) Text(text = stringResource(R.string.entry_placeholder), fontSize = 22.sp, color = subtextColor)
                        inner()
                    }
                }
            )

            if (isEvent) {
                Text(text = stringResource(R.string.entry_time_label), fontSize = 13.sp, color = subtextColor, fontWeight = FontWeight.Medium)
                var timeFocused by remember { mutableStateOf(false) }
                androidx.compose.foundation.text.BasicTextField(
                    value = timeText,
                    onValueChange = { timeText = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = titleColor, fontSize = 18.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(FocusCyan),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Next
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onNext = {
                        keyboard?.hide()
                        belowTime.requestFocus()
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(timeRequester)
                        .focusProperties {
                            up = focusRequester
                            down = belowTime
                            left = stop
                            right = stop
                        }
                        .onFocusChanged { timeFocused = it.isFocused; if (it.isFocused) focusPoint = extraPoint }
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDarkMode) Color(0x22FFFFFF) else Color(0x0F000000))
                        .border(
                            width = if (timeFocused) 2.5.dp else 1.dp,
                            color = if (timeFocused) FocusCyan else subtextColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        Box {
                            if (timeText.isEmpty()) Text(text = "HH:MM", fontSize = 18.sp, color = subtextColor)
                            inner()
                        }
                    }
                )
            }

            if (isTask) {
                Text(text = stringResource(R.string.entry_due_label), fontSize = 13.sp, color = subtextColor, fontWeight = FontWeight.Medium)
                var dueFocused by remember { mutableStateOf(false) }
                androidx.compose.foundation.text.BasicTextField(
                    value = dueText,
                    onValueChange = { dueText = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = titleColor, fontSize = 18.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(FocusCyan),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Next
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onNext = {
                        keyboard?.hide()
                        belowDue.requestFocus()
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(dueRequester)
                        .focusProperties {
                            up = focusRequester
                            down = belowDue
                            left = stop
                            right = stop
                        }
                        .onFocusChanged { dueFocused = it.isFocused; if (it.isFocused) focusPoint = extraPoint }
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDarkMode) Color(0x22FFFFFF) else Color(0x0F000000))
                        .border(
                            width = if (dueFocused) 2.5.dp else 1.dp,
                            color = if (dueFocused) FocusCyan else subtextColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        Box {
                            if (dueText.isEmpty()) Text(text = stringResource(R.string.entry_due_placeholder), fontSize = 18.sp, color = subtextColor)
                            inner()
                        }
                    }
                )
            }

            if (options.isNotEmpty()) {
                Text(text = optionLabel, fontSize = 13.sp, color = subtextColor, fontWeight = FontWeight.Medium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    optionList.forEachIndexed { index, option ->
                        var chipFocused by remember { mutableStateOf(false) }
                        val isSelected = option == selected
                        Box(
                            modifier = Modifier
                                .focusRequester(chipRequesters.getValue(option))
                                .focusProperties {
                                    left = if (index > 0) chipRequesters.getValue(optionList[index - 1]) else stop
                                    right = if (index < optionList.lastIndex) chipRequesters.getValue(optionList[index + 1]) else stop
                                    up = if (isEvent) timeRequester else if (isTask) dueRequester else focusRequester
                                    down = belowChips
                                }
                                .onFocusChanged { chipFocused = it.isFocused; if (it.isFocused) focusPoint = extraPoint + 1 + index }
                                .clip(RoundedCornerShape(50.dp))
                                .background(
                                    if (chipFocused) FocusCyan
                                    else if (isSelected) Color(0x4438BDF8)
                                    else if (isDarkMode) Color(0x22FFFFFF) else Color(0x12000000)
                                )
                                .border(
                                    width = if (chipFocused || isSelected) 2.dp else 1.dp,
                                    color = if (chipFocused) FocusCyan else if (isSelected) FocusCyan else if (isDarkMode) Color(0x44FFFFFF) else Color(0x22000000),
                                    shape = RoundedCornerShape(50.dp)
                                )
                                .clickable {
                                    selected = option
                                    if (form.kind == EntryKind.EVENT && form.editId == null && !repeatTouched) {
                                        repeat = option.contains("cumple", ignoreCase = true)
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = (if (isSelected) "✓ " else "") + option.ifEmpty { stringResource(R.string.entry_option_unassigned) },
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (chipFocused) Color.Black else titleColor
                            )
                        }
                    }
                }
            }

            if (form.kind == EntryKind.EVENT) {
                var repeatFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .focusRequester(toggleRequester)
                        .focusProperties {
                            up = selectedChip ?: timeRequester
                            down = addRequester
                            left = stop
                            right = stop
                        }
                        .onFocusChanged { repeatFocused = it.isFocused; if (it.isFocused) focusPoint = togglePoint }
                        .clip(RoundedCornerShape(50.dp))
                        .background(
                            if (repeatFocused) FocusCyan
                            else if (repeat) Color(0x4438BDF8)
                            else if (isDarkMode) Color(0x22FFFFFF) else Color(0x12000000)
                        )
                        .border(
                            width = if (repeatFocused || repeat) 2.dp else 1.dp,
                            color = if (repeatFocused || repeat) FocusCyan else if (isDarkMode) Color(0x44FFFFFF) else Color(0x22000000),
                            shape = RoundedCornerShape(50.dp)
                        )
                        .clickable {
                            repeat = !repeat
                            repeatTouched = true
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = (if (repeat) "☑" else "☐") + "  " + stringResource(R.string.entry_repeat_yearly),
                        fontSize = 15.sp,
                        fontWeight = if (repeat) FontWeight.Bold else FontWeight.Medium,
                        color = if (repeatFocused) Color.Black else titleColor
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OverlayButton(
                    label = when {
                        form.kind == EntryKind.WALLPAPER -> stringResource(R.string.common_search)
                        isWatch && (!isEdit || text.trim() != form.initialText.trim()) -> stringResource(R.string.common_search)
                        isEdit -> stringResource(R.string.entry_save)
                        else -> stringResource(R.string.entry_add)
                    },
                    focused = addFocused,
                    isDarkMode = isDarkMode,
                    onClick = { submit() },
                    modifier = Modifier
                        .focusRequester(addRequester)
                        .focusProperties {
                            up = aboveButtons
                            down = stop
                            left = stop
                            right = cancelRequester
                        }
                        .onFocusChanged { addFocused = it.isFocused; if (it.isFocused) focusPoint = addPoint }
                )
                OverlayButton(
                    label = stringResource(R.string.entry_cancel),
                    focused = cancelFocused,
                    isDarkMode = isDarkMode,
                    onClick = onCancel,
                    modifier = Modifier
                        .focusRequester(cancelRequester)
                        .focusProperties {
                            up = aboveButtons
                            down = stop
                            left = addRequester
                            right = stop
                        }
                        .onFocusChanged { cancelFocused = it.isFocused; if (it.isFocused) focusPoint = cancelPoint }
                )
            }
        }
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun NotionSettingsOverlay(
    ui: NotionSettingsUi,
    isDarkMode: Boolean,
    onSubmit: (NotionDbIds, String) -> Unit,
    onCancel: () -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val labels = listOf(
        stringResource(R.string.settings_notion_token),
        stringResource(R.string.settings_notion_db_calendar),
        stringResource(R.string.settings_notion_db_todos),
        stringResource(R.string.settings_notion_db_shopping),
        stringResource(R.string.settings_notion_db_movies),
        stringResource(R.string.settings_notion_db_shows)
    )
    val values = remember(ui) {
        mutableStateListOf(ui.token, ui.ids.calendar, ui.ids.todos, ui.ids.shopping, ui.ids.movies, ui.ids.shows)
    }
    val requesters = remember(labels.size) { List(labels.size) { androidx.compose.ui.focus.FocusRequester() } }
    val saveRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val cancelRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    var saveFocused by remember { mutableStateOf(false) }
    var cancelFocused by remember { mutableStateOf(false) }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val stop = androidx.compose.ui.focus.FocusRequester.Cancel

    LaunchedEffect(Unit) {
        requesters.first().requestFocus()
        keyboard?.show()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000)),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(top = 24.dp)
                .fillMaxWidth(0.78f)
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Text(text = stringResource(R.string.settings_notion_title), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Text(
                text = stringResource(R.string.settings_notion_hint),
                fontSize = 12.sp,
                color = subtextColor
            )
            labels.forEachIndexed { index, label ->
                var fieldFocused by remember { mutableStateOf(false) }
                Text(text = label, fontSize = 12.sp, color = subtextColor, fontWeight = FontWeight.Medium)
                androidx.compose.foundation.text.BasicTextField(
                    value = values[index],
                    onValueChange = { values[index] = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = titleColor, fontSize = 17.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(FocusCyan),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(requesters[index])
                        .focusProperties {
                            up = if (index > 0) requesters[index - 1] else stop
                            down = if (index < labels.lastIndex) requesters[index + 1] else saveRequester
                            left = stop
                            right = stop
                        }
                        .onFocusChanged {
                            fieldFocused = it.isFocused
                            if (!it.isFocused) keyboard?.hide()
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDarkMode) Color(0x22FFFFFF) else Color(0x0F000000))
                        .border(
                            width = if (fieldFocused) 2.5.dp else 1.dp,
                            color = if (fieldFocused) FocusCyan else subtextColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OverlayButton(
                    label = stringResource(R.string.entry_save),
                    focused = saveFocused,
                    isDarkMode = isDarkMode,
                    onClick = {
                        onSubmit(
                            NotionDbIds.normalized(values[1], values[2], values[3], values[4], values[5]),
                            values[0]
                        )
                    },
                    modifier = Modifier
                        .focusRequester(saveRequester)
                        .focusProperties {
                            up = requesters[labels.lastIndex]
                            down = stop
                            left = stop
                            right = cancelRequester
                        }
                        .onFocusChanged { saveFocused = it.isFocused }
                )
                OverlayButton(
                    label = stringResource(R.string.entry_cancel),
                    focused = cancelFocused,
                    isDarkMode = isDarkMode,
                    onClick = onCancel,
                    modifier = Modifier
                        .focusRequester(cancelRequester)
                        .focusProperties {
                            up = requesters[labels.lastIndex]
                            down = stop
                            left = saveRequester
                            right = stop
                        }
                        .onFocusChanged { cancelFocused = it.isFocused }
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// HOME PIECES: WEEK STRIP, DOCK, EDGE ARROWS, COUNT BUBBLES, CLOCK
// -----------------------------------------------------------------------------

fun eventAccent(type: String): Color = when {
    type.contains("cumple", ignoreCase = true) -> Color(0xFFF43F5E)
    type.contains("fiesta", ignoreCase = true) -> Color(0xFF8B5CF6)
    type.contains("médico", ignoreCase = true) || type.contains("medico", ignoreCase = true) -> Color(0xFF14B8A6)
    type.contains("excursi", ignoreCase = true) -> Color(0xFF10B981)
    type.contains("tarea", ignoreCase = true) -> Color(0xFFF59E0B)
    else -> Color(0xFF0284C7)
}

private fun eventEmoji(type: String): String = when {
    type.contains("cumple", ignoreCase = true) -> "🎂 "
    type.contains("fiesta", ignoreCase = true) -> "🎉 "
    type.contains("médico", ignoreCase = true) || type.contains("medico", ignoreCase = true) -> "🩺 "
    type.contains("excursi", ignoreCase = true) -> "🚌 "
    else -> ""
}

@Composable
private fun EventChip(event: CalendarEvent, isDarkMode: Boolean, compact: Boolean = false) {
    val accent = eventAccent(event.type)
    val shape = RoundedCornerShape(if (compact) 6.dp else 8.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = if (isDarkMode) 0.40f else 0.26f))
            .border(1.dp, accent.copy(alpha = 0.85f), shape)
            .padding(horizontal = 6.dp, vertical = if (compact) 1.dp else 3.dp)
    ) {
        Text(
            text = (if (compact) "" else eventEmoji(event.type)) +
                (event.time?.let { "$it " } ?: "") +
                event.title,
            fontSize = if (compact) 9.sp else 10.sp,
            lineHeight = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDarkMode) Color.White else Color(0xFF0F172A),
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TaskChip(task: FamilyTask, isDarkMode: Boolean) {
    val accent = Color(0xFFF59E0B)
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = if (isDarkMode) 0.40f else 0.26f))
            .border(1.dp, accent.copy(alpha = 0.85f), shape)
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text(
            text = task.text,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDarkMode) Color.White else Color(0xFF0F172A),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EdgeArrow(symbol: String, focused: Boolean, defaultColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .scale(if (focused) 1.3f else 1f)
            .clip(CircleShape)
            .background(if (focused) Color(0x3338BDF8) else Color.Transparent)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) FocusCyan else Color.Transparent,
                shape = CircleShape
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = if (focused) FocusCyan else defaultColor,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
    }
}

@Composable
private fun CountBubble(icon: String, count: Int, isDarkMode: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(if (isDarkMode) Color(0x990F172A) else Color(0xE6FFFFFF))
            .border(1.dp, if (isDarkMode) Color(0x33FFFFFF) else Color(0x18000000), RoundedCornerShape(50.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = icon, fontSize = 14.sp)
        Text(
            text = "$count",
            color = if (isDarkMode) Color.White else Color(0xFF0F172A),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private data class DayPillInfo(
    val dayLabel: String,
    val dayNum: Int,
    val isToday: Boolean,
    val events: List<CalendarEvent>
)

private const val MAX_DAY_CHIPS = 5

@Composable
fun WeekStrip(weather: WeatherInfo, events: List<CalendarEvent>, isDarkMode: Boolean) {
    var dayStamp by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            dayStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
    }
    val eventsSnapshot = events.toList()
    val dayPills = remember(dayStamp, eventsSnapshot) {
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sdfDayName = SimpleDateFormat("EEE", Locale.getDefault())
        (0..6).map { offset ->
            val dayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            val dateStr = sdfDate.format(dayCal.time)
            DayPillInfo(
                dayLabel = sdfDayName.format(dayCal.time).uppercase().take(3),
                dayNum = dayCal.get(Calendar.DAY_OF_MONTH),
                isToday = offset == 0,
                events = eventsSnapshot.orderedForDay(dateStr)
            )
        }
    }
    val textColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val mutedColor = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = weather.iconEmoji, fontSize = 26.sp, textAlign = TextAlign.Center)
            Text(text = "${weather.tempC}°C", fontWeight = FontWeight.Bold, color = textColor, fontSize = 14.sp)
        }
        dayPills.forEach { pill ->
            val accent = if (pill.isToday) FocusCyan else null
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (pill.isToday) (if (isDarkMode) Color(0x660284C7) else Color(0xE6E0F2FE))
                        else if (isDarkMode) Color(0x990F172A) else Color(0xE6FFFFFF)
                    )
                    .border(
                        width = if (pill.isToday) 1.5.dp else 1.dp,
                        color = accent ?: if (isDarkMode) Color(0x33FFFFFF) else Color(0x18000000),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 7.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (pill.isToday) stringResource(R.string.calendar_today) else pill.dayLabel,
                        fontWeight = FontWeight.Bold,
                        color = if (pill.isToday) (if (isDarkMode) FocusCyan else Color(0xFF0369A1)) else mutedColor,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${pill.dayNum}",
                        fontWeight = FontWeight.Bold,
                        color = if (pill.isToday) (if (isDarkMode) FocusCyan else Color(0xFF0369A1)) else textColor,
                        fontSize = 14.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(if (isDarkMode) Color(0x33FFFFFF) else Color(0x22000000))
                )
                val overflow = pill.events.size > MAX_DAY_CHIPS
                val shown = if (overflow) pill.events.take(MAX_DAY_CHIPS - 1) else pill.events
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    shown.forEach { EventChip(it, isDarkMode) }
                    if (overflow) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.events_more,
                                pill.events.size - shown.size,
                                pill.events.size - shown.size
                            ),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = mutedColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RefinedFavoritesDock(
    apps: List<InstalledApp>,
    isDockFocused: Boolean,
    focusedIndex: Int,
    primaryTextColor: Color,
    onSelectIndex: (Int) -> Unit,
    onLaunch: (String) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        apps.forEachIndexed { index, app ->
            val isSelected = isDockFocused && index == focusedIndex
            Column(
                modifier = Modifier
                    .scale(if (isSelected) 1.2f else 1f)
                    .clickable {
                        onSelectIndex(index)
                        onLaunch(app.packageName)
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(if (app.iconBitmap != null) Color.Transparent else Color(app.color))
                        .border(
                            width = if (isSelected) 3.5.dp else 1.5.dp,
                            color = if (isSelected) FocusCyan else Color(0x44FFFFFF),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (app.iconBitmap != null) {
                        Image(
                            bitmap = app.iconBitmap.asImageBitmap(),
                            contentDescription = app.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(text = app.iconEmoji, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = app.name,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) FocusCyan else primaryTextColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AmbientClockHero(textColor: Color) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat(localizedDateFormat("EEEE, d 'de' MMMM 'de' yyyy"), Locale.getDefault()) }
    val clockShadow = androidx.compose.ui.graphics.Shadow(
        if (textColor == Color.White) Color(0xAA000000) else Color(0xAAFFFFFF),
        blurRadius = 14f
    )
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            kotlinx.coroutines.delay(15_000L)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = timeFormat.format(now),
            color = textColor,
            fontSize = 88.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-2).sp,
            style = androidx.compose.ui.text.TextStyle(shadow = clockShadow)
        )
        Text(
            text = dateFormat.format(now).replaceFirstChar { it.uppercase() },
            color = textColor,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            style = androidx.compose.ui.text.TextStyle(shadow = clockShadow)
        )
    }
}

@Composable
private fun StaleDataBadge(isDarkMode: Boolean) {
    val textColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    Text(
        text = stringResource(R.string.home_offline),
        color = textColor,
        fontSize = 12.sp,
        modifier = Modifier
            .padding(top = 6.dp)
            .background(
                color = if (isDarkMode) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

@Composable
private fun ChangesBadge(label: String, isDarkMode: Boolean, onDismiss: () -> Unit) {
    Text(
        text = label,
        color = if (isDarkMode) Color.White else Color(0xFF0F172A),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                color = if (isDarkMode) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            )
            .clickable(onClick = onDismiss)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun NextEventBanner(events: List<CalendarEvent>, isDarkMode: Boolean) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            now = Date()
        }
    }
    val dayFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val today = dayFormat.format(now)
    val tomorrow = dayFormat.format(Calendar.getInstance().apply { time = now; add(Calendar.DAY_OF_YEAR, 1) }.time)
    val next = events.nextUpcomingEvent(today, SimpleDateFormat("HH:mm", Locale.getDefault()).format(now))
        ?: return
    val accent = eventAccent(next.event.type)
    val dayLabel = when (next.dateStr) {
        today -> stringResource(R.string.day_today)
        tomorrow -> stringResource(R.string.day_tomorrow)
        else -> formatDate(next.dateStr)
    }
    val timeLabel = next.event.time?.let { stringResource(R.string.day_at_time, it) } ?: ""
    val emoji = eventEmoji(next.event.type).ifBlank { "⏰" }.trim()
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = if (isDarkMode) 0.45f else 0.30f))
            .border(1.5.dp, accent, RoundedCornerShape(16.dp))
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text = emoji, fontSize = 20.sp)
        Text(
            text = stringResource(
                R.string.event_line,
                stringResource(R.string.day_next),
                next.event.title,
                dayLabel,
                timeLabel
            ),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDarkMode) Color.White else Color(0xFF0F172A),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// -----------------------------------------------------------------------------
// DRAWER 1 (LEFT ◀): SETTINGS & PERSONALIZATION (THEME & WALLPAPERS)
// -----------------------------------------------------------------------------

@Composable
fun SettingsWallpaperScreen(
    isDarkMode: Boolean,
    focusedIndex: Int,
    currentWallpaper: String,
    wallpapers: List<WallpaperItem>,
    wallpapersEditMode: Boolean,
    syncing: Boolean,
    onSync: () -> Unit,
    weatherCity: String,
    onOpenCityPicker: () -> Unit,
    onOpenNotionSettings: () -> Unit,
    onOpenCredits: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onWallpaperClick: (WallpaperItem) -> Unit,
    onToggleWallpapersEdit: () -> Unit,
    onSearchWallpapers: () -> Unit,
    onDictateWallpapers: () -> Unit
) {
    val context = LocalContext.current
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBg = if (isDarkMode) Color(0x14FFFFFF) else Color(0xD9FFFFFF)
    val cardBorder = if (isDarkMode) Color(0x22FFFFFF) else Color(0x18000000)
    val leftListState = rememberLazyListState()
    LaunchedEffect(focusedIndex) {
        if (focusedIndex in 0..5) leftListState.ensureVisible(focusedIndex + if (focusedIndex >= 2) 1 else 0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkMode) Color(0xDD0F172A) else Color(0xE3F8FAFC))
            .padding(ScreenPadding)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            color = titleColor,
            fontSize = 30.sp,
            fontWeight = FontWeight.Light
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Left Card: Theme & Display
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBg)
                    .border(1.5.dp, cardBorder, RoundedCornerShape(20.dp))
                    .padding(24.dp)
            ) {
                Text(text = stringResource(R.string.settings_color_mode), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = titleColor)
                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    state = leftListState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        val isDarkFocused = focusedIndex == 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (isDarkFocused) 1.03f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDarkFocused) Color(0x3338BDF8) else if (isDarkMode) Color(0x180284C7) else Color(0x0A000000))
                                .border(
                                    width = if (isDarkFocused) 2.5.dp else if (isDarkMode) 1.5.dp else 1.dp,
                                    color = if (isDarkFocused) FocusCyan else if (isDarkMode) Color(0xFF0284C7) else Color(0x18000000),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { if (!isDarkMode) onToggleDarkMode() }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = "🌙", fontSize = 24.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(R.string.settings_dark_mode), fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)
                                Text(text = stringResource(R.string.settings_dark_mode_sub), fontSize = 12.sp, color = subtextColor)
                            }
                            if (isDarkMode) {
                                Text(text = "✓", color = FocusCyan, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                        }
                    }

                    item {
                        val isLightFocused = focusedIndex == 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (isLightFocused) 1.03f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isLightFocused) Color(0x3338BDF8) else if (!isDarkMode) Color(0x180284C7) else Color(0x0A000000))
                                .border(
                                    width = if (isLightFocused) 2.5.dp else if (!isDarkMode) 1.5.dp else 1.dp,
                                    color = if (isLightFocused) FocusCyan else if (!isDarkMode) Color(0xFF0284C7) else Color(0x18000000),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { if (isDarkMode) onToggleDarkMode() }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = "☀️", fontSize = 24.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(R.string.settings_light_mode), fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)
                                Text(text = stringResource(R.string.settings_light_mode_sub), fontSize = 12.sp, color = subtextColor)
                            }
                            if (!isDarkMode) {
                                Text(text = "✓", color = FocusCyan, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(12.dp)) }

                    item {
                        val isSettingsFocused = focusedIndex == 2
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (isSettingsFocused) 1.03f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSettingsFocused) Color(0x3338BDF8) else Color(0x12888888))
                                .border(
                                    width = if (isSettingsFocused) 2.5.dp else 1.dp,
                                    color = if (isSettingsFocused) FocusCyan else cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    try {
                                        context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        })
                                    } catch (e: Exception) {}
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = "⚙️", fontSize = 24.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(R.string.settings_tv), fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)
                                Text(text = stringResource(R.string.settings_tv_sub), fontSize = 12.sp, color = subtextColor)
                            }
                            Text(text = "▶", color = subtextColor, fontSize = 16.sp)
                        }
                    }

                    item {
                        val isSyncFocused = focusedIndex == 3
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (isSyncFocused) 1.03f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSyncFocused) Color(0x3338BDF8) else Color(0x12888888))
                                .border(
                                    width = if (isSyncFocused) 2.5.dp else 1.dp,
                                    color = if (isSyncFocused) FocusCyan else cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSync() }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = if (syncing) "⏳" else "🔄", fontSize = 24.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(R.string.settings_sync), fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)
                                Text(
                                    text = if (syncing) stringResource(R.string.settings_syncing) else stringResource(R.string.settings_sync_sub),
                                    fontSize = 12.sp,
                                    color = subtextColor
                                )
                            }
                            Text(text = "▶", color = subtextColor, fontSize = 16.sp)
                        }
                    }

                    item {
                        val isCityFocused = focusedIndex == 4
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (isCityFocused) 1.03f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCityFocused) Color(0x3338BDF8) else Color(0x12888888))
                                .border(
                                    width = if (isCityFocused) 2.5.dp else 1.dp,
                                    color = if (isCityFocused) FocusCyan else cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onOpenCityPicker() }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = "🌦️", fontSize = 24.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(R.string.settings_weather_city), fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)
                                Text(
                                    text = stringResource(R.string.settings_weather_city_sub, weatherCity),
                                    fontSize = 12.sp,
                                    color = subtextColor
                                )
                            }
                            Text(text = "▶", color = subtextColor, fontSize = 16.sp)
                        }
                    }

                    item {
                        val isNotionFocused = focusedIndex == 5
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (isNotionFocused) 1.03f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isNotionFocused) Color(0x3338BDF8) else Color(0x12888888))
                                .border(
                                    width = if (isNotionFocused) 2.5.dp else 1.dp,
                                    color = if (isNotionFocused) FocusCyan else cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onOpenNotionSettings() }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = "🔗", fontSize = 24.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(R.string.settings_notion), fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)
                                Text(text = stringResource(R.string.settings_notion_sub), fontSize = 12.sp, color = subtextColor)
                            }
                            Text(text = "▶", color = subtextColor, fontSize = 16.sp)
                        }
                    }

                    item {
                        val isCreditsFocused = focusedIndex == 6
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (isCreditsFocused) 1.03f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCreditsFocused) Color(0x3338BDF8) else Color(0x12888888))
                                .border(
                                    width = if (isCreditsFocused) 2.5.dp else 1.dp,
                                    color = if (isCreditsFocused) FocusCyan else cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onOpenCredits() }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = "ℹ️", fontSize = 24.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(R.string.settings_credits), fontWeight = FontWeight.Bold, color = titleColor, fontSize = 16.sp)
                                Text(text = stringResource(R.string.settings_credits_sub), fontSize = 12.sp, color = subtextColor)
                            }
                            Text(text = "▶", color = subtextColor, fontSize = 16.sp)
                        }
                    }
                }
            }

            val wallpaperListState = rememberLazyListState()
            LaunchedEffect(focusedIndex) {
                if (focusedIndex >= 10) wallpaperListState.ensureVisible(focusedIndex - 10)
            }
            val amber = Color(0xFFFBBF24)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBg)
                    .border(1.5.dp, cardBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Text(text = stringResource(R.string.settings_wallpapers_title), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = titleColor)
                Text(
                    text = if (wallpapersEditMode) stringResource(R.string.settings_wallpapers_edit_hint)
                    else pluralStringResource(R.plurals.wallpapers_count, wallpapers.size, wallpapers.size),
                    fontSize = 12.sp,
                    color = if (wallpapersEditMode) amber else subtextColor
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeaderChip(
                        label = if (wallpapersEditMode) stringResource(R.string.common_done) else stringResource(R.string.common_edit),
                        focused = focusedIndex == 7,
                        isDarkMode = isDarkMode,
                        titleColor = titleColor,
                        cardBorder = cardBorder,
                        active = wallpapersEditMode,
                        onClick = onToggleWallpapersEdit
                    )
                    HeaderChip(stringResource(R.string.common_search), focusedIndex == 8, isDarkMode, titleColor, cardBorder, onClick = onSearchWallpapers)
                    HeaderChip(stringResource(R.string.common_dictate), focusedIndex == 9, isDarkMode, titleColor, cardBorder, onClick = onDictateWallpapers)
                }
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    state = wallpaperListState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp, horizontal = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    itemsIndexed(wallpapers) { wIdx, wall ->
                        val isWallFocused = focusedIndex == 10 + wIdx
                        val isWallSelected = currentWallpaper == wall.assetPath
                        val removable = wallpapersEditMode && wall.isCustom()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (isWallFocused) 1.02f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isWallFocused) Color(0x3338BDF8) else if (isWallSelected) Color(0x180284C7) else Color(0x0A000000))
                                .border(
                                    width = if (isWallFocused) 2.5.dp else if (isWallSelected) 1.5.dp else 1.dp,
                                    color = if (isWallFocused) FocusCyan else if (isWallSelected) Color(0xFF0284C7) else if (removable) amber else cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onWallpaperClick(wall) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = wall.assetPath,
                                contentDescription = wall.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 80.dp, height = 45.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = wall.name,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (wall.subtitleRes != 0) {
                                    Text(text = stringResource(wall.subtitleRes), fontSize = 11.sp, color = subtextColor)
                                }
                            }
                            when {
                                removable -> Text(text = "🗑", fontSize = 16.sp, color = amber)
                                isWallSelected -> Text(text = stringResource(R.string.wallpaper_active), color = FocusCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WallpaperSearchOverlay(
    ui: WallpaperSearchUi,
    selectedIndex: Int,
    isDarkMode: Boolean,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val results = ui.results
    val cellCount = (results?.size ?: 0) + (if (ui.hasPrev) 1 else 0) + (if (ui.hasMore) 1 else 0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE6000000))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Text(text = stringResource(R.string.wallpaper_search_title, ui.query), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Text(
                text = when {
                    ui.busy != null -> ui.busy
                    ui.message != null -> ui.message
                    results == null -> stringResource(R.string.common_searching)
                    ui.failed -> stringResource(R.string.wallpaper_search_failed)
                    results.isEmpty() -> stringResource(R.string.wallpaper_search_empty)
                    else -> stringResource(R.string.wallpaper_search_hint)
                },
                fontSize = 13.sp,
                color = if (ui.message != null) FocusCyan else subtextColor
            )
            if (results != null) {
                val cells = results.map<WallpaperResult, WallpaperResult?> { it } +
                    (if (ui.hasPrev) listOf(null) else emptyList()) +
                    (if (ui.hasMore) listOf(null) else emptyList())
                cells.indices.chunked(5).forEach { rowIdx ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        rowIdx.forEach { i ->
                            val focused = i == selectedIndex
                            val item = cells[i]
                            val navLabel = if (i == results.size && ui.hasPrev) stringResource(R.string.wallpaper_prev) else stringResource(R.string.wallpaper_more)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(16f / 9f)
                                    .scale(if (focused) 1.05f else 1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isDarkMode) Color(0x22FFFFFF) else Color(0x14000000))
                                    .border(
                                        width = if (focused) 3.dp else 1.dp,
                                        color = if (focused) FocusCyan else if (isDarkMode) Color(0x33FFFFFF) else Color(0x22000000),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onPick(i) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (item != null) {
                                    AsyncImage(
                                        model = item.thumbUrl,
                                        contentDescription = item.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(text = navLabel, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = titleColor)
                                }
                            }
                        }
                        repeat(5 - rowIdx.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// SHARED HELPERS
// -----------------------------------------------------------------------------

private val ScreenPadding = PaddingValues(horizontal = 48.dp, vertical = 28.dp)

private suspend fun LazyListState.ensureVisible(index: Int) {
    if (index < 0) {
        scrollToItem(0)
        return
    }
    val info = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    when {
        info == null -> animateScrollToItem(index)
        info.offset + info.size > layoutInfo.viewportEndOffset ->
            animateScrollBy((info.offset + info.size - layoutInfo.viewportEndOffset + 12).toFloat())
        info.offset < layoutInfo.viewportStartOffset ->
            animateScrollBy((info.offset - layoutInfo.viewportStartOffset - 12).toFloat())
    }
}

private suspend fun LazyGridState.ensureVisible(index: Int) {
    val info = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    when {
        info == null -> animateScrollToItem(index)
        info.offset.y + info.size.height > layoutInfo.viewportEndOffset ->
            animateScrollBy((info.offset.y + info.size.height - layoutInfo.viewportEndOffset + 12).toFloat())
        info.offset.y < layoutInfo.viewportStartOffset ->
            animateScrollBy((info.offset.y - layoutInfo.viewportStartOffset - 12).toFloat())
    }
}

@Composable
private fun ScreenHeader(title: String, titleColor: Color) {
    Text(text = title, color = titleColor, fontSize = 30.sp, fontWeight = FontWeight.Light)
}

@Composable
private fun MonthArrow(symbol: String, focused: Boolean, isDarkMode: Boolean, titleColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .scale(if (focused) 1.12f else 1f)
            .clip(CircleShape)
            .background(if (focused) FocusCyan else if (isDarkMode) Color(0x22FFFFFF) else Color(0x15000000))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) FocusCyan else if (isDarkMode) Color(0x44FFFFFF) else Color(0x22000000),
                shape = CircleShape
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = symbol, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (focused) Color.Black else titleColor)
    }
}

// -----------------------------------------------------------------------------
// DRAWER 2 (UP ▲): FULL MONTH CLEAN CALENDAR (MONDAY TO SUNDAY)
// -----------------------------------------------------------------------------

@Composable
fun MonthCalendarScreen(
    events: List<CalendarEvent>,
    tasks: List<FamilyTask> = emptyList(),
    isDarkMode: Boolean,
    focusedDay: Int,
    monthOffset: Int = 0,
    onChangeMonth: (Int) -> Unit = {},
    onOpenCalendarChoice: (String) -> Unit = {}
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBg = if (isDarkMode) Color(0x14FFFFFF) else Color(0xD9FFFFFF)
    val cardBorder = if (isDarkMode) Color(0x22FFFFFF) else Color(0x18000000)

    val now = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(monthOffset) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(now.time).replaceFirstChar { it.uppercase() }
    }
    val daysInMonth = remember(monthOffset) { now.getActualMaximum(Calendar.DAY_OF_MONTH) }
    val todayNum = if (monthOffset == 0) Calendar.getInstance().get(Calendar.DAY_OF_MONTH) else -1
    val emptyLeadingDays = remember(monthOffset) { (now.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7 }
    val weekCount = (emptyLeadingDays + daysInMonth + 6) / 7
    val weekdayHeaders = remember {
        val locale = Locale.getDefault()
        DayOfWeek.values().map { it.getDisplayName(TextStyle.SHORT, locale).uppercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkMode) Color(0xDD0F172A) else Color(0xE3F8FAFC))
            .padding(ScreenPadding)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MonthArrow("◀", focusedDay == 0, isDarkMode, titleColor) { onChangeMonth(-1) }
                Text(
                    text = monthTitle,
                    color = titleColor,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.widthIn(min = 260.dp),
                    textAlign = TextAlign.Center
                )
                MonthArrow("▶", focusedDay == -1, isDarkMode, titleColor) { onChangeMonth(1) }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            weekdayHeaders.forEach { name ->
                Text(
                    text = name,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = subtextColor
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (week in 0 until weekCount) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 7) {
                        val day = week * 7 + col - emptyLeadingDays + 1
                        if (day < 1 || day > daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f))
                            continue
                        }
                        val dateStr = "%04d-%02d-%02d".format(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, day)
                        val dayEvents = events.orderedForDay(dateStr)
                        val dayTasks = tasks.dueOn(dateStr)
                        val isFocused = day == focusedDay
                        val isToday = day == todayNum
                        val dayTotal = dayEvents.size + dayTasks.size
                        val overflow = dayTotal > 4
                        val limit = if (overflow) 3 else dayTotal
                        val shownEvents = dayEvents.take(limit.coerceAtMost(dayEvents.size))
                        val shownTasks = dayTasks.take((limit - shownEvents.size).coerceAtLeast(0))

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isFocused) Color(0x3338BDF8)
                                    else if (isToday) (if (isDarkMode) Color(0x2238BDF8) else Color(0x1838BDF8))
                                    else cardBg
                                )
                                .border(
                                    width = if (isFocused) 2.5.dp else if (isToday) 1.5.dp else 1.dp,
                                    color = if (isFocused) FocusCyan else if (isToday) FocusCyan.copy(alpha = 0.6f) else cardBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onOpenCalendarChoice(dateStr) }
                                .padding(horizontal = 5.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$day",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isFocused || isToday) FocusCyan else titleColor,
                                modifier = Modifier.widthIn(min = 16.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                shownEvents.forEach { EventChip(it, isDarkMode, compact = true) }
                                shownTasks.forEach { TaskChip(it, isDarkMode) }
                                if (overflow) {
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.events_more,
                                            dayTotal - limit,
                                            dayTotal - limit
                                        ),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = subtextColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// DRAWER 3 (RIGHT ▶): FAMILY TO-DO & GROCERY LISTS (7-DAY FILTER)
// -----------------------------------------------------------------------------

@Composable
fun PgBadge(pg: String, modifier: Modifier = Modifier) {
    val clean = pg.lowercase().filter { it.isLetterOrDigit() }
    val (bgColor, textColor, borderColor) = when {
        clean in setOf("g", "tp", "a", "tvy", "tvg") -> Triple(Color(0x3310B981), Color(0xFF34D399), Color(0xFF10B981))
        clean in setOf("pg", "7", "plus7", "tvpg") -> Triple(Color(0x333B82F6), Color(0xFF60A5FA), Color(0xFF3B82F6))
        clean in setOf("pg13", "12", "plus12", "13") -> Triple(Color(0x33F59E0B), Color(0xFFFBBF24), Color(0xFFF59E0B))
        clean in setOf("tv14", "14", "16", "plus16") -> Triple(Color(0x33F97316), Color(0xFFFB923C), Color(0xFFF97316))
        clean in setOf("r", "18", "plus18", "tvma", "nc17") -> Triple(Color(0x33EF4444), Color(0xFFF87171), Color(0xFFEF4444))
        else -> Triple(Color(0x333B82F6), Color(0xFF60A5FA), Color(0xFF3B82F6))
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(1.dp, borderColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = pg.ifBlank { "PG" },
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
private fun ActionIconButton(
    icon: String,
    focused: Boolean,
    isDarkMode: Boolean,
    accentColor: Color = FocusCyan,
    activeColor: Color? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .scale(if (focused) 1.15f else 1f)
            .clip(CircleShape)
            .background(
                if (focused) accentColor
                else activeColor?.copy(alpha = 0.25f) ?: if (isDarkMode) Color(0x33FFFFFF) else Color(0x18000000)
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) accentColor else activeColor ?: if (isDarkMode) Color(0x44FFFFFF) else Color(0x22000000),
                shape = CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = icon,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (focused) Color.Black else activeColor ?: if (isDarkMode) Color.White else Color(0xFF0F172A)
        )
    }
}

@Composable
private fun HeaderActionBtn(
    icon: String,
    text: String,
    focused: Boolean,
    isDarkMode: Boolean,
    titleColor: Color,
    cardBorder: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .scale(if (focused) 1.06f else 1f)
            .clip(RoundedCornerShape(50.dp))
            .background(if (focused) FocusCyan else if (isDarkMode) Color(0x33FFFFFF) else Color(0x18000000))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) FocusCyan else cardBorder,
                shape = RoundedCornerShape(50.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = icon, fontSize = 13.sp)
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (focused) Color.Black else titleColor
        )
    }
}

private data class ListRowData(
    val id: String,
    val text: String,
    val completed: Boolean,
    val trailing: String,
    val trailingColor: Color,
    val posterUrl: String? = null,
    val detail: String = "",
    val pg: String? = null,
    val dueLabel: String? = null,
    val overdue: Boolean = false
)

@Composable
private fun HeaderChip(
    label: String,
    focused: Boolean,
    isDarkMode: Boolean,
    titleColor: Color,
    cardBorder: Color,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val amber = Color(0xFFFBBF24)
    Row(
        modifier = Modifier
            .scale(if (focused) 1.08f else 1f)
            .clip(RoundedCornerShape(50.dp))
            .background(
                if (focused) FocusCyan
                else if (active) Color(0x33FBBF24)
                else (if (isDarkMode) Color(0x33FFFFFF) else Color(0x18000000))
            )
            .border(
                width = if (focused || active) 2.dp else 1.dp,
                color = if (focused) FocusCyan else if (active) amber else cardBorder,
                shape = RoundedCornerShape(50.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (focused) Color.Black else titleColor
        )
    }
}

@Composable
private fun ListCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    rows: List<ListRowData>,
    columnFocused: Boolean,
    focusedIndex: Int,
    focusedActionIndex: Int,
    hasDice: Boolean = false,
    isDarkMode: Boolean,
    onDice: () -> Unit = {},
    onType: () -> Unit,
    onDictate: () -> Unit,
    onRowAction: (Int, Int) -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBg = if (isDarkMode) Color(0x14FFFFFF) else Color(0xD9FFFFFF)
    val cardBorder = if (isDarkMode) Color(0x22FFFFFF) else Color(0x18000000)
    val listState = rememberLazyListState()

    LaunchedEffect(focusedIndex, columnFocused, rows.size) {
        if (columnFocused && focusedIndex >= 0) listState.ensureVisible(focusedIndex)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(
                width = if (columnFocused) 2.dp else 1.dp,
                color = if (columnFocused) FocusCyan.copy(alpha = 0.5f) else cardBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = titleColor)
                Text(text = subtitle, fontSize = 12.sp, color = subtextColor)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (hasDice) {
                    HeaderActionBtn(
                        icon = "🎲",
                        text = stringResource(R.string.list_choose),
                        focused = columnFocused && focusedIndex == -3,
                        isDarkMode = isDarkMode,
                        titleColor = titleColor,
                        cardBorder = cardBorder,
                        onClick = onDice
                    )
                }
                HeaderActionBtn(
                    icon = "+",
                    text = stringResource(R.string.list_add),
                    focused = columnFocused && focusedIndex == -2,
                    isDarkMode = isDarkMode,
                    titleColor = titleColor,
                    cardBorder = cardBorder,
                    onClick = onType
                )
                HeaderActionBtn(
                    icon = "🎤",
                    text = stringResource(R.string.list_dictate),
                    focused = columnFocused && focusedIndex == -1,
                    isDarkMode = isDarkMode,
                    titleColor = titleColor,
                    cardBorder = cardBorder,
                    onClick = onDictate
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            itemsIndexed(rows) { index, row ->
                val isItemFocused = columnFocused && index == focusedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(if (isItemFocused) 1.02f else 1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isItemFocused) Color(0x3338BDF8) else if (isDarkMode) Color(0x18FFFFFF) else Color(0xE8FFFFFF))
                        .border(
                            width = if (isItemFocused) 2.dp else 1.dp,
                            color = if (isItemFocused) FocusCyan else cardBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(if (row.posterUrl != null) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (row.posterUrl != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 64.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isDarkMode) Color(0x33FFFFFF) else Color(0x14000000)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (row.posterUrl.isNotEmpty()) {
                                AsyncImage(
                                    model = row.posterUrl,
                                    contentDescription = row.text,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(text = "🎞", fontSize = 20.sp)
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (row.posterUrl == null) {
                                Text(
                                    text = if (row.completed) "☑" else "○",
                                    fontSize = 16.sp,
                                    color = if (row.completed) subtextColor else FocusCyan
                                )
                            }
                            Text(
                                text = row.text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (row.completed) subtextColor else titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (row.pg != null) {
                                PgBadge(pg = row.pg)
                            }
                            if (row.dueLabel != null) {
                                val dueColor = if (row.overdue) Color(0xFFF87171) else Color(0xFFF59E0B)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(dueColor.copy(alpha = 0.22f))
                                        .border(1.dp, dueColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = row.dueLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = dueColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (row.detail.isNotEmpty()) {
                            Text(text = row.detail, fontSize = 12.sp, color = subtextColor, maxLines = 1)
                        }
                    }

                    if (isItemFocused) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (row.posterUrl != null) {
                                ActionIconButton(
                                    icon = "▶",
                                    focused = focusedActionIndex == 0,
                                    isDarkMode = isDarkMode,
                                    onClick = { onRowAction(index, 0) }
                                )
                                ActionIconButton(
                                    icon = if (row.completed) "✓" else "👁",
                                    focused = focusedActionIndex == 1,
                                    isDarkMode = isDarkMode,
                                    activeColor = if (row.completed) Color(0xFF10B981) else null,
                                    onClick = { onRowAction(index, 1) }
                                )
                                ActionIconButton(
                                    icon = "✎",
                                    focused = focusedActionIndex == 2,
                                    isDarkMode = isDarkMode,
                                    onClick = { onRowAction(index, 2) }
                                )
                                ActionIconButton(
                                    icon = "✕",
                                    focused = focusedActionIndex == 3,
                                    isDarkMode = isDarkMode,
                                    accentColor = Color(0xFFEF4444),
                                    onClick = { onRowAction(index, 3) }
                                )
                            } else {
                                ActionIconButton(
                                    icon = if (row.completed) "✓" else "○",
                                    focused = focusedActionIndex == 0,
                                    isDarkMode = isDarkMode,
                                    activeColor = if (row.completed) Color(0xFF10B981) else null,
                                    onClick = { onRowAction(index, 0) }
                                )
                                ActionIconButton(
                                    icon = "✎",
                                    focused = focusedActionIndex == 1,
                                    isDarkMode = isDarkMode,
                                    onClick = { onRowAction(index, 1) }
                                )
                                ActionIconButton(
                                    icon = "✕",
                                    focused = focusedActionIndex == 2,
                                    isDarkMode = isDarkMode,
                                    accentColor = Color(0xFFEF4444),
                                    onClick = { onRowAction(index, 2) }
                                )
                            }
                        }
                    } else {
                        if (row.trailing.isNotBlank()) {
                            Text(
                                text = row.trailing,
                                fontSize = 12.sp,
                                color = row.trailingColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FamilyListsScreen(
    todos: List<FamilyTask>,
    groceries: List<GroceryItem>,
    isDarkMode: Boolean,
    focusedColumn: Int,
    focusedTaskIndex: Int,
    focusedGroceryIndex: Int,
    focusedActionIndex: Int = 0,
    onActionTask: (Int, Int) -> Unit = { _, _ -> },
    onActionGrocery: (Int, Int) -> Unit = { _, _ -> },
    onStartVoiceTask: () -> Unit = {},
    onStartVoiceGrocery: () -> Unit = {},
    onStartTextTask: () -> Unit = {},
    onStartTextGrocery: () -> Unit = {}
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val groceryColor = if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669)

    val visibleTodos = todos.visibleTasks()
    val visibleGroceries = groceries.visibleGroceries()
    val today = LocalDate.now().toString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkMode) Color(0xDD0F172A) else Color(0xE3F8FAFC))
            .padding(ScreenPadding)
    ) {
        ScreenHeader(stringResource(R.string.lists_title), titleColor)

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            ListCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                title = stringResource(R.string.lists_tasks_title),
                subtitle = pluralStringResource(R.plurals.tasks_pending, visibleTodos.count { !it.completed }, visibleTodos.count { !it.completed }),
                rows = visibleTodos.map {
                    ListRowData(
                        it.id, it.text, it.completed, it.assignee, subtextColor,
                        dueLabel = it.dueDate?.let { d -> formatDueDate(d) },
                        overdue = it.isOverdue(today)
                    )
                },
                columnFocused = focusedColumn == 0,
                focusedIndex = focusedTaskIndex,
                focusedActionIndex = focusedActionIndex,
                hasDice = false,
                isDarkMode = isDarkMode,
                onType = onStartTextTask,
                onDictate = onStartVoiceTask,
                onRowAction = onActionTask
            )
            ListCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                title = stringResource(R.string.lists_grocery_title),
                subtitle = pluralStringResource(R.plurals.grocery_items, visibleGroceries.count { !it.completed }, visibleGroceries.count { !it.completed }),
                rows = visibleGroceries.map { ListRowData(it.id, it.text, it.completed, it.category, groceryColor) },
                columnFocused = focusedColumn == 1,
                focusedIndex = focusedGroceryIndex,
                focusedActionIndex = focusedActionIndex,
                hasDice = false,
                isDarkMode = isDarkMode,
                onType = onStartTextGrocery,
                onDictate = onStartVoiceGrocery,
                onRowAction = onActionGrocery
            )
        }
    }
}

// -----------------------------------------------------------------------------
// DRAWER 4 (DOWN ▼): ALL APPLICATIONS DRAWER (BUILT-IN ICONS)
// -----------------------------------------------------------------------------

@Composable
fun AllAppsDrawerScreen(
    apps: List<InstalledApp>,
    isDarkMode: Boolean,
    focusedAppIndex: Int,
    favoritePackages: List<String>,
    editMode: Boolean,
    message: String?,
    onToggleEditMode: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onLaunch: (String) -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBg = if (isDarkMode) Color(0x14FFFFFF) else Color(0xD9FFFFFF)
    val cardBorder = if (isDarkMode) Color(0x22FFFFFF) else Color(0x18000000)
    val starColor = Color(0xFFFBBF24)
    val gridState = rememberLazyGridState()

    LaunchedEffect(focusedAppIndex) {
        if (focusedAppIndex in apps.indices) gridState.ensureVisible(focusedAppIndex)
        else if (focusedAppIndex < 0) gridState.scrollToItem(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkMode) Color(0xDD0F172A) else Color(0xE3F8FAFC))
            .padding(ScreenPadding)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(R.string.apps_title), color = titleColor, fontSize = 30.sp, fontWeight = FontWeight.Light)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                HeaderChip(stringResource(R.string.apps_settings), focusedAppIndex == -2, isDarkMode, titleColor, cardBorder, onClick = onOpenSettings)
                HeaderChip(
                    label = if (editMode) stringResource(R.string.common_done) else stringResource(R.string.common_edit),
                    focused = focusedAppIndex == -1,
                    isDarkMode = isDarkMode,
                    titleColor = titleColor,
                    cardBorder = cardBorder,
                    active = editMode,
                    onClick = onToggleEditMode
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = message
                ?: if (editMode) stringResource(R.string.apps_edit_hint, favoritePackages.size) else " ",
            color = if (message != null) starColor else subtextColor,
            fontSize = 13.sp,
            fontWeight = if (message != null) FontWeight.Bold else FontWeight.Normal
        )

        Spacer(modifier = Modifier.height(4.dp))

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(4),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
        ) {
            itemsIndexed(apps) { index, app ->
                val isFocused = index == focusedAppIndex
                val isFavorite = app.packageName in favoritePackages
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(if (isFocused) 1.04f else 1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isFocused) Color(0x3338BDF8) else cardBg)
                        .border(
                            width = if (isFocused) 2.5.dp else if (editMode && isFavorite) 1.5.dp else 1.dp,
                            color = if (isFocused) FocusCyan else if (editMode && isFavorite) starColor else cardBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { if (editMode) onToggleFavorite(app.packageName) else onLaunch(app.packageName) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (app.iconBitmap != null) Color.Transparent else Color(app.color)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (app.iconBitmap != null) {
                            Image(
                                bitmap = app.iconBitmap.asImageBitmap(),
                                contentDescription = app.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(text = app.iconEmoji, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = app.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (editMode) (if (isFavorite) stringResource(R.string.apps_remove_favorite) else stringResource(R.string.apps_add_favorite)) else app.packageName,
                            fontSize = 10.sp,
                            color = if (editMode) (if (isFavorite) starColor else subtextColor) else subtextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isFavorite) {
                        Text(text = "★", color = starColor, fontSize = 18.sp)
                    }
                }
            }
        }
    }
}


@Composable
fun WatchScreen(watch: WatchState, actions: WatchActions, isDarkMode: Boolean) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val whoColor = if (isDarkMode) Color(0xFFA5B4FC) else Color(0xFF4F46E5)

    fun rows(items: List<WatchItem>) = items.visibleWatch().map { item ->
        val detail = listOfNotNull(
            item.year?.toString(),
            item.rating?.let { "★ %.1f".format(Locale.US, it) }
        ).joinToString("  ·  ")
        ListRowData(
            id = item.id,
            text = item.title,
            completed = item.watched,
            trailing = item.who,
            trailingColor = whoColor,
            posterUrl = item.posterUrl,
            detail = detail,
            pg = item.pg
        )
    }

    val movies = watch.movies.visibleWatch()
    val shows = watch.shows.visibleWatch()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkMode) Color(0xDD0F172A) else Color(0xE3F8FAFC))
            .padding(ScreenPadding)
    ) {
        ScreenHeader(stringResource(R.string.watch_title), titleColor)
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            ListCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                title = stringResource(R.string.watch_movies_title),
                subtitle = pluralStringResource(R.plurals.watch_unwatched, movies.count { !it.watched }, movies.count { !it.watched }),
                rows = rows(watch.movies),
                columnFocused = watch.focusedColumn == 0,
                focusedIndex = watch.movieIndex,
                focusedActionIndex = watch.focusedActionIndex,
                hasDice = true,
                isDarkMode = isDarkMode,
                onDice = actions.onDiceMovie,
                onType = actions.onTypeMovie,
                onDictate = actions.onDictateMovie,
                onRowAction = actions.onActionMovie
            )
            ListCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                title = stringResource(R.string.watch_shows_title),
                subtitle = pluralStringResource(R.plurals.watch_unwatched, shows.count { !it.watched }, shows.count { !it.watched }),
                rows = rows(watch.shows),
                columnFocused = watch.focusedColumn == 1,
                focusedIndex = watch.showIndex,
                focusedActionIndex = watch.focusedActionIndex,
                hasDice = true,
                isDarkMode = isDarkMode,
                onDice = actions.onDiceShow,
                onType = actions.onTypeShow,
                onDictate = actions.onDictateShow,
                onRowAction = actions.onActionShow
            )
        }
    }
}

@Composable
fun DiceOverlay(
    ui: DiceOverlayUi,
    focusedIndex: Int,
    isDarkMode: Boolean,
    onWatch: () -> Unit,
    onReroll: () -> Unit,
    onDismiss: () -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        if (ui.isRolling) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                    .border(2.dp, FocusCyan, RoundedCornerShape(24.dp))
                    .padding(horizontal = 48.dp, vertical = 36.dp)
            ) {
                Text(text = "🎲", fontSize = 48.sp)
                Text(
                    text = stringResource(R.string.dice_rolling),
                    fontSize = 18.sp,
                    color = subtextColor
                )
                Text(
                    text = ui.candidateTitle,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = FocusCyan,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                    .border(2.dp, FocusCyan, RoundedCornerShape(24.dp))
                    .padding(28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dice_decided),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFBBF24)
                    )
                    PgBadge(pg = ui.winner.pg)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 110.dp, height = 160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDarkMode) Color(0x33FFFFFF) else Color(0x14000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ui.winner.posterUrl.isNotEmpty()) {
                            AsyncImage(
                                model = ui.winner.posterUrl,
                                contentDescription = ui.winner.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(text = if (ui.isShow) "📺" else "🎬", fontSize = 36.sp)
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = ui.winner.title,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (ui.winner.year != null) {
                                Text(text = ui.winner.year.toString(), fontSize = 14.sp, color = subtextColor)
                            }
                            if (ui.winner.rating != null) {
                                Text(
                                    text = "★ %.1f".format(Locale.US, ui.winner.rating),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFBBF24)
                                )
                            }
                            Text(
                                text = stringResource(R.string.dice_suggested_by, ui.winner.who.ifBlank { stringResource(R.string.dice_family) }),
                                fontSize = 13.sp,
                                color = subtextColor
                            )
                        }
                        if (ui.winner.overview.isNotBlank()) {
                            Text(
                                text = ui.winner.overview,
                                fontSize = 13.sp,
                                color = subtextColor,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 18.sp
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.dice_fallback),
                                fontSize = 13.sp,
                                color = subtextColor,
                                maxLines = 3,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.End)
                ) {
                    OverlayButton(
                        label = stringResource(R.string.dice_watch),
                        focused = focusedIndex == 0,
                        isDarkMode = isDarkMode,
                        onClick = onWatch
                    )
                    OverlayButton(
                        label = stringResource(R.string.dice_reroll),
                        focused = focusedIndex == 1,
                        isDarkMode = isDarkMode,
                        onClick = onReroll
                    )
                }
            }
        }
    }
}

@Composable
fun SearchOverlay(
    ui: SearchUi,
    selectedIndex: Int,
    isDarkMode: Boolean,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val results = ui.results
    val cells = (results?.size ?: 0) + 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(if (ui.isShow) R.string.search_show_title else R.string.search_movie_title, ui.query),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            when {
                results == null -> Text(text = stringResource(R.string.common_searching), fontSize = 15.sp, color = subtextColor)
                ui.failed -> Text(text = stringResource(R.string.search_failed), fontSize = 15.sp, color = subtextColor)
                results.isEmpty() -> Text(text = stringResource(R.string.search_empty), fontSize = 15.sp, color = subtextColor)
                else -> Text(text = stringResource(R.string.search_hint), fontSize = 13.sp, color = subtextColor)
            }
            if (results != null) {
                (0 until cells).chunked(5).forEach { rowCells ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        rowCells.forEach { i ->
                            val focused = i == selectedIndex
                            val result = results.getOrNull(i)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .scale(if (focused) 1.05f else 1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (focused) Color(0x3338BDF8) else if (isDarkMode) Color(0x18FFFFFF) else Color(0x0F000000))
                                    .border(
                                        width = if (focused) 2.5.dp else 1.dp,
                                        color = if (focused) FocusCyan else if (isDarkMode) Color(0x33FFFFFF) else Color(0x22000000),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onPick(i) }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 80.dp, height = 118.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isDarkMode) Color(0x33FFFFFF) else Color(0x14000000)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (result != null && result.posterUrl.isNotEmpty()) {
                                        AsyncImage(
                                            model = result.posterUrl,
                                            contentDescription = result.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(text = if (result == null) "＋" else "🎞", fontSize = 26.sp, color = titleColor)
                                    }
                                }
                                Text(
                                    text = result?.title ?: stringResource(R.string.search_title_only),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 14.sp
                                )
                                Text(
                                    text = if (result == null) stringResource(R.string.search_no_poster) else listOfNotNull(
                                        result.year?.toString(),
                                        result.rating?.let { "★ %.1f".format(Locale.US, it) }
                                    ).joinToString("  "),
                                    fontSize = 11.sp,
                                    color = subtextColor
                                )
                            }
                        }
                        repeat(5 - rowCells.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
fun ProvidersOverlay(
    ui: ProvidersUi,
    selectedIndex: Int,
    isDarkMode: Boolean,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cells = ui.providers.size + 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.providers_title, ui.title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            when {
                ui.loading -> Text(text = stringResource(R.string.providers_loading), fontSize = 15.sp, color = subtextColor)
                ui.failed -> Text(text = stringResource(R.string.providers_failed), fontSize = 15.sp, color = subtextColor)
                ui.providers.isEmpty() -> Text(text = stringResource(R.string.providers_empty), fontSize = 15.sp, color = subtextColor)
                else -> Text(text = stringResource(R.string.providers_hint), fontSize = 13.sp, color = subtextColor)
            }
            if (!ui.loading && !ui.failed && ui.providers.isNotEmpty()) {
                (0 until cells).chunked(4).forEach { rowCells ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        rowCells.forEach { i ->
                            val focused = i == selectedIndex
                            val provider = ui.providers.getOrNull(i)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .scale(if (focused) 1.05f else 1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (focused) Color(0x3338BDF8) else if (isDarkMode) Color(0x18FFFFFF) else Color(0x0F000000))
                                    .border(
                                        width = if (focused) 2.5.dp else 1.dp,
                                        color = if (focused) FocusCyan else if (isDarkMode) Color(0x33FFFFFF) else Color(0x22000000),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onPick(i) }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isDarkMode) Color(0x33FFFFFF) else Color(0x14000000)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val icon = provider?.iconBitmap
                                    when {
                                        icon != null -> Image(
                                            bitmap = icon.asImageBitmap(),
                                            contentDescription = provider?.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        provider != null && provider.logoUrl.isNotEmpty() -> AsyncImage(
                                            model = provider.logoUrl,
                                            contentDescription = provider.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        else -> Text(text = if (provider == null) "🔎" else provider.name.take(1), fontSize = 24.sp, color = titleColor)
                                    }
                                }
                                Text(
                                    text = provider?.name ?: stringResource(R.string.provider_web),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 14.sp
                                )
                                if (provider != null) {
                                    val installed = ui.installedNames.any { it.equals(provider.name, ignoreCase = true) }
                                    Text(
                                        text = if (installed) stringResource(R.string.provider_installed) else stringResource(ui.kindLabelRes(i)),
                                        fontSize = 11.sp,
                                        color = if (installed) FocusCyan else subtextColor
                                    )
                                }
                            }
                        }
                        repeat(4 - rowCells.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
fun CreditsOverlay(isDarkMode: Boolean, onDismiss: () -> Unit) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val credits = listOf(
        Triple("📺", "Watchmode", R.string.credits_watchmode),
        Triple("🎬", "TMDB", R.string.credits_tmdb),
        Triple("🌦️", "Open-Meteo", R.string.credits_openmeteo),
        Triple("🔗", "Notion", R.string.credits_notion)
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(13.dp),
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDarkMode) Color(0xFF1E293B) else Color.White)
                .border(1.5.dp, FocusCyan, RoundedCornerShape(24.dp))
                .padding(28.dp)
        ) {
            Text(text = stringResource(R.string.credits_title), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Text(text = stringResource(R.string.credits_intro), fontSize = 13.sp, color = subtextColor)
            credits.forEach { (emoji, name, descRes) ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = emoji, fontSize = 24.sp)
                    Column {
                        Text(text = name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = titleColor)
                        Text(text = stringResource(descRes), fontSize = 12.sp, color = subtextColor)
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.credits_legal),
                fontSize = 11.sp,
                color = subtextColor
            )
            Text(text = stringResource(R.string.credits_close_hint), fontSize = 11.sp, color = subtextColor)
        }
    }
}
