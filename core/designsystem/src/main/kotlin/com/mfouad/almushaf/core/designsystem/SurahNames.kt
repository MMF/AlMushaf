package com.mfouad.almushaf.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.mfouad.almushaf.core.model.Surah

/** Surah name in the UI language: Arabic name, or its Latin transliteration. */
@Composable
@ReadOnlyComposable
fun Surah.displayName(): String = if (isArabicUi()) nameArabic else nameLatin
