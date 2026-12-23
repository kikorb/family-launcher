package com.familyboard.tv.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchmodeClientTest {

    private fun source(name: String, type: String, id: Long = 0L) = WatchmodeSource(
        id = id,
        name = name,
        type = type,
        webUrl = "",
        deepLink = "",
        price = null,
        format = null
    )

    @Test
    fun collapsesDuplicateServicesKeepingTheBestOffer() {
        val result = WatchmodeClient.dedupeByService(
            listOf(source("AppleTV", "rent", 1), source("AppleTV", "buy", 2))
        )
        assertEquals(1, result.size)
        assertEquals("rent", result.first().type)
    }

    @Test
    fun prefersSubscriptionOverRent() {
        val result = WatchmodeClient.dedupeByService(
            listOf(source("Netflix", "rent", 1), source("Netflix", "sub", 2))
        )
        assertEquals(1, result.size)
        assertEquals("sub", result.first().type)
    }

    @Test
    fun prefersRentOverBuy() {
        val result = WatchmodeClient.dedupeByService(
            listOf(source("Rakuten TV", "buy", 1), source("Rakuten TV", "rent", 2))
        )
        assertEquals(1, result.size)
        assertEquals("rent", result.first().type)
    }

    @Test
    fun keepsDistinctServicesAndPreservesOrder() {
        val result = WatchmodeClient.dedupeByService(
            listOf(
                source("HBO Max", "sub", 1),
                source("Movistar+", "sub", 2),
                source("HBO Max", "rent", 3),
                source("Amazon", "rent", 4)
            )
        )
        assertEquals(listOf("HBO Max", "Movistar+", "Amazon"), result.map { it.name })
        assertEquals("sub", result.first { it.name == "HBO Max" }.type)
    }

    @Test
    fun typeRanksSubscriptionFirst() {
        assertEquals(0, WatchmodeClient.typeRank("sub"))
        assertEquals(0, WatchmodeClient.typeRank("flatrate"))
        assertEquals(1, WatchmodeClient.typeRank("free"))
        assertEquals(2, WatchmodeClient.typeRank("rent"))
        assertEquals(3, WatchmodeClient.typeRank("buy"))
    }
}