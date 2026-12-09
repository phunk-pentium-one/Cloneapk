package com.example.clone.gallery

import com.example.clone.model.MediaItem

object SelectedMediaManager {
    var selectedItems: List<MediaItem> = emptyList()

    fun consumeSelectedItems(): List<MediaItem> {
        val items = selectedItems
        selectedItems = emptyList()
        return items
    }
}
