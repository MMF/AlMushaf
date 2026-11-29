package com.mfouad.almushaf.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.ReadingStatsRepository
import com.mfouad.almushaf.core.model.ReadingSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val stats: ReadingStatsRepository,
) : ViewModel() {
    /** Null until the first read of the database. */
    val summary: StateFlow<ReadingSummary?> =
        stats.summary.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setGoal(minutes: Int) = viewModelScope.launch { stats.setGoal(minutes) }
    fun clear() = viewModelScope.launch { stats.clear() }
}
