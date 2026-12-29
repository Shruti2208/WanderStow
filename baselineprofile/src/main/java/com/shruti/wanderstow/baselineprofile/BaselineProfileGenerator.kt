package com.shruti.wanderstow.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun startupAndJournalNavigation() = baselineProfileRule.collect(
        packageName = "com.shruti.wanderstow.benchmark",
    ) {
        pressHome()
        startActivityAndWait()

        val journal = checkNotNull(device.wait(Until.findObject(By.text("Journal")), 5_000)) {
            "Journal tab was unavailable"
        }
        journal.click()

        val trip = checkNotNull(device.wait(Until.findObject(By.text("Benchmark trip 01")), 5_000)) {
            "Restore the benchmark backup before collecting the profile"
        }
        trip.click()
        check(device.wait(Until.hasObject(By.text("Benchmark note 20")), 5_000)) {
            "Benchmark trip journal did not load"
        }
    }
}
