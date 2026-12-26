package com.familyboard.phone.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.familyboard.phone.FamilyBoardApp
import com.familyboard.phone.R
import com.familyboard.phone.SyncViewModel
import com.familyboard.phone.ui.calendar.CalendarScreen
import com.familyboard.phone.ui.groceries.GroceriesScreen
import com.familyboard.phone.ui.onboarding.OnboardingScreen
import com.familyboard.phone.ui.settings.SettingsScreen
import com.familyboard.phone.ui.tasks.TasksScreen
import com.familyboard.phone.ui.watch.WatchScreen

private const val TAB_TASKS = 0
private const val TAB_GROCERIES = 1
private const val TAB_CALENDAR = 2
private const val TAB_WATCH = 3

@Composable
fun FamilyBoardRoot() {
    val app = LocalContext.current.applicationContext as FamilyBoardApp
    val configured by app.configured.collectAsStateWithLifecycle()
    val syncViewModel: SyncViewModel = viewModel()
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_TASKS) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    if (!configured) {
        OnboardingScreen()
        return
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    Scaffold(
        bottomBar = {
            if (!showSettings) {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == TAB_TASKS,
                        onClick = { selectedTab = TAB_TASKS },
                        icon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                        label = { Text(navLabel(R.string.nav_tasks)) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == TAB_GROCERIES,
                        onClick = { selectedTab = TAB_GROCERIES },
                        icon = { Icon(Icons.Rounded.ShoppingCart, contentDescription = null) },
                        label = { Text(navLabel(R.string.nav_groceries)) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == TAB_CALENDAR,
                        onClick = { selectedTab = TAB_CALENDAR },
                        icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                        label = { Text(navLabel(R.string.nav_calendar)) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == TAB_WATCH,
                        onClick = { selectedTab = TAB_WATCH },
                        icon = { Icon(Icons.Rounded.Movie, contentDescription = null) },
                        label = { Text(navLabel(R.string.nav_watch)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        Box(
            Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = innerPadding.calculateBottomPadding()
                )
        ) {
            if (showSettings) {
                SettingsScreen(onBack = { showSettings = false })
            } else {
                when (selectedTab) {
                    TAB_GROCERIES -> GroceriesScreen(syncViewModel, onOpenSettings = { showSettings = true })
                    TAB_CALENDAR -> CalendarScreen(syncViewModel, onOpenSettings = { showSettings = true })
                    TAB_WATCH -> WatchScreen(syncViewModel, onOpenSettings = { showSettings = true })
                    else -> TasksScreen(syncViewModel, onOpenSettings = { showSettings = true })
                }
            }
        }
    }
}

@Composable
private fun navLabel(@StringRes id: Int): String = stringResource(id)