package com.familyboard.tv.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncMergeTest {
    private data class Row(val id: String, val text: String, val dirty: Boolean)

    private fun merge(remote: List<Row>, local: List<Row>): MergeResult<Row> =
        SyncMerge.merge(remote, local, { it.id }) { it.dirty }

    @Test
    fun `remote rows are kept when local has no copy`() {
        val result = merge(listOf(Row("n1", "remote", false)), emptyList())
        assertEquals(listOf(Row("n1", "remote", false)), result.rows)
        assertTrue(result.dirtyIds.isEmpty())
    }

    @Test
    fun `dirty local rows win over remote`() {
        val remote = listOf(Row("n1", "remote text", false))
        val local = listOf(Row("n1", "local text", true))
        val result = merge(remote, local)
        assertEquals(listOf(Row("n1", "local text", true)), result.rows)
        assertEquals(setOf("n1"), result.dirtyIds)
    }

    @Test
    fun `clean local rows are overwritten by remote`() {
        val remote = listOf(Row("n1", "remote text", false))
        val local = listOf(Row("n1", "stale local", false))
        val result = merge(remote, local)
        assertEquals(listOf(Row("n1", "remote text", false)), result.rows)
    }

    @Test
    fun `clean local rows missing remotely are dropped`() {
        val result = merge(listOf(Row("n1", "remote", false)), listOf(Row("n2", "gone remotely", false)))
        assertEquals(listOf(Row("n1", "remote", false)), result.rows)
    }

    @Test
    fun `dirty local rows missing remotely are kept`() {
        val pending = Row("local_1", "pending create", true)
        val result = merge(listOf(Row("n1", "remote", false)), listOf(pending))
        assertEquals(listOf(Row("n1", "remote", false), pending), result.rows)
        assertEquals(setOf("local_1"), result.dirtyIds)
    }
}