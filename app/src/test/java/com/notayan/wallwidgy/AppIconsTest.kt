package com.notayan.wallwidgy

import androidx.compose.material.icons.Icons
import com.notayan.wallwidgy.ui.icons.*
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconsTest {
    @Test
    fun allAppIconsBuildValidVectors() {
        val icons = listOf(
            Icons.Filled.Autorenew,
            Icons.Outlined.Autorenew,
            Icons.AutoMirrored.Filled.Label,
            Icons.Filled.Apartment,
            Icons.Filled.AutoAwesome,
            Icons.Filled.Brush,
            Icons.Filled.DirectionsCar,
            Icons.Filled.InvertColors,
            Icons.Filled.Landscape,
            Icons.Filled.Memory,
            Icons.Filled.Minimize,
            Icons.AutoMirrored.Filled.HelpOutline,
            Icons.AutoMirrored.Filled.OpenInNew,
            Icons.Filled.Code,
            Icons.Filled.Download,
            Icons.Filled.Image,
            Icons.Filled.Link,
            Icons.Filled.Mail,
            Icons.Filled.Palette,
            Icons.Filled.Psychology,
            Icons.Filled.Schedule,
            Icons.Filled.Shield,
            Icons.Filled.Storage,
            Icons.Filled.SystemUpdate,
            Icons.Outlined.CalendarToday,
            Icons.Filled.Casino,
            Icons.Filled.Category,
            Icons.Outlined.Circle,
            Icons.Filled.Apps,
            Icons.Filled.Laptop,
            Icons.Filled.Smartphone,
            Icons.Filled.HighQuality,
            Icons.Filled.Save,
            Icons.Filled.StayCurrentPortrait,
            Icons.Outlined.Wallpaper
        )
        assertTrue(icons.all { it.root.size > 0 })
    }
}
