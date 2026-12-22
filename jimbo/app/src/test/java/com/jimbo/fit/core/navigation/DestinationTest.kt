package com.jimbo.fit.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class DestinationTest {
    @Test
    fun fivePrimaryDestinationsWithUniqueRoutes() {
        val routes = Destination.entries.map { it.route }
        assertEquals(5, routes.size)
        assertEquals(routes.size, routes.toSet().size)
    }

    @Test
    fun routesAreStable() {
        assertEquals(
            listOf("home", "workouts", "progress", "body", "history"),
            Destination.entries.map { it.route },
        )
    }
}
