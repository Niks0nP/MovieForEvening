package com.niks0n.movieforevening.testing

import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.CloudflareCatalog
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

private fun strings(folder: String): Map<String, String> {
    val file = File("src/main/res/$folder/strings.xml")
    val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(file).getElementsByTagName("string")
    return (0 until nodes.length).associate { i ->
        val item = nodes.item(i) as Element
        item.getAttribute("name") to item.textContent
    }
}

internal val defaults = strings("values")
internal val russian = strings("values-ru")

// Resolve the real resource files in plain JVM tests without an Android Context.
internal fun stringLookup(strings: Map<String, String>): (Int) -> String {
    val byId = R.string::class.java.fields.associate { it.getInt(null) to it.name }
    return { id -> strings.getValue(byId.getValue(id)) }
}

internal fun catalog(strings: Map<String, String>) = SampleCatalog(stringLookup(strings))

internal val testCatalog = catalog(defaults + russian)
internal val serverCatalog = CloudflareCatalog(stringLookup(defaults), "ru")
