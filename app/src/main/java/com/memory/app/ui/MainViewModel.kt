package com.memory.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.memory.app.MemoryApp
import com.memory.app.art.Photos
import com.memory.app.data.EventEntity
import com.memory.app.data.MemoryEntity
import com.memory.app.data.Settings
import com.memory.app.domain.EventInfo
import com.memory.app.domain.Occurrences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiState(
    val events: List<EventEntity> = emptyList(),
    val upcoming: List<EventInfo> = emptyList(),
    /** Không gồm mốc hằng ngày */
    val featured: List<EventInfo> = emptyList(),
    val memories: List<MemoryEntity> = emptyList(),
    val settings: Settings = Settings(),
    val loaded: Boolean = false,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as MemoryApp).repo

    val state: StateFlow<UiState> = combine(repo.eventsFlow, repo.memoriesFlow, repo.settingsFlow) { e, m, s ->
        UiState(e, Occurrences.upcoming(e), Occurrences.featured(e), m, s, true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState())

    init {
        viewModelScope.launch { repo.seedIfNeeded(); repo.cleanPhotos() }
    }

    fun saveEvent(e: EventEntity) = viewModelScope.launch { repo.saveEvent(e) }
    fun deleteEvent(e: EventEntity) = viewModelScope.launch { repo.deleteEvent(e) }
    fun saveMemory(m: MemoryEntity) = viewModelScope.launch { repo.saveMemory(m) }
    fun deleteMemory(m: MemoryEntity) = viewModelScope.launch { repo.deleteMemory(m) }
    fun setTheme(v: String) = viewModelScope.launch { repo.setTheme(v) }
    fun setSmall(v: Long) = viewModelScope.launch { repo.setSmall(v) }
    fun setTogether(v: Long) = viewModelScope.launch { repo.setTogether(v) }
    fun clearSamples() = viewModelScope.launch { repo.clearSamples() }
    fun refresh() = viewModelScope.launch { repo.changed() }

    suspend fun importPhoto(uri: Uri): String? = Photos.importPhoto(getApplication(), uri)
}
