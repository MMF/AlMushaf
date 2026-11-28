package com.mfouad.almushaf.feature.reader

import android.content.Context
import android.provider.Settings

/** True when the system "remove animations" setting is on: the curl falls back to a plain slide. */
internal fun animationsRemoved(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
