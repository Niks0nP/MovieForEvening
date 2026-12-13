package com.niks0n.movieforevening

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppIdentityTest {
    @Test
    fun packageAndLauncherAreStable() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.niks0n.movieforevening", appContext.packageName)
        val launch = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        assertEquals(MainActivity::class.java.name, launch?.component?.className)
    }
}
