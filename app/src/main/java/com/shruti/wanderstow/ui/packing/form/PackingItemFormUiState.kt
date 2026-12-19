package com.shruti.wanderstow.ui.packing.form

internal data class PackingItemFormUiState(
    val isEditing: Boolean = false,
    val name: String = "",
    val quantityInput: String = "1",
    val showValidation: Boolean = false,
    val status: PackingItemFormStatus = PackingItemFormStatus.Editing,
) {
    val quantity: Int?
        get() = quantityInput.trim().toIntOrNull()?.takeIf { it >= 1 }

    val nameMissing: Boolean get() = showValidation && name.isBlank()
    val quantityInvalid: Boolean get() = showValidation && quantity == null
    val canEdit: Boolean
        get() = status == PackingItemFormStatus.Editing || status == PackingItemFormStatus.SaveFailed ||
            status == PackingItemFormStatus.DeleteFailed

    val isBusy: Boolean
        get() = status == PackingItemFormStatus.Saving || status == PackingItemFormStatus.Deleting
}
