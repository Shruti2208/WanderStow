package com.shruti.wanderstow.ui.trips.form

import android.text.format.DateFormat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.compose.material3.R as MaterialR

@RunWith(AndroidJUnit4::class)
class TripFormDatePickerTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun newTripPickersEnforceDateLimitsAndClearAnEndDateEqualToTheNewStart() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val locale = context.resources.configuration.locales[0]
        val dateFormat = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMMEEEEd"), locale)
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val start = today.plusMonths(1).withDayOfMonth(5)
        val previousMonth = context.getString(MaterialR.string.m3c_date_picker_switch_to_previous_month)
        val nextMonth = context.getString(MaterialR.string.m3c_date_picker_switch_to_next_month)
        val useDate = context.getString(R.string.create_trip_use_date)

        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText(context.getString(R.string.trips_new_trip)).performClick()
            compose.onNodeWithText(context.getString(R.string.create_trip_start)).performScrollTo().performClick()

            if (yesterday.year != today.year) {
                compose.onNodeWithContentDescription(previousMonth).assertIsNotEnabled()
            } else {
                if (yesterday.month != today.month) {
                    compose.onNodeWithContentDescription(previousMonth).performClick()
                }
                compose.onNodeWithText(dateFormat.format(yesterday), substring = true).assertIsNotEnabled()
                if (yesterday.month != today.month) {
                    compose.onNodeWithContentDescription(nextMonth).performClick()
                }
            }
            compose.onNodeWithContentDescription(nextMonth).performClick()
            compose.onNodeWithText(dateFormat.format(start), substring = true).performClick()
            compose.onNodeWithText(useDate).performClick()

            compose.onNodeWithText(context.getString(R.string.create_trip_end)).performScrollTo().performClick()
            compose.onNodeWithText(dateFormat.format(start.minusDays(1)), substring = true).assertIsNotEnabled()
            compose.onNodeWithText(dateFormat.format(start), substring = true).assertIsNotEnabled()
            val end = start.plusDays(1)
            compose.onNodeWithText(dateFormat.format(end), substring = true).performClick()
            compose.onNodeWithText(useDate).performClick()

            val fieldFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
            val startLabel = context.getString(R.string.create_trip_start)
            val endLabel = context.getString(R.string.create_trip_end)
            compose.onNodeWithText(context.getString(R.string.create_trip_date_value, endLabel, fieldFormat.format(end)))
                .assertIsDisplayed()
            compose.onNodeWithText(context.getString(R.string.create_trip_date_value, startLabel, fieldFormat.format(start)))
                .performScrollTo().performClick()
            compose.onNodeWithText(dateFormat.format(end), substring = true).performClick()
            compose.onNodeWithText(useDate).performClick()
            compose.onNodeWithText(endLabel).assertIsDisplayed()
        }
    }
}
