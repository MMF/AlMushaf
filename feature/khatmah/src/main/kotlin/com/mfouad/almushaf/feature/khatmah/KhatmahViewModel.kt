package com.mfouad.almushaf.feature.khatmah

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.KhatmahRepository
import com.mfouad.almushaf.core.data.KhatmahStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object KhatmahRoute

@HiltViewModel
class KhatmahViewModel @Inject constructor(
    private val repository: KhatmahRepository,
) : ViewModel() {

    /** Null until the first load. */
    val khatmat: StateFlow<List<KhatmahStatus>?> =
        repository.all.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Id of a khatmah that has just been completed, to congratulate once. */
    private val _justCompleted = MutableStateFlow<Long?>(null)
    val justCompleted: StateFlow<Long?> = _justCompleted.asStateFlow()

    fun create(name: String, goalDays: Int) = viewModelScope.launch { repository.create(name, goalDays) }

    fun markPortionDone(id: Long) = viewModelScope.launch {
        repository.markPortionDone(id)
        announceIfFinished(id)
    }

    fun markReadTo(id: Long, page: Int) = viewModelScope.launch {
        repository.markReadTo(id, page)
        announceIfFinished(id)
    }

    private suspend fun announceIfFinished(id: Long) {
        if (repository.status(id)?.khatmah?.finished == true) _justCompleted.value = id
    }

    fun dismissCompletion() {
        _justCompleted.value = null
    }

    fun undo(id: Long) = viewModelScope.launch { repository.undoLast(id) }
    fun delete(id: Long) = viewModelScope.launch { repository.delete(id) }
}
