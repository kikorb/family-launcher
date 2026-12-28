package com.familyboard.tv

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognizerIntent
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.lifecycleScope
import com.familyboard.tv.data.*
import com.familyboard.tv.data.local.FamilyDatabase
import com.familyboard.tv.data.local.FamilyRepository
import com.familyboard.tv.ui.DiceOverlayUi
import com.familyboard.tv.ui.HomeScreen
import com.familyboard.tv.ui.ProvidersUi
import com.familyboard.tv.ui.SearchUi
import com.familyboard.tv.ui.WatchActions
import com.familyboard.tv.ui.WatchState
import com.familyboard.tv.ui.VoiceInputMode
import com.familyboard.tv.ui.onboarding.NotionOnboardingController
import com.familyboard.tv.ui.onboarding.NotionOnboardingOverlay
import com.familyboard.tv.ui.onboarding.OnboardingUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale

private const val MAX_FAVORITES = 5
private const val WALLPAPER_PAGE_SIZE = 12
private const val MAX_CUSTOM_WALLPAPERS = 15
private const val SYNC_THROTTLE_MS = 60_000L
private const val SYNC_SUCCESS_DELAY_MS = 10 * 60 * 1000L
private const val SYNC_FAILURE_DELAY_MS = 30 * 1000L
private const val IDLE_POLL_MS = 15_000L
private const val SLIDESHOW_INTERVAL_MS = 30_000L

class MainActivity : ComponentActivity() {

    private val defaultFavorites = listOf(
        "com.google.android.youtube.tv",
        "com.amazon.amazonvideo.livingroom",
        "com.disney.disneyplus",
        "com.netflix.ninja",
        "com.maxrave.simpmusic"
    )

    private val speechTargets = listOf(
        ComponentName("com.google.android.tts", "com.google.android.apps.speech.tts.googletts.service.GoogleTTSActivity"),
        ComponentName("com.google.android.katniss", "com.google.android.apps.tvsearch.voice.voiceinput.VoiceInputActivity"),
        null
    )

