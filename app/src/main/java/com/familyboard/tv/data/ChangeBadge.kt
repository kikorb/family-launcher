package com.familyboard.tv.data

import android.content.Context
import com.familyboard.tv.R

data class ChangeBadge(
    val newTasks: Int = 0,
    val newGroceries: Int = 0,
    val doneTasks: Int = 0,
    val doneGroceries: Int = 0
) {
    val isEmpty: Boolean
        get() = newTasks == 0 && newGroceries == 0 && doneTasks == 0 && doneGroceries == 0

    operator fun plus(other: ChangeBadge): ChangeBadge = ChangeBadge(
        newTasks = newTasks + other.newTasks,
        newGroceries = newGroceries + other.newGroceries,
        doneTasks = doneTasks + other.doneTasks,
        doneGroceries = doneGroceries + other.doneGroceries
    )

    fun label(context: Context): String? {
        val resources = context.resources
        val parts = mutableListOf<String>()
        if (newTasks > 0) parts += resources.getQuantityString(R.plurals.badge_new_tasks, newTasks, newTasks)
        if (newGroceries > 0) parts += resources.getQuantityString(R.plurals.badge_new_groceries, newGroceries, newGroceries)
        if (doneTasks > 0) parts += resources.getQuantityString(R.plurals.badge_done_tasks, doneTasks, doneTasks)
        if (doneGroceries > 0) parts += resources.getQuantityString(R.plurals.badge_done_groceries, doneGroceries, doneGroceries)
        return parts.joinToString(" · ").ifEmpty { null }
    }

    companion object {
        fun encode(badge: ChangeBadge): String =
            "${badge.newTasks},${badge.newGroceries},${badge.doneTasks},${badge.doneGroceries}"

        fun decode(raw: String?): ChangeBadge? {
            val values = raw?.split(",")?.map { it.toIntOrNull() } ?: return null
            if (values.size != 4 || values.any { it == null }) return null
            return ChangeBadge(values[0]!!, values[1]!!, values[2]!!, values[3]!!)
        }
    }
}

data class SyncDelta(val newItems: Int, val newlyDone: Int)

fun <T> diffSync(
    previous: Map<String, Boolean>,
    current: List<T>,
    idOf: (T) -> String,
    completedOf: (T) -> Boolean
): SyncDelta {
    var newItems = 0
    var newlyDone = 0
    for (item in current) {
        val wasCompleted = previous[idOf(item)]
        if (wasCompleted == null) newItems++
        else if (!wasCompleted && completedOf(item)) newlyDone++
    }
    return SyncDelta(newItems, newlyDone)
}