package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.ProductionRegion
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.testing.serverCatalog
import com.niks0n.movieforevening.testing.testCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductionRegionTest {
    @Test fun regionNamesAreSentOnEveryPage() {
        val filter = MovieFilters().toggleRegion(ProductionRegion.RUSSIA).toggleRegion(ProductionRegion.ASIA)
        val selection = Selection(filters = filter)
        for (cursor in listOf(null, "second")) {
            val body = serverCatalog.request(selection, cursor)
            assertEquals(listOf("RUSSIA", "ASIA"), body.getAsJsonArray("regions").map { it.asString })
        }
        assertFalse(serverCatalog.request(Selection(), null).has("regions"))
        assertEquals(MovieFilters(), filter.toggleRegion(null))
    }

    @Test fun coProductionsMatchEitherRegionButMissingCountriesOnlyMatchAny() {
        val json = """{"movies":[
           {"id":"a","title":"A","type":"movie","year":2024,"minutes":110,"productionRegions":["EUROPE","SOUTH_AMERICA"]},
           {"id":"b","title":"B","type":"movie","year":2024,"minutes":110,"productionRegions":["UNKNOWN"]},
           {"id":"c","title":"C","type":"movie","year":2024,"minutes":110,"productionRegions":["RUSSIA"]}
        ]}"""
        val (shared, unknown, russian) = CloudflareResponse.parse(json.reader()).movies
        val any = MovieFilters(minKp = null)
        assertTrue(any.allows(unknown))
        for (region in ProductionRegion.entries) {
            val chosen = any.toggleRegion(region)
            assertFalse(chosen.allows(unknown))
            assertEquals(region == ProductionRegion.RUSSIA, chosen.allows(russian))
            assertEquals(region in setOf(ProductionRegion.EUROPE, ProductionRegion.SOUTH_AMERICA), chosen.allows(shared))
            assertTrue(testCatalog.movies.any { Selection(filters = chosen).allows(it) })
            assertEquals(any, chosen.toggleRegion(region))
        }
        val both = any.toggleRegion(ProductionRegion.NORTH_AMERICA).toggleRegion(ProductionRegion.SOUTH_AMERICA)
        assertTrue(both.allows(shared))
        assertFalse(both.copy(yearTo = 2023).allows(shared))
    }
}
