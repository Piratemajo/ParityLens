package dev.paritylens.studio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import dev.paritylens.core.DeviceInfo
import dev.paritylens.studio.i18n.EnglishStrings
import dev.paritylens.studio.i18n.Strings

val LocalStrings = staticCompositionLocalOf<Strings> { EnglishStrings }

@Composable
@ReadOnlyComposable
internal fun DeviceInfo.localizedLabel(): String = "$name · ${LocalStrings.current.platform(platform)}"
