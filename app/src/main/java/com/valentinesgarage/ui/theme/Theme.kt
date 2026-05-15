package com.valentinesgarage.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = GarageNavy,
    onPrimary = Color.White,
    primaryContainer = NavyDeep,
    onPrimaryContainer = Color.White,
    secondary = EngineOrange,
    onSecondary = Color.White,
    secondaryContainer = OrangePale,
    onSecondaryContainer = GarageNavy,
    background = WarmPearl,
    onBackground = GarageNavy,
    surface = Color.White,
    onSurface = GarageNavy,
    surfaceVariant = WarmPearl,
    onSurfaceVariant = GarageNavy,
    outline = NavyLight,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorPale,
    onErrorContainer = GarageNavy
)

@Composable
fun TrustTruckTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = TrustTruckTypography,
        content = content
    )
}
