package dev.paritylens.demo

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Bugs planted on purpose, one per platform. */
data class Quirks(
    val extraSpaceAboveButton: Dp = 0.dp,
    val showPromoBanner: Boolean = true,
) {
    companion object {
        val None = Quirks()
    }
}

expect val platformQuirks: Quirks
