package com.mfouad.almushaf.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import java.text.NumberFormat
import java.util.Locale

/** Formats a number with the digits of [locale] (Arabic-Indic in Arabic), without grouping. */
fun formatNumber(value: Int, locale: Locale): String =
    NumberFormat.getIntegerInstance(numberLocale(locale)).apply { isGroupingUsed = false }.format(value)

private val ArabicDigits: Locale = Locale.forLanguageTag("ar-u-nu-arab")

/**
 * Arabic always gets Arabic-Indic digits, as in the mushaf. Left to the platform, a bare "ar"
 * locale resolves to Western digits on some Android versions and Arabic-Indic on others.
 */
fun numberLocale(locale: Locale): Locale = if (locale.language == "ar") ArabicDigits else locale

@Composable
@ReadOnlyComposable
fun currentLocale(): Locale =
    ConfigurationCompat.getLocales(LocalConfiguration.current).get(0) ?: Locale.getDefault()

@Composable
@ReadOnlyComposable
fun localizedNumber(value: Int): String = formatNumber(value, currentLocale())

/** True when the UI language is Arabic. */
@Composable
@ReadOnlyComposable
fun isArabicUi(): Boolean = currentLocale().language == "ar"
