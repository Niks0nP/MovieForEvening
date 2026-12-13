package com.niks0n.movieforevening.testing

import androidx.annotation.StringRes
import androidx.test.platform.app.InstrumentationRegistry

internal val targetResources get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

internal fun text(@StringRes id: Int, vararg args: Any) = targetResources.getString(id, *args)
