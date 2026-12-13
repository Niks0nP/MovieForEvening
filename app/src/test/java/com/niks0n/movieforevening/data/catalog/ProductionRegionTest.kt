package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.ProductionRegion
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.testing.testCatalog
import java.net.URLDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductionRegionTest {
    @Test fun regionNamesAreSentOnEveryPage() {
        val filter = MovieFilters().toggleRegion(ProductionRegion.RUSSIA).toggleRegion(ProductionRegion.ASIA)
        val selection = Selection(filters = filter)
        for (cursor in listOf(null, "second")) {
            val url = URLDecoder.decode(PoiskKinoCatalog.urlFor(selection, cursor), "UTF-8")
            assertTrue(url.contains("selectFields=countries"))
            assertTrue(url.contains("countries.name=Россия"))
            assertTrue(url.contains("countries.name=Япония"))
            assertTrue(url.contains("countries.name=Корея Южная"))
            assertFalse(url.contains("countries.name=Франция"))
        }
        assertFalse(PoiskKinoCatalog.urlFor(Selection()).contains("countries.name="))
        assertEquals(MovieFilters(), filter.toggleRegion(null))
    }

    @Test fun coProductionsMatchEitherRegionButMissingCountriesOnlyMatchAny() {
        val json = """{"docs":[
           {"id":1,"name":"A","year":2024,"movieLength":110,"countries":[{"name":"Франция"},{"name":"Бразилия"}]},
           {"id":2,"name":"B","year":2024,"movieLength":110},
           {"id":3,"name":"C","year":2024,"movieLength":110,"countries":[{"name":"Россия"}]}
        ]}"""
        val (shared, unknown, russian) = PoiskKinoCatalog.parse(json).movies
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
        assertEquals(ProductionRegion.NORTH_AMERICA, ProductionCountries.region("США"))
    }
}
