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

package com.kanagawa.yamada.project.raco

import android.os.Build
import android.os.Bundle
import android.content.Intent
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.MaterialTheme
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.kanagawa.yamada.project.raco.ui.theme.ProjectRacoTheme
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

enum class ScreenState {
    CHECKING_ROOT, ROOT_NOTICE, NO_ROOT, HOME_SCREEN
}

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ── Auto Notch Detector / Full Screen Mode ──
        // Allow the app window to extend into the display cutout (notch) area.
        // Compose will handle the safe padding internally.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        // ── System bar icons follow the app's dark-only UI ──
        // The app content is always dark, even when the system is in light mode,
        // so the status bar / navigation bar must always use light-colored icons/buttons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val windowInsetsController = WindowInsetsControllerCompat(window, window.decorView)
        windowInsetsController.isAppearanceLightStatusBars = false
        windowInsetsController.isAppearanceLightNavigationBars = false

        setContent {
            val context = androidx.compose.ui.platform.LocalContext.current
            val sharedPrefs = context.getSharedPreferences("raco_app_config", android.content.Context.MODE_PRIVATE)
            var bgImagePath by remember { mutableStateOf("") }
            var bgUpdateTrigger by remember { mutableLongStateOf(sharedPrefs.getLong("bg_update_timestamp", 0L)) }
            var bgOpacity by remember { mutableFloatStateOf(0.3f) }
            var bgBlur by remember { mutableFloatStateOf(10f) }
            var adaptiveColor by remember { mutableStateOf<Color?>(null) }
            var isAdaptiveEnabled by remember { mutableStateOf(false) }
            
            var bannerPath by remember { mutableStateOf(sharedPrefs.getString("banner_image_path", "") ?: "") }
            var bannerUpdateTrigger by remember { mutableStateOf(sharedPrefs.getLong("banner_update_timestamp", 0L)) }
            var meshHue by remember { mutableFloatStateOf(sharedPrefs.getFloat("mesh_hue", 260f)) }
            var meshSat by remember { mutableFloatStateOf(sharedPrefs.getFloat("mesh_sat", 0.6f)) }
            var meshVal by remember { mutableFloatStateOf(sharedPrefs.getFloat("mesh_val", 0.96f)) }
            var meshEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("mesh_enabled", false)) }
            
            DisposableEffect(Unit) {
                bgImagePath = sharedPrefs.getString("background_image_path", "") ?: ""
                bgUpdateTrigger = sharedPrefs.getLong("bg_update_timestamp", 0L)
                bgOpacity = sharedPrefs.getFloat("bg_opacity", 0.3f)
                bgBlur = sharedPrefs.getFloat("bg_blur", 10f)
                isAdaptiveEnabled = sharedPrefs.getBoolean("adaptive_color_enabled", false)
                bannerPath = sharedPrefs.getString("banner_image_path", "") ?: ""
                bannerUpdateTrigger = sharedPrefs.getLong("banner_update_timestamp", 0L)
                meshHue = sharedPrefs.getFloat("mesh_hue", 260f)
                meshSat = sharedPrefs.getFloat("mesh_sat", 0.6f)
                meshVal = sharedPrefs.getFloat("mesh_val", 0.96f)
                meshEnabled = sharedPrefs.getBoolean("mesh_enabled", false)
                
                val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
                    when (key) {
                        "background_image_path" -> bgImagePath = prefs.getString(key, "") ?: ""
                        "bg_update_timestamp" -> bgUpdateTrigger = prefs.getLong(key, 0L)
                        "bg_opacity" -> bgOpacity = prefs.getFloat(key, 0.3f)
                        "bg_blur" -> bgBlur = prefs.getFloat(key, 10f)
                        "adaptive_color_enabled" -> isAdaptiveEnabled = prefs.getBoolean(key, false)
                        "banner_image_path" -> bannerPath = prefs.getString(key, "") ?: ""
                        "banner_update_timestamp" -> bannerUpdateTrigger = prefs.getLong(key, 0L)
                        "mesh_hue" -> meshHue = prefs.getFloat(key, 260f)
                        "mesh_sat" -> meshSat = prefs.getFloat(key, 0.6f)
                        "mesh_val" -> meshVal = prefs.getFloat(key, 0.96f)
                        "mesh_enabled" -> meshEnabled = prefs.getBoolean(key, false)
                    }
                }
                sharedPrefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose {
                    sharedPrefs.unregisterOnSharedPreferenceChangeListener(listener)
                }
            }
            
            LaunchedEffect(isAdaptiveEnabled, bannerPath, bannerUpdateTrigger) {
                if (isAdaptiveEnabled) {
                    withContext(Dispatchers.IO) {
                        try {
                            val bitmap = if (bannerPath.isNotEmpty() && java.io.File(bannerPath).exists()) {
                                android.graphics.BitmapFactory.decodeFile(bannerPath)
                            } else {
                                android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.banner)
                            }
                            if (bitmap != null) {
                                val palette = androidx.palette.graphics.Palette.from(bitmap).generate()
                                val bestColor = palette.lightVibrantSwatch?.rgb
                                    ?: palette.vibrantSwatch?.rgb
                                    ?: palette.lightMutedSwatch?.rgb
                                    ?: palette.dominantSwatch?.rgb
                                    ?: android.graphics.Color.GRAY
                                adaptiveColor = Color(bestColor)
                            } else {
                                adaptiveColor = null
                            }
                        } catch (e: Exception) {
                            adaptiveColor = null
                        }
                    }
                } else {
                    adaptiveColor = null
                }
            }

            ProjectRacoTheme(seedColor = adaptiveColor) {
                var currentScreen by remember { mutableStateOf(ScreenState.CHECKING_ROOT) }

                LaunchedEffect(Unit) {
                    // ── Step 1: Root check FIRST — user must grant before anything else ──
                    currentScreen = ScreenState.CHECKING_ROOT
                    val isRooted = checkRootAccess()
                    if (!isRooted) {
                        currentScreen = ScreenState.ROOT_NOTICE
                        return@LaunchedEffect
                    }

                    currentScreen = ScreenState.HOME_SCREEN
                }

                val baseBackground = if (meshEnabled) {
                    val colorEnd = Color.hsv(meshHue, meshSat * 0.5f, meshVal * 0.12f)
                    val colorMid = Color.hsv(meshHue, meshSat, meshVal * 0.25f)
                    Modifier.background(
                        Brush.linearGradient(
                            colors = listOf(
                                colorEnd,
                                colorMid,
                                colorEnd
                            )
                        )
                    )
                } else {
                    Modifier.background(MaterialTheme.colorScheme.background)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(baseBackground)
                ) {
                    if (bgImagePath.isNotEmpty() && java.io.File(bgImagePath).exists()) {
                        coil.compose.AsyncImage(
                            model = coil.request.ImageRequest.Builder(context)
                                .data(java.io.File(bgImagePath))
                                .memoryCacheKey("$bgImagePath-$bgUpdateTrigger")
                                .build(),
                            contentDescription = "Background",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(bgOpacity)
                                .blur(bgBlur.dp)
                        )
                    }
                    
                    if (meshEnabled) {
                        val color1 = Color.hsv(meshHue, meshSat, meshVal)
                        val color2 = Color.hsv((meshHue - 40f + 360f) % 360f, (meshSat + 0.1f).coerceAtMost(1f), meshVal)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            color1.copy(alpha = 0.3f),
                                            Color.Transparent
                                        ),
                                        center = androidx.compose.ui.geometry.Offset(100f, 200f),
                                        radius = 800f
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            color2.copy(alpha = 0.25f),
                                            Color.Transparent
                                        ),
                                        center = androidx.compose.ui.geometry.Offset(800f, 1500f),
                                        radius = 1000f
                                    )
                                )
                        )
                    }

                    androidx.compose.animation.Crossfade(
                        targetState = currentScreen,
                        label = "Screen Transition",
                        animationSpec = androidx.compose.animation.core.tween(durationMillis = 600)
                    ) { targetScreen ->
                        when (targetScreen) {
                            ScreenState.CHECKING_ROOT -> { /* Black screen while checking */ }

                            ScreenState.ROOT_NOTICE,
                            ScreenState.NO_ROOT -> {
                                // Root Notice screen — upgraded from the original NO_ROOT state.
                                // Informs the user to grant root via their root manager, then restart.
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.padding(32.dp)
                                    ) {
                                        Text("🔐", style = MaterialTheme.typography.displayLarge)
                                        Text(
                                            "Root Access Required",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            "Project Raco requires root access to function.\n" +
                                            "Please grant root permission via your root manager (Magisk / KernelSU / APatch), then restart the app.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            ScreenState.HOME_SCREEN -> {
                                RacoApp()
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun checkRootAccess(): Boolean = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val isRooted = process.waitFor() == 0
            if (isRooted) {
                // Grant SYSTEM_ALERT_WINDOW permission for the game overlay service
                val cmd = "appops set com.kanagawa.yamada.project.raco SYSTEM_ALERT_WINDOW allow ; appops set com.kanagawa.yamada.project.raco GET_USAGE_STATS allow"
                Runtime.getRuntime().exec(arrayOf("su", "-c", cmd)).waitFor()
            }
            isRooted
        } catch (e: Exception) {
            false
        }
    }
}