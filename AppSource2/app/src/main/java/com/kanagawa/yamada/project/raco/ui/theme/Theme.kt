/*
 * Project Raco - Performance and Gaming Optimization Suite
 * Copyright (C) 2026 Kanagawa Yamada <albert.wesley.dion@gmail.com>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.kanagawa.yamada.project.raco.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.toArgb

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

@Composable
fun ProjectRacoTheme(
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    seedColor: androidx.compose.ui.graphics.Color? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        seedColor != null -> {
            val seedArgb = seedColor.toArgb()

            // Adjust seed color to guarantee contrast against dark background
            var adjustedSeedArgb = seedArgb
            while (androidx.core.graphics.ColorUtils.calculateLuminance(adjustedSeedArgb) < 0.2) {
                adjustedSeedArgb = androidx.core.graphics.ColorUtils.blendARGB(adjustedSeedArgb, android.graphics.Color.WHITE, 0.1f)
            }
            val adjustedSeed = androidx.compose.ui.graphics.Color(adjustedSeedArgb)

            val isLightSeed = androidx.core.graphics.ColorUtils.calculateLuminance(adjustedSeedArgb) > 0.5
            val onSeedColor = if (isLightSeed) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White

            darkColorScheme(
                primary = adjustedSeed,
                onPrimary = onSeedColor,
                secondary = adjustedSeed.copy(alpha = 0.8f),
                onSecondary = onSeedColor,
                tertiary = adjustedSeed.copy(alpha = 0.6f),
                onTertiary = onSeedColor,
                background = androidx.compose.ui.graphics.Color(androidx.core.graphics.ColorUtils.blendARGB(android.graphics.Color.BLACK, seedArgb, 0.05f)),
                onBackground = androidx.compose.ui.graphics.Color.White,
                surface = androidx.compose.ui.graphics.Color(androidx.core.graphics.ColorUtils.blendARGB(android.graphics.Color.BLACK, seedArgb, 0.1f)),
                onSurface = androidx.compose.ui.graphics.Color.White,
                surfaceVariant = androidx.compose.ui.graphics.Color(androidx.core.graphics.ColorUtils.blendARGB(android.graphics.Color.BLACK, seedArgb, 0.15f)),
                onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFDDDDDD)
            )
        }
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            dynamicDarkColorScheme(context)
        }

        else -> DarkColorScheme
    }

    val finalColorScheme = colorScheme.copy(
        surface = colorScheme.surface.copy(alpha = 0.15f),
        surfaceVariant = colorScheme.surfaceVariant.copy(alpha = 0.25f)
    )

    MaterialTheme(
        colorScheme = finalColorScheme,
        typography = Typography,
        content = content
    )
}