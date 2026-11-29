package com.mfouad.almushaf.feature.onboarding

import kotlinx.serialization.Serializable

@Serializable
data object OnboardingRoute

/**
 * The welcome journey: a few pages on what the app offers. Shown once after the first-run
 * choices, and again whenever it is asked for from Settings ([replay]).
 */
@Serializable
data class JourneyRoute(val replay: Boolean = false)
