package com.logicart.sakinah.feature.athkar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.athkar.AthkarCategory
import com.logicart.sakinah.core.athkar.AthkarItem
import com.logicart.sakinah.core.athkar.AthkarRepository
import com.logicart.sakinah.core.data.db.AthkarProgressEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AthkarDetailViewModel @Inject constructor(
    private val repository: AthkarRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val categoryId: String = savedStateHandle.get<String>("categoryId").orEmpty()

    val category: AthkarCategory? = repository.getCategories()
        .firstOrNull { it.id == categoryId }

    val items: List<AthkarItem> = category?.let {
        repository.getCategoryFile(it).items
    }.orEmpty()

    val progress: StateFlow<Map<String, AthkarProgressEntity>> =
        repository.observeCategoryProgress(categoryId).map { list ->
            list.associateBy { it.itemId }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    fun incrementItem(item: AthkarItem) {
        viewModelScope.launch {
            repository.incrementItem(categoryId, item)
        }
    }

    fun resetItem(item: AthkarItem) {
        viewModelScope.launch {
            repository.resetItem(categoryId, item.id)
        }
    }
}
