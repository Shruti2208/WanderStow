package com.shruti.wanderstow

import android.app.Application
import com.shruti.wanderstow.trips.widget.NextTripWidget
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class WanderStowApplication : Application() {
    @Inject internal lateinit var nextTripWidget: NextTripWidget

    override fun onCreate() {
        super.onCreate()
        nextTripWidget.startObserving()
    }
}
