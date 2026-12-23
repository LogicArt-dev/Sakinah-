package com.logicart.sakinah.feature.athkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.athkar.AthkarCategory
import com.logicart.sakinah.core.athkar.AthkarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AthkarCategoriesViewModel @Inject constructor(
    private val repository: AthkarRepository
) : ViewModel() {

    val categories: List<AthkarCategory> = repository.getCategories()

    // Map of categoryId -> Pair(completed, total), only for categories that have saved progress.
    val progressByCategory: StateFlow<Map<String, Pair<Int, Int>>> =
        repository.observeAllProgress().map { allProgress ->
            val grouped = allProgress.groupBy { it.categoryId }
            val result = mutableMapOf<String, Pair<Int, Int>>()
            for (cat in categories) {
                val catProgress = grouped[cat.id].orEmpty()
                if (catProgress.isNotEmpty()) {
                    val completed = catProgress.count { it.completed }
                    val file = repository.getCategoryFile(cat)
                    result[cat.id] = completed to file.items.size
                }
            }
            result
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())
}
