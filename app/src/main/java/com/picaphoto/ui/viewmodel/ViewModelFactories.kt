package com.picaphoto.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.picaphoto.AppContainer

class AppViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(SearchViewModel::class.java) -> SearchViewModel(container) as T
        modelClass.isAssignableFrom(PhotosViewModel::class.java) -> PhotosViewModel(container) as T
        modelClass.isAssignableFrom(IndexingViewModel::class.java) -> IndexingViewModel(container) as T
        modelClass.isAssignableFrom(PeopleViewModel::class.java) -> PeopleViewModel(container) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

class PhotoViewerViewModelFactory(
    private val photoId: Long,
    private val container: AppContainer,
    private val scopedPhotoIds: List<Long>? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PhotoViewerViewModel::class.java)) {
            return PhotoViewerViewModel(photoId, container, scopedPhotoIds) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
