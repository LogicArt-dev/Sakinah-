package com.logicart.sakinah.core.prayer

import androidx.annotation.StringRes
import com.batoulapps.adhan.Madhab
import com.logicart.sakinah.R

enum class AsrMadhab(@StringRes val displayNameRes: Int) {
    SHAFI(R.string.madhab_shafi),
    HANAFI(R.string.madhab_hanafi);

    fun toAdhanMadhab(): Madhab = when (this) {
        SHAFI -> Madhab.SHAFI
        HANAFI -> Madhab.HANAFI
    }
}
