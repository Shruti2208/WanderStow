package com.shruti.wanderstow.ui.packing

import com.shruti.wanderstow.packing.PackingListItem

internal sealed interface PackingListUiState {
    data object Loading : PackingListUiState

    data class Content(
        val items: List<PackingListItem>,
        val updateStatus: PackingListUpdateStatus = PackingListUpdateStatus.Idle,
    ) : PackingListUiState

    data object Unavailable : PackingListUiState
}
