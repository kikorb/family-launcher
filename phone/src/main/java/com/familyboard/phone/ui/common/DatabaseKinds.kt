package com.familyboard.phone.ui.common

import com.familyboard.phone.R
import com.familyboard.tv.data.DatabaseKind

fun DatabaseKind.labelRes(): Int = when (this) {
    DatabaseKind.CALENDAR -> R.string.settings_db_calendar
    DatabaseKind.TODOS -> R.string.settings_db_todos
    DatabaseKind.SHOPPING -> R.string.settings_db_shopping
    DatabaseKind.MOVIES -> R.string.settings_db_movies
    DatabaseKind.SHOWS -> R.string.settings_db_shows
}