    private val activeSectionState = mutableStateOf(ActiveSection.CENTER)
    private val centerFocusState = mutableStateOf(CenterFocusArea.DOCK)
    private val dockIndexState = mutableIntStateOf(0)
    private val settingsIndexState = mutableIntStateOf(0)
    private val appsGridIndexState = mutableIntStateOf(0)
    private val monthDayIndexState = mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH))
    private val monthOffsetState = mutableIntStateOf(0)
    private val listColumnState = mutableIntStateOf(0)
    private val taskIndexState = mutableIntStateOf(0)
    private val groceryIndexState = mutableIntStateOf(0)
    private val listActionIndexState = mutableIntStateOf(0)

    private val isDarkModeState = mutableStateOf(true)
    private val wallpaperState = mutableStateOf(BUILT_IN_WALLPAPERS.first().assetPath)
    private val customWallpapersState = mutableStateListOf<WallpaperItem>()
    private val wallpapersEditModeState = mutableStateOf(false)
    private val wallpaperSearchState = mutableStateOf<WallpaperSearchUi?>(null)
    private val wallpaperSearchIndexState = mutableIntStateOf(0)
    private var wallpaperQuery = ""
    private val wallpaperPool = mutableListOf<WallpaperResult>()
    private var wallpaperOffset = 0
    private var wallhavenPage = 1
    private var wallhavenLastPage = 1
    private var wallpaperJob: kotlinx.coroutines.Job? = null
    private val wallpaperDir by lazy { File(filesDir, "wallpapers") }

    private val allWallpapers: List<WallpaperItem>
        get() = WallpaperCatalog.builtIns + customWallpapersState

    private val appsState = mutableStateOf<List<InstalledApp>>(emptyList())
    private var installedPackages: Set<String> = emptySet()

    private val eventsListState = mutableStateListOf<CalendarEvent>()
    private val todosListState = mutableStateListOf<FamilyTask>()
    private val groceriesListState = mutableStateListOf<GroceryItem>()

    private val voiceInputModeState = mutableStateOf<VoiceInputMode>(VoiceInputMode.None)
    private val voiceListeningState = mutableStateOf(false)
    private val entryFormState = mutableStateOf<EntryForm?>(null)
    private val optionsState = mutableStateOf(NotionOptions())
    private val staleDataState = mutableStateOf(false)
    private val changeBadgeState = mutableStateOf<ChangeBadge?>(null)
    private val seenTaskIds = mutableMapOf<String, Boolean>()
    private val seenGroceryIds = mutableMapOf<String, Boolean>()
    private var changeBadgeBaseline = false
    private val weatherState = mutableStateOf(WeatherInfo(21, R.string.weather_sunny, "☀️"))
    private val weatherCityState = mutableStateOf(WeatherCities.default)
    private val cityPickerOpenState = mutableStateOf(false)
    private val cityPickerIndexState = mutableIntStateOf(0)
    private val notionSettingsState = mutableStateOf<NotionSettingsUi?>(null)
    private val syncingState = mutableStateOf(false)
    private var syncJob: kotlinx.coroutines.Job? = null
    private var lastSyncAt = 0L
    private var lastSyncSucceeded = false
    private val moviesListState = mutableStateListOf<WatchItem>()
    private val showsListState = mutableStateListOf<WatchItem>()
    private val watchColumnState = mutableIntStateOf(0)
    private val movieIndexState = mutableIntStateOf(0)
    private val showIndexState = mutableIntStateOf(0)
    private val watchActionIndexState = mutableIntStateOf(0)
    private val diceOverlayState = mutableStateOf<DiceOverlayUi?>(null)
    private val diceIndexState = mutableIntStateOf(0)
    private var diceJob: kotlinx.coroutines.Job? = null
    private val searchUiState = mutableStateOf<SearchUi?>(null)
    private val searchIndexState = mutableIntStateOf(0)
    private var searchRequest: SearchRequest? = null
    private var searchJob: kotlinx.coroutines.Job? = null
    private val providersUiState = mutableStateOf<ProvidersUi?>(null)
    private val providersIndexState = mutableIntStateOf(0)
    private var providersJob: kotlinx.coroutines.Job? = null
    private val creditsOpenState = mutableStateOf(false)

    private val screensaverVisibleState = mutableStateOf(false)
    private val screensaverIndexState = mutableIntStateOf(0)
    private var lastInteractionAt = SystemClock.elapsedRealtime()

    private data class SearchRequest(val isShow: Boolean, val query: String, val who: String, val editId: String?)
    private val calendarChoiceDateState = mutableStateOf<String?>(null)
    private val calendarChoiceIndexState = mutableIntStateOf(0)
    private val calendarChoiceActionIndexState = mutableIntStateOf(0)

    private lateinit var speechLauncher: ActivityResultLauncher<Intent>

    private val prefs by lazy { getSharedPreferences("family_board", Context.MODE_PRIVATE) }

    private val notion = NotionClient()
    private lateinit var repository: FamilyRepository

    private fun notionToken(): String =
        prefs.getString("notion_token", null)?.trim().orEmpty()

    private val onboardingController: NotionOnboardingController by lazy {
        NotionOnboardingController(
            api = notion,
            prefs = prefs,
            scope = lifecycleScope,
            kindNames = DatabaseKind.entries.associateWith { kind ->
                getString(
                    when (kind) {
                        DatabaseKind.CALENDAR -> R.string.onboarding_kind_calendar
                        DatabaseKind.TODOS -> R.string.onboarding_kind_todos
                        DatabaseKind.SHOPPING -> R.string.onboarding_kind_shopping
                        DatabaseKind.MOVIES -> R.string.onboarding_kind_movies
                        DatabaseKind.SHOWS -> R.string.onboarding_kind_shows
                    }
                )
            },
            onCompleted = { selections ->
                notion.dbIds = selections
                changeBadgeBaseline = false
                syncJob?.cancel()
                onboardingVisibleState.value = false
                syncNow(force = true)
            }
        )
    }
    private val onboardingState = mutableStateOf<OnboardingUiState?>(null)
    private val onboardingVisibleState = mutableStateOf(false)

    private val favoritePackagesState = mutableStateOf<List<String>>(emptyList())
    private val appsEditModeState = mutableStateOf(false)
    private val favoritesMessageState = mutableStateOf<String?>(null)
    private var favoritesMessageJob: kotlinx.coroutines.Job? = null

    private val favorites: List<InstalledApp>
        get() = favoritePackagesState.value.mapNotNull { pkg -> appsState.value.firstOrNull { it.packageName == pkg } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WallpaperCatalog.load(assets.list("")?.toSet().orEmpty())
        loadCustomWallpapers()
        wallpaperState.value = WallpaperCatalog.builtIns.first().assetPath

        isDarkModeState.value = prefs.getBoolean("dark", true)
        weatherCityState.value = WeatherCities.resolve(prefs.getString("weather_city", null))
        notion.dbIds = NotionDbIds.fromPrefs(prefs, fallback = null)
        val onboarded = onboardingController.isConfigured
        onboardingVisibleState.value = !onboarded
        if (!onboarded) onboardingState.value = onboardingController.state.value
        repository = FamilyRepository(FamilyDatabase.instance(this), notion, ::notionToken)
        val savedWallpaper = prefs.getString("wallpaper", null)?.replace("wallpaper_fedora43.png", "wallpaper_fedora43.jpg")
        if (savedWallpaper != null && allWallpapers.any { it.assetPath == savedWallpaper }) {
            wallpaperState.value = savedWallpaper
        }

        optionsState.value = NotionOptions(
            who = loadOptions("opt_who"),
            groceryTypes = loadOptions("opt_grocery_types"),
            eventTypes = loadOptions("opt_event_types"),
            watchWho = loadOptions("opt_watch_who")
        )

        val savedFavorites = prefs.getString("favorites", null)
        favoritePackagesState.value =
            if (savedFavorites == null) defaultFavorites
            else savedFavorites.split(",").filter { it.isNotBlank() }.take(MAX_FAVORITES)

        speechLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val mode = voiceInputModeState.value
            voiceListeningState.value = false
            voiceInputModeState.value = VoiceInputMode.None
            if (result.resultCode == RESULT_OK) {
                val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
                if (!text.isNullOrBlank()) addEntry(mode, text)
            }
        }

        refreshInstalledApps()

        setContent {
            LaunchedEffect(Unit) {
                onboardingController.state.collect { state ->
                    onboardingState.value = state
                }
            }

            LaunchedEffect(Unit) {
                restoreChangeBadge()
                launch { repository.tasks().collect { todosListState.setAll(it) } }
                launch { repository.groceries().collect { groceriesListState.setAll(it) } }
                launch { repository.events().collect { eventsListState.setAll(it) } }
                launch { repository.watch(false).collect { moviesListState.setAll(it) } }
                launch { repository.watch(true).collect { showsListState.setAll(it) } }
                if (repository.hasData()) staleDataState.value = true
                if (!onboardingVisibleState.value) syncNow(force = true)
                while (true) {
                    syncJob?.join()
                    delay(if (lastSyncSucceeded) SYNC_SUCCESS_DELAY_MS else SYNC_FAILURE_DELAY_MS)
                    if (!onboardingVisibleState.value) syncNow(force = true)
                }
            }

            LaunchedEffect(Unit) {
                while (true) {
                    delay(IDLE_POLL_MS)
                    if (screensaverVisibleState.value) continue
                    if (ScreensaverIdle.shouldActivate(
                            idleMs = SystemClock.elapsedRealtime() - lastInteractionAt,
                            blocked = screensaverBlocked()
                        )
                    ) {
                        val preferred = allWallpapers.indexOfFirst { it.assetPath == wallpaperState.value }
                        screensaverIndexState.intValue = WallpaperRotation.startIndexFor(allWallpapers.size, preferred)
                        screensaverVisibleState.value = true
                    }
                }
            }

            LaunchedEffect(screensaverVisibleState.value) {
                if (!screensaverVisibleState.value) return@LaunchedEffect
                while (true) {
                    delay(SLIDESHOW_INTERVAL_MS)
                    if (!screensaverVisibleState.value) break
                    screensaverIndexState.intValue =
                        WallpaperRotation.nextIndex(allWallpapers.size, screensaverIndexState.intValue)
                }
            }

            val onboarding = if (onboardingVisibleState.value) onboardingState.value else null
            if (onboarding != null) {
                NotionOnboardingOverlay(
                    state = onboarding,
                    isDarkMode = isDarkModeState.value,
                    onSetToken = { onboardingController.setToken(it) },
                    onConnect = { onboardingController.connect() },
                    onRetry = { onboardingController.retry() },
                    onSelect = { kind, id -> onboardingController.select(kind, id) },
                    onSelectPage = { onboardingController.selectPage(it) },
                    onFinish = { onboardingController.finish() }
                )
            } else {
                HomeScreen(
                    installedApps = appsState.value,
                    dockApps = favorites,
                    favoritePackages = favoritePackagesState.value,
                    appsEditMode = appsEditModeState.value,
                    favoritesMessage = favoritesMessageState.value,
                    onToggleAppsEditMode = { toggleAppsEditMode() },
                    onToggleFavorite = { toggleFavorite(it) },
                    events = eventsListState,
                    todos = todosListState,
                    groceries = groceriesListState,
                    changeBadge = changeBadgeState.value,
                    onDismissChangeBadge = { dismissChangeBadge() },
                    weather = weatherState.value,
                    weatherCity = weatherCityState.value.name,
                    cityPickerOpen = cityPickerOpenState.value,
                    cityPickerIndex = cityPickerIndexState.intValue,
                    onCityPick = { index -> WeatherCities.all.getOrNull(index)?.let { setWeatherCity(it) } },
                    onDismissCityPicker = { cityPickerOpenState.value = false },
                    onOpenCityPicker = { openCityPicker() },
                    staleData = staleDataState.value,
                    syncing = syncingState.value,
                    onSync = { syncNow(force = true) },
                    activeSection = activeSectionState.value,
                    onActiveSectionChange = {
                        appsEditModeState.value = false
                        monthOffsetState.intValue = 0
                        when (it) {
                            ActiveSection.CENTER -> {
                                activeSectionState.value = it
                                centerFocusState.value = CenterFocusArea.DOCK
                            }
                            ActiveSection.WATCH -> openWatch()
                            ActiveSection.LISTS -> openLists()
                            ActiveSection.SETTINGS -> {
                                wallpapersEditModeState.value = false
                                settingsIndexState.intValue = 0
                                activeSectionState.value = it
                            }
                            ActiveSection.APPS -> {
                                appsGridIndexState.intValue = 0
                                activeSectionState.value = it
                            }
                            else -> activeSectionState.value = it
                        }
                    },
                    centerFocus = centerFocusState.value,
                    onCenterFocusChange = { centerFocusState.value = it },
                    dockFocusedIndex = dockIndexState.intValue,
                    onDockIndexChange = { dockIndexState.intValue = it },
                    settingsFocusedIndex = settingsIndexState.intValue,
                    appsGridFocusedIndex = appsGridIndexState.intValue,
                    monthDayFocusedIndex = monthDayIndexState.intValue,
                    monthOffset = monthOffsetState.intValue,
                    onChangeMonth = { changeMonth(it, 1) },
                    listFocusedColumn = listColumnState.intValue,
                    taskFocusedIndex = taskIndexState.intValue,
                    groceryFocusedIndex = groceryIndexState.intValue,
                    isDarkMode = isDarkModeState.value,
                    onToggleDarkMode = { setDarkMode(!isDarkModeState.value) },
                    currentWallpaper = wallpaperState.value,
                    wallpapers = allWallpapers,
                    wallpapersEditMode = wallpapersEditModeState.value,
                    onWallpaperClick = { onWallpaperClicked(it) },
                    onToggleWallpapersEdit = { wallpapersEditModeState.value = !wallpapersEditModeState.value },
                    onSearchWallpapers = { entryFormState.value = EntryForm(EntryKind.WALLPAPER) },
                    onDictateWallpapers = { startVoice(VoiceInputMode.SearchWallpaper) },
                    wallpaperSearch = wallpaperSearchState.value,
                    wallpaperSearchIndex = wallpaperSearchIndexState.intValue,
                    onWallpaperPick = { pickWallpaperCell(it) },
                    onWallpaperDismiss = { closeWallpaperSearch() },
                    onLaunchApp = { pkg -> launchAppPackage(pkg) },
                    onToggleTask = { toggleTask(it) },
                    onToggleGrocery = { toggleGrocery(it) },
                    voiceInputMode = voiceInputModeState.value,
                    voiceListening = voiceListeningState.value,
                    onStartVoiceTask = { startVoice(VoiceInputMode.AddTask) },
                    onStartVoiceGrocery = { startVoice(VoiceInputMode.AddGrocery) },
                    onDismissVoice = {
                        voiceInputModeState.value = VoiceInputMode.None
                        voiceListeningState.value = false
                    },
                    onStartTextTask = { entryFormState.value = EntryForm(EntryKind.TASK) },
                    onStartTextGrocery = { entryFormState.value = EntryForm(EntryKind.GROCERY) },
                    listActionIndex = listActionIndexState.intValue,
                    onActionTask = { rowIndex, actionIndex -> executeTaskAction(rowIndex, actionIndex) },
                    onActionGrocery = { rowIndex, actionIndex -> executeGroceryAction(rowIndex, actionIndex) },
                    watch = WatchState(
                        movies = moviesListState,
                        shows = showsListState,
                        focusedColumn = watchColumnState.intValue,
                        movieIndex = movieIndexState.intValue,
                        showIndex = showIndexState.intValue,
                        focusedActionIndex = watchActionIndexState.intValue,
                        whoOptions = optionsState.value.watchWho
                    ),
                    watchActions = WatchActions(
                        onActionMovie = { rowIndex, actionIndex -> executeWatchAction(false, rowIndex, actionIndex) },
                        onActionShow = { rowIndex, actionIndex -> executeWatchAction(true, rowIndex, actionIndex) },
                        onDiceMovie = { rollDice(false) },
                        onDiceShow = { rollDice(true) },
                        onDictateMovie = { startVoice(VoiceInputMode.AddMovie) },
                        onDictateShow = { startVoice(VoiceInputMode.AddShow) },
                        onTypeMovie = { entryFormState.value = EntryForm(EntryKind.MOVIE) },
                        onTypeShow = { entryFormState.value = EntryForm(EntryKind.SHOW) }
                    ),
                    diceOverlay = diceOverlayState.value,
                    diceIndex = diceIndexState.intValue,
                    onDiceWatch = {
                        val winner = diceOverlayState.value?.winner
                        diceOverlayState.value = null
                        if (winner != null) openProviders(winner)
                    },
                    onDiceReroll = {
                        val isShow = diceOverlayState.value?.isShow ?: false
                        rollDice(isShow)
                    },
                    onDismissDice = { diceOverlayState.value = null },
                    search = searchUiState.value,
                    searchIndex = searchIndexState.intValue,
                    onSearchPick = { pickSearch(it) },
                    onSearchDismiss = { closeSearch() },
                    providers = providersUiState.value,
                    providersIndex = providersIndexState.intValue,
                    onProviderPick = { pickProvider(it) },
                    onProviderDismiss = { closeProviders() },
                    onOpenCalendarChoice = { openCalendarChoice(it) },
                    calendarChoiceDate = calendarChoiceDateState.value,
                    calendarChoiceIndex = calendarChoiceIndexState.intValue,
                    calendarChoiceActionIndex = calendarChoiceActionIndexState.intValue,
                    calendarChoiceEvents = calendarChoiceEvents(),
                    calendarChoiceTasks = calendarChoiceTasks(),
                    onCalendarAction = { index, actionIndex -> executeCalendarChoice(index, actionIndex) },
                    onDismissCalendarChoice = { calendarChoiceDateState.value = null },
                    entryForm = entryFormState.value,
                    taskWhoOptions = optionsState.value.who,
                    groceryTypeOptions = optionsState.value.groceryTypes,
                    eventTypeOptions = optionsState.value.eventTypes,
                    onSubmitEntry = { text, option, repeat, time, due -> submitEntry(text, option, repeat, time, due) },
                    onCancelEntry = { entryFormState.value = null },
                    notionSettings = notionSettingsState.value,
                    onOpenNotionSettings = { openNotionSettings() },
                    onSubmitNotionSettings = { ids, token -> saveNotionSettings(ids, token) },
                    onCancelNotionSettings = { notionSettingsState.value = null },
                    creditsOpen = creditsOpenState.value,
                    onOpenCredits = { creditsOpenState.value = true },
                    onDismissCredits = { creditsOpenState.value = false },
                    screensaverActive = screensaverVisibleState.value,
                    screensaverWallpapers = allWallpapers,
                    screensaverIndex = screensaverIndexState.intValue
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lastInteractionAt = SystemClock.elapsedRealtime()
        screensaverVisibleState.value = false
        refreshInstalledApps()
        syncNow()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        resetToHome()
    }

    private fun toggleAppsEditMode() {
        appsEditModeState.value = !appsEditModeState.value
        showFavoritesMessage(null)
    }

    private fun showFavoritesMessage(message: String?) {
        favoritesMessageJob?.cancel()
        favoritesMessageState.value = message
        if (message != null) {
            favoritesMessageJob = lifecycleScope.launch {
                delay(3000)
                favoritesMessageState.value = null
            }
        }
    }

    private fun toggleFavorite(packageName: String) {
        val current = favoritePackagesState.value
        val updated = when {
            packageName in current -> current - packageName
            current.size >= MAX_FAVORITES -> {
                showFavoritesMessage(getString(R.string.favorites_full, MAX_FAVORITES))
                return
            }
            else -> current + packageName
        }
        favoritePackagesState.value = updated
        prefs.edit().putString("favorites", updated.joinToString(",")).apply()
        showFavoritesMessage(null)
        val dockSize = favorites.size
        if (dockIndexState.intValue >= dockSize) dockIndexState.intValue = (dockSize - 1).coerceAtLeast(0)
    }

    private fun resetToHome() {
        closeSearch()
        closeWallpaperSearch()
        diceOverlayState.value = null
        wallpapersEditModeState.value = false
        monthOffsetState.intValue = 0
        appsEditModeState.value = false
        entryFormState.value = null
        calendarChoiceDateState.value = null
        voiceInputModeState.value = VoiceInputMode.None
        voiceListeningState.value = false
        activeSectionState.value = ActiveSection.CENTER
        centerFocusState.value = CenterFocusArea.DOCK
        dockIndexState.intValue = 0
    }

    private fun setDarkMode(dark: Boolean) {
        isDarkModeState.value = dark
        prefs.edit().putBoolean("dark", dark).apply()
    }

    private fun setWallpaper(path: String) {
        wallpaperState.value = path
        prefs.edit().putString("wallpaper", path).apply()
    }

    private fun startVoice(mode: VoiceInputMode) {
        voiceInputModeState.value = mode
        val prompt = when (mode) {
            is VoiceInputMode.AddTask -> getString(R.string.voice_recognizer_task)
            is VoiceInputMode.AddGrocery -> getString(R.string.voice_recognizer_grocery)
            is VoiceInputMode.AddMovie -> getString(R.string.voice_prompt_movie)
            is VoiceInputMode.AddShow -> getString(R.string.voice_prompt_show)
            is VoiceInputMode.SearchWallpaper -> getString(R.string.voice_prompt_wallpaper)
            is VoiceInputMode.AddCalendarEvent -> getString(R.string.voice_recognizer_event)
            else -> return
        }
        launchSpeechRecognizer(prompt)
    }

    private fun launchSpeechRecognizer(prompt: String) {
        voiceListeningState.value = true
        val language = Locale.getDefault().toLanguageTag().ifBlank { "es-ES" }
        val base = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        for (target in speechTargets) {
            try {
                speechLauncher.launch(Intent(base).apply { if (target != null) component = target })
                return
            } catch (e: Exception) {
            }
        }
        voiceListeningState.value = false
        voiceInputModeState.value = VoiceInputMode.None
    }

    private fun calendarChoiceEvents(): List<CalendarEvent> {
        val date = calendarChoiceDateState.value ?: return emptyList()
        return eventsListState.orderedForDay(date)
    }

    private fun calendarChoiceTasks(): List<FamilyTask> {
        val date = calendarChoiceDateState.value ?: return emptyList()
        return todosListState.dueOn(date)
    }

    private fun openCalendarChoice(dateStr: String) {
        val hasEvents = eventsListState.any { it.occursOn(dateStr) }
        calendarChoiceIndexState.intValue = if (hasEvents) 0 else -2
        calendarChoiceActionIndexState.intValue = 0
        calendarChoiceDateState.value = dateStr
    }

    private fun executeCalendarChoice(index: Int, actionIndex: Int) {
        val date = calendarChoiceDateState.value ?: return
        when {
            index == -2 -> {
                calendarChoiceDateState.value = null
                startVoice(VoiceInputMode.AddCalendarEvent(date))
            }
            index == -1 -> {
                calendarChoiceDateState.value = null
                entryFormState.value = EntryForm(EntryKind.EVENT, dateStr = date)
            }
            else -> {
                val event = calendarChoiceEvents().getOrNull(index) ?: return
                when (actionIndex) {
                    0 -> {
                        calendarChoiceDateState.value = null
                        entryFormState.value = EntryForm(
                            EntryKind.EVENT, event.id, event.title, event.type, date, event.repeatsYearly, event.time
                        )
                    }
                    1 -> deleteCalendarEvent(event)
                }
            }
        }
    }

    private fun deleteCalendarEvent(event: CalendarEvent) {
        eventsListState.removeAll { it.id == event.id }
        lifecycleScope.launch { repository.deleteEvent(event.id) }
        val remaining = calendarChoiceEvents().size
        if (calendarChoiceIndexState.intValue > remaining - 1) {
            calendarChoiceIndexState.intValue = (remaining - 1).coerceAtLeast(-1)
        }
        calendarChoiceActionIndexState.intValue = 0
    }

    private fun editTask(visibleIndex: Int) {
        val item = todosListState.visibleTasks().getOrNull(visibleIndex) ?: return
        entryFormState.value = EntryForm(
            EntryKind.TASK, item.id, item.text, item.assignee,
            initialDueDate = item.dueDate
        )
    }

    private fun editGrocery(visibleIndex: Int) {
        val item = groceriesListState.visibleGroceries().getOrNull(visibleIndex) ?: return
        entryFormState.value = EntryForm(EntryKind.GROCERY, item.id, item.text, item.category)
    }

    private fun submitEntry(text: String, option: String, repeat: Boolean, time: String?, dueDate: String?) {
        val form = entryFormState.value ?: return
        entryFormState.value = null
        val eventTime = normalizeEventTime(time)
        val due = normalizeDueDate(dueDate)
        if (form.editId == null) {
            val mode = when (form.kind) {
                EntryKind.TASK -> VoiceInputMode.AddTask
                EntryKind.GROCERY -> VoiceInputMode.AddGrocery
                EntryKind.EVENT -> VoiceInputMode.AddCalendarEvent(form.dateStr ?: return)
                EntryKind.MOVIE -> VoiceInputMode.AddMovie
                EntryKind.SHOW -> VoiceInputMode.AddShow
                EntryKind.WALLPAPER -> VoiceInputMode.SearchWallpaper
            }
            addEntry(mode, text, option, repeat, eventTime, due)
            return
        }
        when (form.kind) {
            EntryKind.WALLPAPER -> Unit
            EntryKind.MOVIE, EntryKind.SHOW -> {
                val isShow = form.kind == EntryKind.SHOW
                if (text.trim() != form.initialText.trim()) {
                    openSearch(isShow, text, option, form.editId)
                } else {
                    lifecycleScope.launch { repository.updateWatchWho(form.editId, option) }
                }
            }
            EntryKind.TASK -> {
                lifecycleScope.launch { repository.updateTask(form.editId, text, option, due) }
            }
            EntryKind.GROCERY -> {
                lifecycleScope.launch { repository.updateGrocery(form.editId, text, option) }
            }
            EntryKind.EVENT -> {
                lifecycleScope.launch { repository.updateEvent(form.editId, text, eventTime, option, repeat) }
            }
        }
    }

    private fun loadOptions(key: String): List<String> =
        prefs.getString(key, "")?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()

    private fun saveOptions(options: NotionOptions) {
        prefs.edit()
            .putString("opt_who", options.who.joinToString("\n"))
            .putString("opt_grocery_types", options.groceryTypes.joinToString("\n"))
            .putString("opt_event_types", options.eventTypes.joinToString("\n"))
            .putString("opt_watch_who", options.watchWho.joinToString("\n"))
            .apply()
    }

    private fun addEntry(mode: VoiceInputMode, text: String, option: String = "", repeat: Boolean = false, time: String? = null, dueDate: String? = null) {
        when (mode) {
            is VoiceInputMode.AddTask -> {
                taskIndexState.intValue = 0
                lifecycleScope.launch { repository.addTask(text, option, dueDate) }
            }
            is VoiceInputMode.AddGrocery -> {
                groceryIndexState.intValue = 0
                lifecycleScope.launch { repository.addGrocery(text, option) }
            }
            is VoiceInputMode.AddCalendarEvent -> {
                val parsed: Pair<String, String?> = if (time == null) splitSpokenEventTime(text) else (text.trim() to time)
                val title = parsed.first
                val eventTime = parsed.second
                lifecycleScope.launch { repository.addEvent(title, mode.dateStr, eventTime, option, repeat) }
            }
            is VoiceInputMode.AddMovie -> openSearch(false, text, option, null)
            is VoiceInputMode.AddShow -> openSearch(true, text, option, null)
            is VoiceInputMode.SearchWallpaper -> openWallpaperSearch(text)
            is VoiceInputMode.None -> Unit
        }
    }

    private fun openSearch(isShow: Boolean, query: String, who: String, editId: String?) {
        searchRequest = SearchRequest(isShow, query.trim(), who, editId)
        searchIndexState.intValue = 0
        searchUiState.value = SearchUi(isShow, query.trim(), null)
        searchJob?.cancel()
        searchJob = lifecycleScope.launch {
            val results = TmdbClient.search(query, isShow)
            searchUiState.value = SearchUi(isShow, query.trim(), results ?: emptyList(), failed = results == null)
        }
    }

    private fun loadCustomWallpapers() {
        customWallpapersState.clear()
        val raw = prefs.getString("custom_wallpapers", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val path = o.getString("path")
                if (File(path).exists()) {
                    customWallpapersState.add(WallpaperItem(o.getString("id"), o.getString("label"), "file://$path", R.string.wallpaper_my_wallpapers))
                }
            }
        }
    }

    private fun saveCustomWallpapers() {
        val arr = JSONArray()
        customWallpapersState.forEach {
            arr.put(JSONObject().put("id", it.id).put("label", it.name).put("path", it.assetPath.removePrefix("file://")))
        }
        prefs.edit().putString("custom_wallpapers", arr.toString()).apply()
    }

    private fun onWallpaperClicked(item: WallpaperItem) {
        if (wallpapersEditModeState.value) {
            if (item.isCustom()) deleteCustomWallpaper(item)
        } else {
            setWallpaper(item.assetPath)
        }
    }

    private fun deleteCustomWallpaper(item: WallpaperItem) {
        File(item.assetPath.removePrefix("file://")).delete()
        customWallpapersState.removeAll { it.id == item.id }
        saveCustomWallpapers()
        if (wallpaperState.value == item.assetPath) setWallpaper(WallpaperCatalog.builtIns.first().assetPath)
        val max = allWallpapers.size + 9
        if (settingsIndexState.intValue > max) settingsIndexState.intValue = max
    }

    private fun openWallpaperSearch(query: String) {
        wallpaperQuery = query.trim()
        wallpaperPool.clear()
        wallpaperOffset = 0
        wallhavenPage = 1
        wallhavenLastPage = 1
        wallpaperSearchIndexState.intValue = 0
        wallpaperSearchState.value = WallpaperSearchUi(wallpaperQuery, null)
        wallpaperJob?.cancel()
        wallpaperJob = lifecycleScope.launch {
            val batch = WallpaperClient.searchFirst(wallpaperQuery)
            wallpaperPool.addAll(batch.results)
            wallhavenLastPage = batch.lastPage
            refreshWallpaperUi(failed = batch.failed)
        }
    }

    private fun refreshWallpaperUi(message: String? = null, busy: String? = null, failed: Boolean = false) {
        val visible = wallpaperPool.drop(wallpaperOffset).take(WALLPAPER_PAGE_SIZE)
        wallpaperSearchState.value = WallpaperSearchUi(
            query = wallpaperQuery,
            results = visible,
            hasPrev = wallpaperOffset > 0,
            hasMore = wallpaperPool.size - wallpaperOffset > WALLPAPER_PAGE_SIZE || wallhavenPage < wallhavenLastPage,
            busy = busy,
            message = message,
            failed = failed && wallpaperPool.isEmpty()
        )
        val cells = visible.size + (if (wallpaperOffset > 0) 1 else 0) +
            (if (wallpaperPool.size - wallpaperOffset > WALLPAPER_PAGE_SIZE || wallhavenPage < wallhavenLastPage) 1 else 0)
        if (wallpaperSearchIndexState.intValue >= cells) wallpaperSearchIndexState.intValue = (cells - 1).coerceAtLeast(0)
    }

    private fun closeWallpaperSearch() {
        wallpaperJob?.cancel()
        wallpaperSearchState.value = null
        wallpaperPool.clear()
    }

    private fun pickWallpaperCell(index: Int) {
        val ui = wallpaperSearchState.value ?: return
        val visible = ui.results ?: return
        if (ui.busy != null) return
        if (index < visible.size) {
            downloadWallpaper(visible[index])
            return
        }
        var next = visible.size
        val prevIndex = if (ui.hasPrev) next++ else -1
        val moreIndex = if (ui.hasMore) next else -1
        when (index) {
            prevIndex -> {
                wallpaperOffset = (wallpaperOffset - WALLPAPER_PAGE_SIZE).coerceAtLeast(0)
                wallpaperSearchIndexState.intValue = 0
                refreshWallpaperUi()
            }
            moreIndex -> {
                wallpaperJob?.cancel()
                wallpaperJob = lifecycleScope.launch {
                    if (wallpaperPool.size - (wallpaperOffset + WALLPAPER_PAGE_SIZE) < WALLPAPER_PAGE_SIZE && wallhavenPage < wallhavenLastPage) {
                        refreshWallpaperUi(busy = getString(R.string.wallpaper_loading_more))
                        val batch = WallpaperClient.searchMore(wallpaperQuery, wallhavenPage + 1)
                        if (!batch.failed) {
                            wallhavenPage += 1
                            wallhavenLastPage = batch.lastPage
                            val known = wallpaperPool.map { it.id }.toSet()
                            wallpaperPool.addAll(batch.results.filter { it.id !in known })
                        }
                    }
                    if (wallpaperOffset + WALLPAPER_PAGE_SIZE < wallpaperPool.size) wallpaperOffset += WALLPAPER_PAGE_SIZE
                    wallpaperSearchIndexState.intValue = 0
                    refreshWallpaperUi()
                }
            }
        }
    }

    private fun downloadWallpaper(result: WallpaperResult) {
        wallpaperJob?.cancel()
        wallpaperJob = lifecycleScope.launch {
            refreshWallpaperUi(busy = getString(R.string.wallpaper_downloading))
            val file = WallpaperClient.download(result, wallpaperDir)
            if (file == null) {
                refreshWallpaperUi(message = getString(R.string.wallpaper_download_failed))
                return@launch
            }
            val path = "file://${file.path}"
            if (customWallpapersState.none { it.assetPath == path }) {
                customWallpapersState.add(0, WallpaperItem("${result.source}_${result.id}", result.label, path, R.string.wallpaper_my_wallpapers))
            }
            while (customWallpapersState.size > MAX_CUSTOM_WALLPAPERS) {
                val oldest = customWallpapersState.last { it.assetPath != path }
                File(oldest.assetPath.removePrefix("file://")).delete()
                customWallpapersState.remove(oldest)
            }
            saveCustomWallpapers()
            setWallpaper(path)
            refreshWallpaperUi(message = getString(R.string.wallpaper_set))
        }
    }

    private fun handleWallpaperKey(keyCode: Int) {
        val ui = wallpaperSearchState.value ?: return
        val results = ui.results ?: return
        if (ui.busy != null) return
        val cells = results.size + (if (ui.hasPrev) 1 else 0) + (if (ui.hasMore) 1 else 0)
        val idx = wallpaperSearchIndexState.intValue
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (idx > 0) wallpaperSearchIndexState.intValue = idx - 1
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (idx < cells - 1) wallpaperSearchIndexState.intValue = idx + 1
            KeyEvent.KEYCODE_DPAD_UP -> if (idx >= 5) wallpaperSearchIndexState.intValue = idx - 5
            KeyEvent.KEYCODE_DPAD_DOWN -> if (idx + 5 < cells) wallpaperSearchIndexState.intValue = idx + 5
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> if (cells > 0) pickWallpaperCell(idx)
        }
    }

    private fun closeSearch() {
        searchJob?.cancel()
        searchUiState.value = null
        searchRequest = null
    }

    private fun pickSearch(index: Int) {
        val ui = searchUiState.value ?: return
        val request = searchRequest ?: return
        val results = ui.results ?: return
        val picked = results.getOrNull(index)
            ?: TmdbResult(0L, request.query.replaceFirstChar { it.uppercase() }, null, "", null, "", request.isShow)
        closeSearch()
        saveWatch(request, picked)
    }

    private fun saveWatch(request: SearchRequest, picked: TmdbResult) {
        if (request.editId == null) {
            (if (request.isShow) showIndexState else movieIndexState).intValue = 0
            lifecycleScope.launch { repository.addWatch(picked, request.isShow, request.who) }
        } else {
            lifecycleScope.launch { repository.updateWatch(request.editId, picked, request.who) }
        }
    }

    private fun toggleWatched(isShow: Boolean, visibleIndex: Int) {
        val list = if (isShow) showsListState else moviesListState
        val item = list.visibleWatch().getOrNull(visibleIndex) ?: return
        lifecycleScope.launch { repository.setWatchWatched(item.id, !item.watched) }
    }

    private fun editWatch(isShow: Boolean, visibleIndex: Int) {
        val list = if (isShow) showsListState else moviesListState
        val item = list.visibleWatch().getOrNull(visibleIndex) ?: return
        if (item.id.startsWith("local_")) return
        entryFormState.value = EntryForm(if (isShow) EntryKind.SHOW else EntryKind.MOVIE, item.id, item.title, item.who)
    }

    private fun openWatch() {
        watchColumnState.intValue = 0
        movieIndexState.intValue = if (moviesListState.visibleWatch().isEmpty()) -1 else 0
        showIndexState.intValue = if (showsListState.visibleWatch().isEmpty()) -1 else 0
        watchActionIndexState.intValue = 0
        activeSectionState.value = ActiveSection.WATCH
    }

    private fun executeWatchAction(isShow: Boolean, rowIndex: Int, actionIndex: Int) {
        when (actionIndex) {
            0 -> playWatch(isShow, rowIndex)
            1 -> toggleWatched(isShow, rowIndex)
            2 -> editWatch(isShow, rowIndex)
            3 -> deleteWatch(isShow, rowIndex)
        }
    }

    private fun executeTaskAction(rowIndex: Int, actionIndex: Int) {
        when (actionIndex) {
            0 -> toggleTask(rowIndex)
            1 -> editTask(rowIndex)
            2 -> deleteTask(rowIndex)
        }
    }

    private fun executeGroceryAction(rowIndex: Int, actionIndex: Int) {
        when (actionIndex) {
            0 -> toggleGrocery(rowIndex)
            1 -> editGrocery(rowIndex)
            2 -> deleteGrocery(rowIndex)
        }
    }

    private fun playWatch(isShow: Boolean, visibleIndex: Int) {
        val list = if (isShow) showsListState else moviesListState
        val item = list.visibleWatch().getOrNull(visibleIndex) ?: return
        openProviders(item)
    }

    private fun openProviders(item: WatchItem) {
        providersIndexState.intValue = 0
        val isShow = itemIsShow(item)
        providersUiState.value = ProvidersUi(
            title = item.title,
            isShow = isShow,
            providers = emptyList(),
            installedNames = emptySet(),
            loading = true
        )
        providersJob?.cancel()
        providersJob = lifecycleScope.launch {
            val tmdbId = item.tmdbId ?: TmdbClient.search(item.title, isShow)?.firstOrNull()?.id ?: 0L
            var providers: List<TmdbProvider>? = null
            if (WatchmodeClient.enabled && tmdbId > 0L) {
                providers = WatchmodeClient.sources(tmdbId, isShow)?.map { s ->
                    val app = findProviderApp(s.name)
                    TmdbProvider(
                        id = s.id,
                        name = s.name,
                        logoUrl = "",
                        kind = s.type,
                        deepLink = s.deepLink,
                        iconBitmap = app?.iconBitmap
                    )
                }
            }
            if (providers == null && tmdbId > 0L) providers = TmdbClient.watchProviders(tmdbId, isShow)
            val ui = ProvidersUi(
                title = item.title,
                isShow = isShow,
                providers = providers ?: emptyList(),
                installedNames = providers?.map { it.name }?.filter { findProviderApp(it) != null }?.toSet() ?: emptySet(),
                loading = false,
                failed = providers == null
            )
            providersUiState.value = ui
        }
    }

    private fun itemIsShow(item: WatchItem): Boolean = showsListState.any { it.id == item.id }

    private fun findProviderApp(name: String): InstalledApp? {
        val needle = name.lowercase().filter { it.isLetterOrDigit() }
        if (needle.isEmpty()) return null
        return appsState.value.firstOrNull { app ->
            val hay = app.name.lowercase().filter { it.isLetterOrDigit() }
            hay == needle || hay.contains(needle) || needle.contains(hay)
        }
    }

    private fun pickProvider(index: Int) {
        val ui = providersUiState.value ?: return
        val provider = ui.providers.getOrNull(index)
        closeProviders()
        if (provider == null) {
            launchWebSearch(ui.title)
            return
        }
        if (provider.deepLink.isNotBlank() && launchDeepLink(provider.deepLink)) return
        val app = findProviderApp(provider.name)
        if (app != null) launchAppPackage(app.packageName) else launchWebSearch(ui.title)
    }

    private fun launchWebSearch(title: String) {
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(title)))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            launchStreamingSearch(title)
        }
    }

    private fun launchDeepLink(link: String): Boolean {
        try {
            val intent = if (link.startsWith("intent://")) {
                Intent.parseUri(link, Intent.URI_ANDROID_APP_SCHEME or Intent.URI_ALLOW_UNSAFE)
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(link))
            }
            val resolved = intent.resolveActivity(packageManager)
            if (resolved == null || resolved.packageName.contains("stub", ignoreCase = true)) return false
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        } catch (e: Exception) {
            return false
        }
    }

    private fun closeProviders() {
        providersJob?.cancel()
        providersUiState.value = null
    }

    private fun handleProvidersKey(keyCode: Int) {
        val ui = providersUiState.value ?: return
        val cells = ui.providers.size + 1
        val idx = providersIndexState.intValue
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (idx > 0) providersIndexState.intValue = idx - 1
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (idx < cells - 1) providersIndexState.intValue = idx + 1
            KeyEvent.KEYCODE_DPAD_UP -> if (idx >= 4) providersIndexState.intValue = idx - 4
            KeyEvent.KEYCODE_DPAD_DOWN -> if (idx + 4 < cells) providersIndexState.intValue = idx + 4
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> pickProvider(idx)
        }
    }

    private fun launchStreamingSearch(title: String) {
        val action = "android.search.action.GLOBAL_SEARCH"
        try {
            startActivity(
                Intent(action).apply {
                    setPackage("com.google.android.katniss")
                    putExtra(android.app.SearchManager.QUERY, title)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (e: Exception) {
            try {
                startActivity(
                    Intent(action).apply {
                        putExtra(android.app.SearchManager.QUERY, title)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Exception) {}
        }
    }

    private fun deleteWatch(isShow: Boolean, visibleIndex: Int) {
        val list = if (isShow) showsListState else moviesListState
        val item = list.visibleWatch().getOrNull(visibleIndex) ?: return
        list.removeAll { it.id == item.id }
        lifecycleScope.launch { repository.deleteWatch(item.id) }
    }

    private fun deleteTask(visibleIndex: Int) {
        val item = todosListState.visibleTasks().getOrNull(visibleIndex) ?: return
        todosListState.removeAll { it.id == item.id }
        lifecycleScope.launch { repository.deleteTask(item.id) }
    }

    private fun deleteGrocery(visibleIndex: Int) {
        val item = groceriesListState.visibleGroceries().getOrNull(visibleIndex) ?: return
        groceriesListState.removeAll { it.id == item.id }
        lifecycleScope.launch { repository.deleteGrocery(item.id) }
    }

    private fun rollDice(isShow: Boolean) {
        val list = if (isShow) showsListState else moviesListState
        val visible = list.visibleWatch()
        val unwatched = visible.filter { !it.watched }
        val candidates = if (unwatched.isNotEmpty()) unwatched else visible
        if (candidates.isEmpty()) return

        diceIndexState.intValue = 0
        diceJob?.cancel()
        diceJob = lifecycleScope.launch {
            diceOverlayState.value = DiceOverlayUi(
                winner = candidates.first(),
                isShow = isShow,
                isRolling = true,
                candidateTitle = candidates.first().title
            )
            for (i in 0 until 14) {
                val pick = candidates.random()
                diceOverlayState.value = diceOverlayState.value?.copy(candidateTitle = pick.title)
                delay(90L)
            }
            val winner = candidates.random()
            diceOverlayState.value = DiceOverlayUi(
                winner = winner,
                isShow = isShow,
                isRolling = false,
                candidateTitle = winner.title
            )
        }
    }

    private fun handleDiceKey(keyCode: Int): Boolean {
        val ui = diceOverlayState.value ?: return false
        if (ui.isRolling) return true
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> diceIndexState.intValue = 0
            KeyEvent.KEYCODE_DPAD_RIGHT -> diceIndexState.intValue = 1
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (diceIndexState.intValue == 0) {
                    diceOverlayState.value = null
                    openProviders(ui.winner)
                } else {
                    rollDice(ui.isShow)
                }
            }
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                diceOverlayState.value = null
            }
        }
        return true
    }

    private fun toggleTask(visibleIndex: Int) {
        val item = todosListState.visibleTasks().getOrNull(visibleIndex) ?: return
        val next = !item.completed
        seenTaskIds[item.id] = next
        lifecycleScope.launch { repository.setTaskCompleted(item.id, next) }
    }

    private fun toggleGrocery(visibleIndex: Int) {
        val item = groceriesListState.visibleGroceries().getOrNull(visibleIndex) ?: return
        val next = !item.completed
        seenGroceryIds[item.id] = next
        lifecycleScope.launch { repository.setGroceryCompleted(item.id, next) }
    }

    private fun restoreChangeBadge() {
        changeBadgeState.value = ChangeBadge.decode(prefs.getString("change_badge", null))?.takeIf { !it.isEmpty }
    }

    private fun accumulateChangeBadge(delta: ChangeBadge) {
        val badge = (changeBadgeState.value ?: ChangeBadge()) + delta
        changeBadgeState.value = badge
        prefs.edit().putString("change_badge", ChangeBadge.encode(badge)).apply()
    }

    private fun dismissChangeBadge() {
        changeBadgeState.value = null
        prefs.edit().putString("change_badge", ChangeBadge.encode(ChangeBadge())).apply()
    }

    private fun setWeatherCity(city: WeatherCity) {
        weatherCityState.value = city
        prefs.edit().putString("weather_city", city.name).apply()
        cityPickerOpenState.value = false
        lifecycleScope.launch {
            runCatching { weatherState.value = WeatherClient.fetchWeather(city) }
        }
    }

    private fun syncNow(force: Boolean = false) {
        if (notionToken().isEmpty()) return
        if (syncJob?.isActive == true) return
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastSyncAt < SYNC_THROTTLE_MS) return
        syncingState.value = true
        syncJob = lifecycleScope.launch {
            lastSyncAt = now
            runCatching { weatherState.value = WeatherClient.fetchWeather(weatherCityState.value) }
            lastSyncSucceeded = runCatching { syncNotionData() }.getOrDefault(false)
            syncingState.value = false
        }
    }

    private suspend fun syncNotionData(): Boolean {
        val data = repository.sync()
        data.todos?.let { fresh ->
            val delta = diffSync(seenTaskIds, fresh, FamilyTask::id, FamilyTask::completed)
            seenTaskIds.clear()
            seenTaskIds.putAll(fresh.associate { it.id to it.completed })
            if (changeBadgeBaseline) {
                accumulateChangeBadge(ChangeBadge(newTasks = delta.newItems, doneTasks = delta.newlyDone))
            }
        }
        data.groceries?.let { fresh ->
            val delta = diffSync(seenGroceryIds, fresh, GroceryItem::id, GroceryItem::completed)
            seenGroceryIds.clear()
            seenGroceryIds.putAll(fresh.associate { it.id to it.completed })
            if (changeBadgeBaseline) {
                accumulateChangeBadge(ChangeBadge(newGroceries = delta.newItems, doneGroceries = delta.newlyDone))
            }
        }
        data.options?.let {
            optionsState.value = it
            saveOptions(it)
        }
        val synced = data.events != null && data.todos != null && data.groceries != null && data.options != null && data.movies != null && data.shows != null
        staleDataState.value = !synced
        if (synced) changeBadgeBaseline = true
        return synced
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        handleBack()
    }

    private fun handleBack() {
        when {
            onboardingVisibleState.value -> Unit
            creditsOpenState.value -> creditsOpenState.value = false
            diceOverlayState.value != null -> diceOverlayState.value = null
            wallpaperSearchState.value != null -> closeWallpaperSearch()
            providersUiState.value != null -> closeProviders()
            searchUiState.value != null -> closeSearch()
            entryFormState.value != null -> entryFormState.value = null
            notionSettingsState.value != null -> notionSettingsState.value = null
            cityPickerOpenState.value -> cityPickerOpenState.value = false
            calendarChoiceDateState.value != null -> calendarChoiceDateState.value = null
            voiceListeningState.value -> {
                voiceListeningState.value = false
                voiceInputModeState.value = VoiceInputMode.None
            }
            appsEditModeState.value -> appsEditModeState.value = false
            activeSectionState.value == ActiveSection.SETTINGS && wallpapersEditModeState.value -> wallpapersEditModeState.value = false
            activeSectionState.value == ActiveSection.SETTINGS -> {
                activeSectionState.value = ActiveSection.APPS
                appsGridIndexState.intValue = -2
            }
            activeSectionState.value != ActiveSection.CENTER -> {
                activeSectionState.value = ActiveSection.CENTER
                centerFocusState.value = CenterFocusArea.DOCK
            }
        }
    }

    private fun screensaverBlocked(): Boolean =
        onboardingVisibleState.value ||
            entryFormState.value != null ||
            notionSettingsState.value != null ||
            cityPickerOpenState.value ||
            wallpaperSearchState.value != null ||
            searchUiState.value != null ||
            diceOverlayState.value != null ||
            calendarChoiceDateState.value != null ||
            voiceListeningState.value ||
            voiceInputModeState.value != VoiceInputMode.None ||
            wallpapersEditModeState.value ||
            syncingState.value

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        lastInteractionAt = SystemClock.elapsedRealtime()
        if (screensaverVisibleState.value) {
            if (event.action == KeyEvent.ACTION_DOWN) screensaverVisibleState.value = false
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (event.action == KeyEvent.ACTION_DOWN) handleBack()
            return true
        }
        if (event.action != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(event)

        if (creditsOpenState.value) return true

        if (diceOverlayState.value != null) {
            handleDiceKey(event.keyCode)
            return true
        }

        if (wallpaperSearchState.value != null) {
            handleWallpaperKey(event.keyCode)
            return true
        }

        if (providersUiState.value != null) {
            handleProvidersKey(event.keyCode)
            return true
        }

        if (searchUiState.value != null) {
            handleSearchKey(event.keyCode)
            return true
        }

        if (entryFormState.value != null) return super.dispatchKeyEvent(event)

        if (onboardingVisibleState.value) return super.dispatchKeyEvent(event)

        if (notionSettingsState.value != null) return super.dispatchKeyEvent(event)

        if (cityPickerOpenState.value) {
            handleCityPickerKey(event.keyCode)
            return true
        }

        if (calendarChoiceDateState.value != null) {
            handleCalendarChoiceKey(event.keyCode)
            return true
        }

        if (voiceListeningState.value) return super.dispatchKeyEvent(event)

        val handled = when (activeSectionState.value) {
            ActiveSection.CENTER -> handleCenterKey(event.keyCode)
            ActiveSection.SETTINGS -> handleSettingsKey(event.keyCode)
            ActiveSection.APPS -> handleAppsKey(event.keyCode)
            ActiveSection.MONTH -> handleMonthKey(event.keyCode)
            ActiveSection.LISTS -> handleListsKey(event.keyCode)
            ActiveSection.WATCH -> handleWatchKey(event.keyCode)
        }
        return handled || super.dispatchKeyEvent(event)
    }

    private fun handleCenterKey(keyCode: Int): Boolean {
        val favs = favorites
        val favsCount = if (favs.isNotEmpty()) favs.size else 1
        val isSelect = keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER
        when (centerFocusState.value) {
            CenterFocusArea.DOCK -> when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (dockIndexState.intValue > 0) dockIndexState.intValue--
                    else centerFocusState.value = CenterFocusArea.ARROW_LEFT
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (dockIndexState.intValue < favsCount - 1) dockIndexState.intValue++
                    else centerFocusState.value = CenterFocusArea.ARROW_RIGHT
                }
                KeyEvent.KEYCODE_DPAD_UP -> centerFocusState.value = CenterFocusArea.ARROW_UP
                KeyEvent.KEYCODE_DPAD_DOWN -> centerFocusState.value = CenterFocusArea.ARROW_DOWN
                else -> if (isSelect) {
                    favs.getOrNull(dockIndexState.intValue)?.let { launchAppPackage(it.packageName) }
                } else return false
            }
            CenterFocusArea.ARROW_LEFT -> when {
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT -> { centerFocusState.value = CenterFocusArea.DOCK; dockIndexState.intValue = 0 }
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT || isSelect -> openWatch()
                keyCode == KeyEvent.KEYCODE_DPAD_UP -> centerFocusState.value = CenterFocusArea.ARROW_UP
                keyCode == KeyEvent.KEYCODE_DPAD_DOWN -> centerFocusState.value = CenterFocusArea.ARROW_DOWN
                else -> return false
            }
            CenterFocusArea.ARROW_RIGHT -> when {
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT -> { centerFocusState.value = CenterFocusArea.DOCK; dockIndexState.intValue = favsCount - 1 }
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || isSelect -> openLists()
                keyCode == KeyEvent.KEYCODE_DPAD_UP -> centerFocusState.value = CenterFocusArea.ARROW_UP
                keyCode == KeyEvent.KEYCODE_DPAD_DOWN -> centerFocusState.value = CenterFocusArea.ARROW_DOWN
                else -> return false
            }
            CenterFocusArea.ARROW_UP -> when {
                keyCode == KeyEvent.KEYCODE_DPAD_DOWN -> centerFocusState.value = CenterFocusArea.DOCK
                keyCode == KeyEvent.KEYCODE_DPAD_UP || isSelect -> {
                    activeSectionState.value = ActiveSection.MONTH
                    monthOffsetState.intValue = 0
                    monthDayIndexState.intValue = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                }
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT -> centerFocusState.value = CenterFocusArea.ARROW_LEFT
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT -> centerFocusState.value = CenterFocusArea.ARROW_RIGHT
                else -> return false
            }
            CenterFocusArea.ARROW_DOWN -> when {
                keyCode == KeyEvent.KEYCODE_DPAD_UP -> centerFocusState.value = CenterFocusArea.DOCK
                keyCode == KeyEvent.KEYCODE_DPAD_DOWN || isSelect -> {
                    activeSectionState.value = ActiveSection.APPS
                    appsGridIndexState.intValue = 0
                    appsEditModeState.value = false
                }
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT -> centerFocusState.value = CenterFocusArea.ARROW_LEFT
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT -> centerFocusState.value = CenterFocusArea.ARROW_RIGHT
                else -> return false
            }
        }
        return true
    }

    private fun openLists() {
        dismissChangeBadge()
        activeSectionState.value = ActiveSection.LISTS
        listColumnState.intValue = 0
        taskIndexState.intValue = if (todosListState.visibleTasks().isEmpty()) -1 else 0
        groceryIndexState.intValue = if (groceriesListState.visibleGroceries().isEmpty()) -1 else 0
        listActionIndexState.intValue = 0
    }

    private fun handleSettingsKey(keyCode: Int): Boolean {
        val items = allWallpapers
        val lastWallpaper = 10 + items.size - 1
        val idx = settingsIndexState.intValue
        val inThemeCard = idx in 0..6
        val inChips = idx in 7..9
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> settingsIndexState.intValue = when {
                inThemeCard -> if (idx > 0) idx - 1 else 6
                inChips -> idx
                idx == 10 -> 8
                else -> idx - 1
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> settingsIndexState.intValue = when {
                inThemeCard -> if (idx < 6) idx + 1 else 0
                inChips -> 10
                idx < lastWallpaper -> idx + 1
                else -> idx
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> when {
                idx in 8..9 -> settingsIndexState.intValue = idx - 1
                idx == 7 -> settingsIndexState.intValue = 0
                idx >= 10 -> settingsIndexState.intValue = (idx - 10).coerceIn(0, 2)
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> when {
                inThemeCard -> settingsIndexState.intValue = 10 + idx.coerceAtMost(items.size - 1)
                idx in 7..8 -> settingsIndexState.intValue = idx + 1
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> when (idx) {
                0 -> setDarkMode(true)
                1 -> setDarkMode(false)
                2 -> launchAppPackage("com.android.tv.settings")
                3 -> syncNow(force = true)
                4 -> openCityPicker()
                5 -> openNotionSettings()
                6 -> creditsOpenState.value = true
                7 -> wallpapersEditModeState.value = !wallpapersEditModeState.value
                8 -> entryFormState.value = EntryForm(EntryKind.WALLPAPER)
                9 -> startVoice(VoiceInputMode.SearchWallpaper)
                else -> items.getOrNull(idx - 10)?.let { onWallpaperClicked(it) }
            }
            else -> return false
        }
        return true
    }

    private fun openCityPicker() {
        cityPickerIndexState.intValue = WeatherCities.all.indexOf(weatherCityState.value).coerceAtLeast(0)
        cityPickerOpenState.value = true
    }

    private fun openNotionSettings() {
        notionSettingsState.value = NotionSettingsUi(notion.dbIds, notionToken())
    }

    private fun saveNotionSettings(ids: NotionDbIds, token: String) {
        notion.dbIds = ids
        ids.saveTo(prefs)
        prefs.edit().putString("notion_token", token.trim()).apply()
        notionSettingsState.value = null
        changeBadgeBaseline = false
        syncJob?.cancel()
        syncNow(force = true)
    }

    private fun handleCityPickerKey(keyCode: Int): Boolean {
        val cities = WeatherCities.all
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP ->
                cityPickerIndexState.intValue = (cityPickerIndexState.intValue - 1 + cities.size) % cities.size
            KeyEvent.KEYCODE_DPAD_DOWN ->
                cityPickerIndexState.intValue = (cityPickerIndexState.intValue + 1) % cities.size
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER ->
                cities.getOrNull(cityPickerIndexState.intValue)?.let { setWeatherCity(it) }
            else -> return false
        }
        return true
    }

    private fun handleAppsKey(keyCode: Int): Boolean {
        val apps = appsState.value
        val count = apps.size
        if (count == 0) return false
        val idx = appsGridIndexState.intValue
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> when {
                idx == -1 -> appsGridIndexState.intValue = -2
                idx > 0 -> appsGridIndexState.intValue--
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> when {
                idx == -2 -> appsGridIndexState.intValue = -1
                idx in 0 until count - 1 -> appsGridIndexState.intValue++
            }
            KeyEvent.KEYCODE_DPAD_UP -> when {
                idx >= 4 -> appsGridIndexState.intValue -= 4
                idx >= 0 -> appsGridIndexState.intValue = -1
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> when {
                idx < 0 -> appsGridIndexState.intValue = 0
                idx + 4 < count -> appsGridIndexState.intValue += 4
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> when {
                idx == -2 -> { settingsIndexState.intValue = 0; activeSectionState.value = ActiveSection.SETTINGS }
                idx == -1 -> toggleAppsEditMode()
                appsEditModeState.value -> apps.getOrNull(idx)?.let { toggleFavorite(it.packageName) }
                else -> apps.getOrNull(idx)?.let { launchAppPackage(it.packageName) }
            }
            else -> return false
        }
        return true
    }

    private fun displayedMonth(): Calendar = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, monthOffsetState.intValue)
    }

    private fun changeMonth(delta: Int, focusDay: Int) {
        monthOffsetState.intValue += delta
        val daysInMonth = displayedMonth().getActualMaximum(Calendar.DAY_OF_MONTH)
        monthDayIndexState.intValue = if (focusDay >= 1) focusDay.coerceAtMost(daysInMonth) else focusDay
        if (focusDay == Int.MAX_VALUE) monthDayIndexState.intValue = daysInMonth
    }

    private fun handleCalendarChoiceKey(keyCode: Int): Boolean {
        val events = calendarChoiceEvents()
        val idx = calendarChoiceIndexState.intValue
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> when {
                idx < 0 -> if (idx == -1) calendarChoiceIndexState.intValue = -2
                calendarChoiceActionIndexState.intValue > 0 -> calendarChoiceActionIndexState.intValue--
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> when {
                idx < 0 -> if (idx == -2) calendarChoiceIndexState.intValue = -1
                calendarChoiceActionIndexState.intValue < 1 -> calendarChoiceActionIndexState.intValue++
            }
            KeyEvent.KEYCODE_DPAD_UP -> when {
                idx > 0 -> {
                    calendarChoiceIndexState.intValue--
                    calendarChoiceActionIndexState.intValue = 0
                }
                idx == 0 -> calendarChoiceIndexState.intValue = -1
                idx == -1 -> calendarChoiceIndexState.intValue = -2
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> when {
                idx == -2 -> calendarChoiceIndexState.intValue = -1
                idx == -1 -> if (events.isNotEmpty()) {
                    calendarChoiceIndexState.intValue = 0
                    calendarChoiceActionIndexState.intValue = 0
                }
                idx < events.size - 1 -> {
                    calendarChoiceIndexState.intValue++
                    calendarChoiceActionIndexState.intValue = 0
                }
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER ->
                executeCalendarChoice(idx, calendarChoiceActionIndexState.intValue)
        }
        return true
    }

    private fun handleMonthKey(keyCode: Int): Boolean {
        val cal = displayedMonth()
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val day = monthDayIndexState.intValue
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> when {
                day > 1 -> monthDayIndexState.intValue--
                day == 1 -> changeMonth(-1, Int.MAX_VALUE)
                day == -1 -> monthDayIndexState.intValue = 0
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> when {
                day in 1 until daysInMonth -> monthDayIndexState.intValue++
                day == daysInMonth -> changeMonth(1, 1)
                day == 0 -> monthDayIndexState.intValue = -1
            }
            KeyEvent.KEYCODE_DPAD_UP -> when {
                day > 7 -> monthDayIndexState.intValue -= 7
                day >= 1 -> monthDayIndexState.intValue = 0
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> when {
                day <= 0 -> monthDayIndexState.intValue = 1
                day + 7 <= daysInMonth -> monthDayIndexState.intValue += 7
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> when {
                day == 0 -> changeMonth(-1, 0)
                day == -1 -> changeMonth(1, -1)
                else -> openCalendarChoice("%04d-%02d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, day))
            }
            else -> return false
        }
        return true
    }

    private fun handleListsKey(keyCode: Int): Boolean = handleColumnsKey(
        keyCode = keyCode,
        columnState = listColumnState,
        indexStates = listOf(taskIndexState, groceryIndexState),
        actionIndexState = listActionIndexState,
        numActions = 3,
        hasDice = false,
        sizes = intArrayOf(todosListState.visibleTasks().size, groceriesListState.visibleGroceries().size),
        onHeaderAction = { col, actionCode ->
            when (actionCode) {
                -2 -> entryFormState.value = EntryForm(if (col == 0) EntryKind.TASK else EntryKind.GROCERY)
                -1 -> startVoice(if (col == 0) VoiceInputMode.AddTask else VoiceInputMode.AddGrocery)
            }
        },
        onRowAction = { col, rowIndex, actionIndex ->
            if (col == 0) executeTaskAction(rowIndex, actionIndex)
            else executeGroceryAction(rowIndex, actionIndex)
        }
    )

    private fun handleWatchKey(keyCode: Int): Boolean = handleColumnsKey(
        keyCode = keyCode,
        columnState = watchColumnState,
        indexStates = listOf(movieIndexState, showIndexState),
        actionIndexState = watchActionIndexState,
        numActions = 4,
        hasDice = true,
        sizes = intArrayOf(moviesListState.visibleWatch().size, showsListState.visibleWatch().size),
        onHeaderAction = { col, actionCode ->
            when (actionCode) {
                -3 -> rollDice(col == 1)
                -2 -> entryFormState.value = EntryForm(if (col == 0) EntryKind.MOVIE else EntryKind.SHOW)
                -1 -> startVoice(if (col == 0) VoiceInputMode.AddMovie else VoiceInputMode.AddShow)
            }
        },
        onRowAction = { col, rowIndex, actionIndex ->
            executeWatchAction(col == 1, rowIndex, actionIndex)
        }
    )

    private fun handleColumnsKey(
        keyCode: Int,
        columnState: MutableIntState,
        indexStates: List<MutableIntState>,
        actionIndexState: MutableIntState,
        numActions: Int,
        hasDice: Boolean,
        sizes: IntArray,
        onHeaderAction: (col: Int, actionCode: Int) -> Unit,
        onRowAction: (col: Int, rowIndex: Int, actionIndex: Int) -> Unit
    ): Boolean {
        val col = columnState.intValue
        val indexState = indexStates[col]
        val idx = indexState.intValue
        val minHeader = if (hasDice) -3 else -2

        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> when {
                idx < 0 -> {
                    if (idx > minHeader) indexState.intValue--
                    else if (col == 1) {
                        columnState.intValue = 0
                        indexStates[0].intValue = -1
                    }
                }
                actionIndexState.intValue > 0 -> {
                    actionIndexState.intValue--
                }
                col == 1 -> {
                    columnState.intValue = 0
                    val targetSize = sizes[0]
                    if (targetSize > 0) {
                        indexStates[0].intValue = idx.coerceIn(0, targetSize - 1)
                        actionIndexState.intValue = numActions - 1
                    } else {
                        indexStates[0].intValue = -1
                    }
                }
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> when {
                idx < 0 -> {
                    if (idx < -1) indexState.intValue++
                    else if (col == 0) {
                        columnState.intValue = 1
                        indexStates[1].intValue = if (hasDice) -3 else -2
                    }
                }
                actionIndexState.intValue < numActions - 1 -> {
                    actionIndexState.intValue++
                }
                col == 0 -> {
                    columnState.intValue = 1
                    val targetSize = sizes[1]
                    if (targetSize > 0) {
                        indexStates[1].intValue = idx.coerceIn(0, targetSize - 1)
                        actionIndexState.intValue = 0
                    } else {
                        indexStates[1].intValue = if (hasDice) -3 else -2
                    }
                }
            }
            KeyEvent.KEYCODE_DPAD_UP -> when {
                idx > 0 -> {
                    indexState.intValue--
                    actionIndexState.intValue = 0
                }
                idx == 0 -> {
                    indexState.intValue = -1
                }
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                val size = sizes[col]
                if (idx < 0) {
                    if (size > 0) {
                        indexState.intValue = 0
                        actionIndexState.intValue = 0
                    }
                } else if (idx < size - 1) {
                    indexState.intValue++
                    actionIndexState.intValue = 0
                }
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (idx < 0) {
                    onHeaderAction(col, idx)
                } else {
                    onRowAction(col, idx, actionIndexState.intValue)
                }
            }
            else -> return false
        }
        return true
    }

    private fun handleSearchKey(keyCode: Int) {
        val ui = searchUiState.value ?: return
        val results = ui.results ?: return
        val cells = results.size + 1
        val idx = searchIndexState.intValue
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (idx > 0) searchIndexState.intValue = idx - 1
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (idx < cells - 1) searchIndexState.intValue = idx + 1
            KeyEvent.KEYCODE_DPAD_UP -> if (idx >= 5) searchIndexState.intValue = idx - 5
            KeyEvent.KEYCODE_DPAD_DOWN -> if (idx + 5 < cells) searchIndexState.intValue = idx + 5
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> pickSearch(idx)
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) return drawable.bitmap
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth.coerceAtMost(192) else 128
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight.coerceAtMost(192) else 128
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun refreshInstalledApps() {
        val pm = packageManager
        val leanbackIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER) }
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolveInfos = (pm.queryIntentActivities(leanbackIntent, 0) + pm.queryIntentActivities(launcherIntent, 0))
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != packageName }

        val packages = resolveInfos.map { it.activityInfo.packageName }.toSet()
        if (packages == installedPackages && appsState.value.isNotEmpty()) return
        installedPackages = packages

        val out = mutableListOf<InstalledApp>()
        for (info in resolveInfos) {
            val pkg = info.activityInfo.packageName
            val color = when {
                pkg.contains("simpmusic") -> 0xFFFF2D55
                pkg.contains("netflix") -> 0xFFE50914
                pkg.contains("youtube") -> 0xFFFF0000
                pkg.contains("spotify") -> 0xFF1DB954
                pkg.contains("disney") -> 0xFF113CCF
                pkg.contains("amazon") -> 0xFF00A8E1
                pkg.contains("plex") -> 0xFFE5A00D
                pkg.contains("apple") -> 0xFF1C1917
                pkg.contains("wbd") -> 0xFF002BE7
                else -> 0xFF334155
            }
            val icon = try { info.loadIcon(pm)?.let { drawableToBitmap(it) } } catch (e: Exception) { null }
            out.add(InstalledApp(pkg, info.loadLabel(pm).toString(), pkg, color, "📺", defaultFavorites.contains(pkg), icon))
        }
        if (out.none { it.packageName == "com.android.tv.settings" }) {
            val icon = try { pm.getApplicationIcon("com.android.tv.settings").let { drawableToBitmap(it) } } catch (e: Exception) { null }
            out.add(InstalledApp("settings", getString(R.string.apps_settings_tv), "com.android.tv.settings", 0xFF475569, "⚙️", false, icon))
        }

        appsState.value = out.sortedBy { it.name.lowercase() }
        if (dockIndexState.intValue >= favorites.size) dockIndexState.intValue = 0
    }

    private fun launchAppPackage(pkg: String) {
        try {
            if (pkg == "com.android.tv.settings") {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            }
            val launchIntent = packageManager.getLeanbackLaunchIntentForPackage(pkg)
                ?: packageManager.getLaunchIntentForPackage(pkg)
            launchIntent?.let { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        } catch (e: Exception) {
        }
    }
}

private fun <T> SnapshotStateList<T>.setAll(items: List<T>) {
    clear()
    addAll(items)
}
