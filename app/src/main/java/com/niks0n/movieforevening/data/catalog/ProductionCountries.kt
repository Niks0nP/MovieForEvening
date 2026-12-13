package com.niks0n.movieforevening.data.catalog

import com.google.gson.JsonParser
import com.niks0n.movieforevening.model.ProductionRegion

/** PoiskKino expects the same country names regardless of the phone's language. */
internal object ProductionCountries {
    private val byRegion = checkNotNull(javaClass.getResourceAsStream("/poiskkino-countries.json"))
        .bufferedReader().use { reader ->
            val countries = JsonParser.parseReader(reader).asJsonObject
            ProductionRegion.entries.associateWith { region ->
                countries.getAsJsonArray(region.name).map { it.asString }
            }
        }

    private val byCountry = buildMap {
        byRegion.forEach { (region, countries) ->
            countries.forEach { put(it.lowercase(), region) }
        }
    }

    fun names(regions: Set<ProductionRegion>): List<String> =
        ProductionRegion.entries.filter { it in regions }.flatMap { byRegion.getValue(it) }

    fun region(country: String): ProductionRegion? = byCountry[country.trim().lowercase()]
}
