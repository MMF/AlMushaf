package com.mfouad.almushaf.feature.plans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.audio.PlaylistPlayer
import com.mfouad.almushaf.core.data.PlanOverview
import com.mfouad.almushaf.core.data.PlanRepository
import com.mfouad.almushaf.core.model.PlanState
import com.mfouad.almushaf.core.reminders.PlanManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable data class PlanRoute(val planId: String)
@Serializable data class CarModeRoute(val sleep: Boolean = false)

/** The ready-made plans: what each is, whether it is running, and how it is going. */
@HiltViewModel
class PlansViewModel @Inject constructor(
    private val plans: PlanRepository,
    private val manager: PlanManager,
    private val playlist: PlaylistPlayer,
) : ViewModel() {
    val overview: StateFlow<List<PlanOverview>> = plans.overview.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // The second khatmah of a two-khatmat Ramadan starts when the first is finished.
        viewModelScope.launch { plans.continueRamadan() }
    }

    fun enable(planId: String) = viewModelScope.launch { manager.enable(planId) }
    fun update(state: PlanState) = viewModelScope.launch { manager.update(state) }
    fun setPaused(planId: String, paused: Boolean) = viewModelScope.launch { manager.setPaused(planId, paused) }
    fun remove(planId: String) = viewModelScope.launch { manager.remove(planId) }

    fun listen(planId: String) = playlist.playPlan(planId)

    /** The page a plan's reading starts on, for opening the mushaf there. */
    suspend fun readingPage(planId: String): Int? = plans.readingPage(planId)
}
