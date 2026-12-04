package com.jimbo.fit.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class DestinationTest {
    @Test
    fun fourPrimaryDestinationsWithUniqueRoutes() {
        val routes = Destination.entries.map { it.route }
        assertEquals(4, routes.size)
        assertEquals(routes.size, routes.toSet().size)
    }

    @Test
    fun routesAreStable() {
        assertEquals(listOf("home", "workouts", "progress", "body"), Destination.entries.map { it.route })
    }
}
