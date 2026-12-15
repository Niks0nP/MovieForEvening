package com.niks0n.movieforevening.testing

import androidx.annotation.StringRes
import androidx.test.platform.app.InstrumentationRegistry
import com.niks0n.movieforevening.data.local.LocalStore
import org.junit.rules.ExternalResource

internal val targetResources get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

internal fun text(@StringRes id: Int, vararg args: Any) = targetResources.getString(id, *args)

/** Set the source before MainActivity is created and restore the previous choice afterwards. */
class CatalogRule(private val online: Boolean? = null) : ExternalResource() {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences get() = context.getSharedPreferences("glyanem", android.content.Context.MODE_PRIVATE)
    private var previous: Boolean? = null

    override fun before() {
        previous = if (preferences.contains("onlineCatalog")) LocalStore(context).online else null
        setSource(online)
    }

    override fun after() = setSource(previous)

    private fun setSource(value: Boolean?) {
        if (value == null) preferences.edit().remove("onlineCatalog").apply()
        else LocalStore(context).online = value
    }
}
