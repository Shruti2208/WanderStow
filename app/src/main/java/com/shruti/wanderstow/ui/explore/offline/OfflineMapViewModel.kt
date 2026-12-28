package com.shruti.wanderstow.ui.explore.offline

import androidx.lifecycle.ViewModel
import com.shruti.wanderstow.maps.OfflineMapRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
internal class OfflineMapViewModel @Inject constructor(
    private val repository: OfflineMapRepository,
) : ViewModel() {
    val status = repository.status

    fun load() = repository.load()
    fun download() = repository.download()
    fun pause() = repository.pause()
}
