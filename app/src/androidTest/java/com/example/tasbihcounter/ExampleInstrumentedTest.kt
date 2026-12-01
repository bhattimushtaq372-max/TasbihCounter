package com.noor.tasbih

import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.noor.tasbih", appContext.packageName)
    }

    @Test
    fun mainScreenActionsOpenTheirSheetsAndTabs() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences("noor", Context.MODE_PRIVATE).edit().clear().commit()
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            onView(withId(R.id.btnTarget)).perform(scrollTo(), click())
            onView(withText("Set Target")).check(matches(isDisplayed()))
            onView(withId(R.id.btnCancel)).perform(click())

            onView(withText("+ New")).perform(click())
            onView(withText("New Zikr")).check(matches(isDisplayed()))
            onView(withId(R.id.btnCancel)).perform(click())

            onView(withId(R.id.tap)).perform(click())
            onView(withId(R.id.btnSave)).perform(scrollTo(), click())
            onView(withText("Save Tasbih")).check(matches(isDisplayed()))
            onView(withId(R.id.btnCancel)).perform(click())

            onView(withId(R.id.nav_calendar)).perform(click())
            onView(withId(R.id.cal)).check(matches(isDisplayed()))
            onView(withId(R.id.nav_birthdays)).perform(click())
            onView(withId(R.id.btnAdd)).perform(click())
            onView(withText("New Birthday")).check(matches(isDisplayed()))
            onView(withId(R.id.btnCancel)).perform(click())
        } finally {
            scenario.close()
        }
    }
}