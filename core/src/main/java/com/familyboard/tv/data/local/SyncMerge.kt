package com.familyboard.tv.data.local

data class MergeResult<T>(val rows: List<T>, val dirtyIds: Set<String>)

object SyncMerge {
    fun <T> merge(remote: List<T>, local: List<T>, idOf: (T) -> String, dirtyOf: (T) -> Boolean): MergeResult<T> {
        val remoteIds = remote.mapTo(mutableSetOf(), idOf)
        val localById = local.associateBy(idOf)
        val rows = ArrayList<T>(remote.size + local.size)
        val dirtyIds = mutableSetOf<String>()
        for (item in remote) {
            val localItem = localById[idOf(item)]
            if (localItem != null && dirtyOf(localItem)) {
                rows.add(localItem)
                dirtyIds.add(idOf(localItem))
            } else {
                rows.add(item)
            }
        }
        for (item in local) {
            val id = idOf(item)
            if (id in remoteIds) continue
            if (dirtyOf(item)) {
                rows.add(item)
                dirtyIds.add(id)
            }
        }
        return MergeResult(rows, dirtyIds)
    }
}