package com.logicart.sakinah.feature.quran

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.quran.QuranSurah
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class QuranJuzListViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _surahsByNumber = MutableStateFlow<Map<Int, QuranSurah>>(emptyMap())
    val surahsByNumber: StateFlow<Map<Int, QuranSurah>> = _surahsByNumber.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching { QuranDataLoader.loadAll(appContext).associateBy { it.number } }
                    .getOrDefault(emptyMap())
            }
            _surahsByNumber.value = loaded
        }
    }
}
