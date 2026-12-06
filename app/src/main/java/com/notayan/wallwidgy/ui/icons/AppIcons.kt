package com.notayan.wallwidgy.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private fun materialVector(
    name: String,
    pathData: String,
    autoMirror: Boolean = false
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror
).addPath(
    pathData = addPathNodes(pathData),
    fill = SolidColor(Color.Black)
).build()

private var _filled_Autorenew: ImageVector? = null
val Icons.Filled.Autorenew: ImageVector
    get() = _filled_Autorenew ?: materialVector("Filled.Autorenew", "M12,6v3l4,-4l-4,-4v3c-4.42,0,-8,3.58,-8,8c0,1.57,0.46,3.03,1.24,4.26L6.7,14.8c-0.45,-0.83,-0.7,-1.79,-0.7,-2.8c0,-3.31,2.69,-6,6,-6ZM18.76,7.74L17.3,9.2c0.44,0.84,0.7,1.79,0.7,2.8c0,3.31,-2.69,6,-6,6v-3l-4,4l4,4v-3c4.42,0,8,-3.58,8,-8c0,-1.57,-0.46,-3.03,-1.24,-4.26Z", autoMirror = false).also { _filled_Autorenew = it }

private var _outlined_Autorenew: ImageVector? = null
val Icons.Outlined.Autorenew: ImageVector
    get() = _outlined_Autorenew ?: materialVector("Outlined.Autorenew", "M12,6v3l4,-4l-4,-4v3c-4.42,0,-8,3.58,-8,8c0,1.57,0.46,3.03,1.24,4.26L6.7,14.8c-0.45,-0.83,-0.7,-1.79,-0.7,-2.8c0,-3.31,2.69,-6,6,-6ZM18.76,7.74L17.3,9.2c0.44,0.84,0.7,1.79,0.7,2.8c0,3.31,-2.69,6,-6,6v-3l-4,4l4,4v-3c4.42,0,8,-3.58,8,-8c0,-1.57,-0.46,-3.03,-1.24,-4.26Z", autoMirror = false).also { _outlined_Autorenew = it }

private var _automirrored_filled_Label: ImageVector? = null
val Icons.AutoMirrored.Filled.Label: ImageVector
    get() = _automirrored_filled_Label ?: materialVector("AutoMirrored.Filled.Label", "M17.63,5.84C17.27,5.33,16.67,5,16,5L5,5.01C3.9,5.01,3,5.9,3,7v10c0,1.1,0.9,1.99,2,1.99L16,19c0.67,0,1.27,-0.33,1.63,-0.84L22,12l-4.37,-6.16Z", autoMirror = true).also { _automirrored_filled_Label = it }

private var _filled_Apartment: ImageVector? = null
val Icons.Filled.Apartment: ImageVector
    get() = _filled_Apartment ?: materialVector("Filled.Apartment", "M17,11V3H7v4H3v14h8v-4h2v4h8V11H17ZM7,19H5v-2h2V19ZM7,15H5v-2h2V15ZM7,11H5V9h2V11ZM11,15H9v-2h2V15ZM11,11H9V9h2V11ZM11,7H9V5h2V7ZM15,15h-2v-2h2V15ZM15,11h-2V9h2V11ZM15,7h-2V5h2V7ZM19,19h-2v-2h2V19ZM19,15h-2v-2h2V15Z", autoMirror = false).also { _filled_Apartment = it }

private var _filled_AutoAwesome: ImageVector? = null
val Icons.Filled.AutoAwesome: ImageVector
    get() = _filled_AutoAwesome ?: materialVector("Filled.AutoAwesome", "M19,9l1.25,-2.75L23,5l-2.75,-1.25L19,1l-1.25,2.75L15,5l2.75,1.25L19,9ZM11.5,9.5L9,4L6.5,9.5L1,12l5.5,2.5L9,20l2.5,-5.5L17,12l-5.5,-2.5ZM19,15l-1.25,2.75L15,19l2.75,1.25L19,23l1.25,-2.75L23,19l-2.75,-1.25L19,15Z", autoMirror = false).also { _filled_AutoAwesome = it }

private var _filled_Brush: ImageVector? = null
val Icons.Filled.Brush: ImageVector
    get() = _filled_Brush ?: materialVector("Filled.Brush", "M7,14c-1.66,0,-3,1.34,-3,3c0,1.31,-1.16,2,-2,2c0.92,1.22,2.49,2,4,2c2.21,0,4,-1.79,4,-4c0,-1.66,-1.34,-3,-3,-3ZM20.71,4.63l-1.34,-1.34c-0.39,-0.39,-1.02,-0.39,-1.41,0L9,12.25L11.75,15l8.96,-8.96c0.39,-0.39,0.39,-1.02,0,-1.41Z", autoMirror = false).also { _filled_Brush = it }

private var _filled_DirectionsCar: ImageVector? = null
val Icons.Filled.DirectionsCar: ImageVector
    get() = _filled_DirectionsCar ?: materialVector("Filled.DirectionsCar", "M18.92,6.01C18.72,5.42,18.16,5,17.5,5h-11c-0.66,0,-1.21,0.42,-1.42,1.01L3,12v8c0,0.55,0.45,1,1,1h1c0.55,0,1,-0.45,1,-1v-1h12v1c0,0.55,0.45,1,1,1h1c0.55,0,1,-0.45,1,-1v-8l-2.08,-5.99ZM6.5,16c-0.83,0,-1.5,-0.67,-1.5,-1.5S5.67,13,6.5,13s1.5,0.67,1.5,1.5S7.33,16,6.5,16ZM17.5,16c-0.83,0,-1.5,-0.67,-1.5,-1.5s0.67,-1.5,1.5,-1.5s1.5,0.67,1.5,1.5s-0.67,1.5,-1.5,1.5ZM5,11l1.5,-4.5h11L19,11L5,11Z", autoMirror = false).also { _filled_DirectionsCar = it }

private var _filled_InvertColors: ImageVector? = null
val Icons.Filled.InvertColors: ImageVector
    get() = _filled_InvertColors ?: materialVector("Filled.InvertColors", "M12,4.81L12,19c-3.31,0,-6,-2.63,-6,-5.87c0,-1.56,0.62,-3.03,1.75,-4.14L12,4.81M6.35,7.56L6.35,7.56C4.9,8.99,4,10.96,4,13.13C4,17.48,7.58,21,12,21c4.42,0,8,-3.52,8,-7.87c0,-2.17,-0.9,-4.14,-2.35,-5.57l0,0L12,2L6.35,7.56Z", autoMirror = false).also { _filled_InvertColors = it }

private var _filled_Landscape: ImageVector? = null
val Icons.Filled.Landscape: ImageVector
    get() = _filled_Landscape ?: materialVector("Filled.Landscape", "M14,6l-3.75,5l2.85,3.8l-1.6,1.2C9.81,13.75,7,10,7,10l-6,8h22L14,6Z", autoMirror = false).also { _filled_Landscape = it }

private var _filled_Memory: ImageVector? = null
val Icons.Filled.Memory: ImageVector
    get() = _filled_Memory ?: materialVector("Filled.Memory", "M15,9L9,9v6h6L15,9ZM13,13h-2v-2h2v2ZM21,11L21,9h-2L19,7c0,-1.1,-0.9,-2,-2,-2h-2L15,3h-2v2h-2L11,3L9,3v2L7,5c-1.1,0,-2,0.9,-2,2v2L3,9v2h2v2L3,13v2h2v2c0,1.1,0.9,2,2,2h2v2h2v-2h2v2h2v-2h2c1.1,0,2,-0.9,2,-2v-2h2v-2h-2v-2h2ZM17,17L7,17L7,7h10v10Z", autoMirror = false).also { _filled_Memory = it }

private var _filled_Minimize: ImageVector? = null
val Icons.Filled.Minimize: ImageVector
    get() = _filled_Minimize ?: materialVector("Filled.Minimize", "M6,19h12v2H6Z", autoMirror = false).also { _filled_Minimize = it }

private var _automirrored_filled_HelpOutline: ImageVector? = null
val Icons.AutoMirrored.Filled.HelpOutline: ImageVector
    get() = _automirrored_filled_HelpOutline ?: materialVector("AutoMirrored.Filled.HelpOutline", "M11,18h2v-2h-2v2ZM12,2C6.48,2,2,6.48,2,12s4.48,10,10,10s10,-4.48,10,-10S17.52,2,12,2ZM12,20c-4.41,0,-8,-3.59,-8,-8s3.59,-8,8,-8s8,3.59,8,8s-3.59,8,-8,8ZM12,6c-2.21,0,-4,1.79,-4,4h2c0,-1.1,0.9,-2,2,-2s2,0.9,2,2c0,2,-3,1.75,-3,5h2c0,-2.25,3,-2.5,3,-5c0,-2.21,-1.79,-4,-4,-4Z", autoMirror = true).also { _automirrored_filled_HelpOutline = it }

private var _automirrored_filled_OpenInNew: ImageVector? = null
val Icons.AutoMirrored.Filled.OpenInNew: ImageVector
    get() = _automirrored_filled_OpenInNew ?: materialVector("AutoMirrored.Filled.OpenInNew", "M19,19H5V5h7V3H5c-1.11,0,-2,0.9,-2,2v14c0,1.1,0.89,2,2,2h14c1.1,0,2,-0.9,2,-2v-7h-2v7ZM14,3v2h3.59l-9.83,9.83l1.41,1.41L19,6.41V10h2V3h-7Z", autoMirror = true).also { _automirrored_filled_OpenInNew = it }

private var _filled_Code: ImageVector? = null
val Icons.Filled.Code: ImageVector
    get() = _filled_Code ?: materialVector("Filled.Code", "M9.4,16.6L4.8,12l4.6,-4.6L8,6l-6,6l6,6l1.4,-1.4ZM14.6,16.6l4.6,-4.6l-4.6,-4.6L16,6l6,6l-6,6l-1.4,-1.4Z", autoMirror = false).also { _filled_Code = it }

private var _filled_Download: ImageVector? = null
val Icons.Filled.Download: ImageVector
    get() = _filled_Download ?: materialVector("Filled.Download", "M5,20h14v-2H5V20ZM19,9h-4V3H9v6H5l7,7L19,9Z", autoMirror = false).also { _filled_Download = it }

private var _filled_Image: ImageVector? = null
val Icons.Filled.Image: ImageVector
    get() = _filled_Image ?: materialVector("Filled.Image", "M21,19V5c0,-1.1,-0.9,-2,-2,-2H5c-1.1,0,-2,0.9,-2,2v14c0,1.1,0.9,2,2,2h14c1.1,0,2,-0.9,2,-2ZM8.5,13.5l2.5,3.01L14.5,12l4.5,6H5l3.5,-4.5Z", autoMirror = false).also { _filled_Image = it }

private var _filled_Link: ImageVector? = null
val Icons.Filled.Link: ImageVector
    get() = _filled_Link ?: materialVector("Filled.Link", "M3.9,12c0,-1.71,1.39,-3.1,3.1,-3.1h4L11,7L7,7c-2.76,0,-5,2.24,-5,5s2.24,5,5,5h4v-1.9L7,15.1c-1.71,0,-3.1,-1.39,-3.1,-3.1ZM8,13h8v-2L8,11v2ZM17,7h-4v1.9h4c1.71,0,3.1,1.39,3.1,3.1s-1.39,3.1,-3.1,3.1h-4L13,17h4c2.76,0,5,-2.24,5,-5s-2.24,-5,-5,-5Z", autoMirror = false).also { _filled_Link = it }

private var _filled_Mail: ImageVector? = null
val Icons.Filled.Mail: ImageVector
    get() = _filled_Mail ?: materialVector("Filled.Mail", "M20,4L4,4c-1.1,0,-1.99,0.9,-1.99,2L2,18c0,1.1,0.9,2,2,2h16c1.1,0,2,-0.9,2,-2L22,6c0,-1.1,-0.9,-2,-2,-2ZM20,8l-8,5l-8,-5L4,6l8,5l8,-5v2Z", autoMirror = false).also { _filled_Mail = it }

private var _filled_Palette: ImageVector? = null
val Icons.Filled.Palette: ImageVector
    get() = _filled_Palette ?: materialVector("Filled.Palette", "M12,2C6.49,2,2,6.49,2,12s4.49,10,10,10c1.38,0,2.5,-1.12,2.5,-2.5c0,-0.61,-0.23,-1.2,-0.64,-1.67c-0.08,-0.1,-0.13,-0.21,-0.13,-0.33c0,-0.28,0.22,-0.5,0.5,-0.5H16c3.31,0,6,-2.69,6,-6C22,6.04,17.51,2,12,2ZM17.5,13c-0.83,0,-1.5,-0.67,-1.5,-1.5c0,-0.83,0.67,-1.5,1.5,-1.5s1.5,0.67,1.5,1.5C19,12.33,18.33,13,17.5,13ZM14.5,9C13.67,9,13,8.33,13,7.5C13,6.67,13.67,6,14.5,6S16,6.67,16,7.5C16,8.33,15.33,9,14.5,9ZM5,11.5C5,10.67,5.67,10,6.5,10S8,10.67,8,11.5C8,12.33,7.33,13,6.5,13S5,12.33,5,11.5ZM11,7.5C11,8.33,10.33,9,9.5,9S8,8.33,8,7.5C8,6.67,8.67,6,9.5,6S11,6.67,11,7.5Z", autoMirror = false).also { _filled_Palette = it }

private var _filled_Psychology: ImageVector? = null
val Icons.Filled.Psychology: ImageVector
    get() = _filled_Psychology ?: materialVector("Filled.Psychology", "M13,8.57c-0.79,0,-1.43,0.64,-1.43,1.43s0.64,1.43,1.43,1.43s1.43,-0.64,1.43,-1.43S13.79,8.57,13,8.57ZM13,3C9.25,3,6.2,5.94,6.02,9.64L4.1,12.2C3.85,12.53,4.09,13,4.5,13H6v3c0,1.1,0.9,2,2,2h1v3h7v-4.68c2.36,-1.12,4,-3.53,4,-6.32C20,6.13,16.87,3,13,3ZM16,10c0,0.13,-0.01,0.26,-0.02,0.39l0.83,0.66c0.08,0.06,0.1,0.16,0.05,0.25l-0.8,1.39c-0.05,0.09,-0.16,0.12,-0.24,0.09l-0.99,-0.4c-0.21,0.16,-0.43,0.29,-0.67,0.39L14,13.83c-0.01,0.1,-0.1,0.17,-0.2,0.17h-1.6c-0.1,0,-0.18,-0.07,-0.2,-0.17l-0.15,-1.06c-0.25,-0.1,-0.47,-0.23,-0.68,-0.39l-0.99,0.4c-0.09,0.03,-0.2,0,-0.25,-0.09l-0.8,-1.39c-0.05,-0.08,-0.03,-0.19,0.05,-0.25l0.84,-0.66C10.01,10.26,10,10.13,10,10c0,-0.13,0.02,-0.27,0.04,-0.39L9.19,8.95c-0.08,-0.06,-0.1,-0.16,-0.05,-0.26l0.8,-1.38c0.05,-0.09,0.15,-0.12,0.24,-0.09l1,0.4c0.2,-0.15,0.43,-0.29,0.67,-0.39l0.15,-1.06C12.02,6.07,12.1,6,12.2,6h1.6c0.1,0,0.18,0.07,0.2,0.17l0.15,1.06c0.24,0.1,0.46,0.23,0.67,0.39l1,-0.4c0.09,-0.03,0.2,0,0.24,0.09l0.8,1.38c0.05,0.09,0.03,0.2,-0.05,0.26l-0.85,0.66C15.99,9.73,16,9.86,16,10Z", autoMirror = false).also { _filled_Psychology = it }

private var _filled_Schedule: ImageVector? = null
val Icons.Filled.Schedule: ImageVector
    get() = _filled_Schedule ?: materialVector("Filled.Schedule", "M11.99,2C6.47,2,2,6.48,2,12s4.47,10,9.99,10C17.52,22,22,17.52,22,12S17.52,2,11.99,2ZM12,20c-4.42,0,-8,-3.58,-8,-8s3.58,-8,8,-8s8,3.58,8,8s-3.58,8,-8,8ZM12.5,7H11v6l5.25,3.15l0.75,-1.23l-4.5,-2.67Z", autoMirror = false).also { _filled_Schedule = it }

private var _filled_Shield: ImageVector? = null
val Icons.Filled.Shield: ImageVector
    get() = _filled_Shield ?: materialVector("Filled.Shield", "M12,1L3,5v6c0,5.55,3.84,10.74,9,12c5.16,-1.26,9,-6.45,9,-12V5l-9,-4Z", autoMirror = false).also { _filled_Shield = it }

private var _filled_Storage: ImageVector? = null
val Icons.Filled.Storage: ImageVector
    get() = _filled_Storage ?: materialVector("Filled.Storage", "M2,20h20v-4L2,16v4ZM4,17h2v2L4,19v-2ZM2,4v4h20L22,4L2,4ZM6,7L4,7L4,5h2v2ZM2,14h20v-4L2,10v4ZM4,11h2v2L4,13v-2Z", autoMirror = false).also { _filled_Storage = it }

private var _filled_SystemUpdate: ImageVector? = null
val Icons.Filled.SystemUpdate: ImageVector
    get() = _filled_SystemUpdate ?: materialVector("Filled.SystemUpdate", "M17,1.01L7,1c-1.1,0,-2,0.9,-2,2v18c0,1.1,0.9,2,2,2h10c1.1,0,2,-0.9,2,-2L19,3c0,-1.1,-0.9,-1.99,-2,-1.99ZM17,19L7,19L7,5h10v14ZM16,13h-3L13,8h-2v5L8,13l4,4l4,-4Z", autoMirror = false).also { _filled_SystemUpdate = it }

private var _outlined_CalendarToday: ImageVector? = null
val Icons.Outlined.CalendarToday: ImageVector
    get() = _outlined_CalendarToday ?: materialVector("Outlined.CalendarToday", "M20,3h-1L19,1h-2v2L7,3L7,1L5,1v2L4,3c-1.1,0,-2,0.9,-2,2v16c0,1.1,0.9,2,2,2h16c1.1,0,2,-0.9,2,-2L22,5c0,-1.1,-0.9,-2,-2,-2ZM20,21L4,21L4,10h16v11ZM20,8L4,8L4,5h16v3Z", autoMirror = false).also { _outlined_CalendarToday = it }

private var _filled_Casino: ImageVector? = null
val Icons.Filled.Casino: ImageVector
    get() = _filled_Casino ?: materialVector("Filled.Casino", "M19,3L5,3c-1.1,0,-2,0.9,-2,2v14c0,1.1,0.9,2,2,2h14c1.1,0,2,-0.9,2,-2L21,5c0,-1.1,-0.9,-2,-2,-2ZM7.5,18c-0.83,0,-1.5,-0.67,-1.5,-1.5S6.67,15,7.5,15s1.5,0.67,1.5,1.5S8.33,18,7.5,18ZM7.5,9C6.67,9,6,8.33,6,7.5S6.67,6,7.5,6S9,6.67,9,7.5S8.33,9,7.5,9ZM12,13.5c-0.83,0,-1.5,-0.67,-1.5,-1.5s0.67,-1.5,1.5,-1.5s1.5,0.67,1.5,1.5s-0.67,1.5,-1.5,1.5ZM16.5,18c-0.83,0,-1.5,-0.67,-1.5,-1.5s0.67,-1.5,1.5,-1.5s1.5,0.67,1.5,1.5s-0.67,1.5,-1.5,1.5ZM16.5,9c-0.83,0,-1.5,-0.67,-1.5,-1.5S15.67,6,16.5,6s1.5,0.67,1.5,1.5S17.33,9,16.5,9Z", autoMirror = false).also { _filled_Casino = it }

private var _filled_Category: ImageVector? = null
val Icons.Filled.Category: ImageVector
    get() = _filled_Category ?: materialVector("Filled.Category", "M12,2l-5.5,9h11ZM17.5,17.5m-4.5,0a4.5,4.5,0,1,1,9,0a4.5,4.5,0,1,1,-9,0M3,13.5h8v8H3Z", autoMirror = false).also { _filled_Category = it }

private var _outlined_Circle: ImageVector? = null
val Icons.Outlined.Circle: ImageVector
    get() = _outlined_Circle ?: materialVector("Outlined.Circle", "M12,2C6.47,2,2,6.47,2,12c0,5.53,4.47,10,10,10s10,-4.47,10,-10C22,6.47,17.53,2,12,2ZM12,20c-4.42,0,-8,-3.58,-8,-8c0,-4.42,3.58,-8,8,-8s8,3.58,8,8C20,16.42,16.42,20,12,20Z", autoMirror = false).also { _outlined_Circle = it }

private var _filled_Apps: ImageVector? = null
val Icons.Filled.Apps: ImageVector
    get() = _filled_Apps ?: materialVector("Filled.Apps", "M4,8h4L8,4L4,4v4ZM10,20h4v-4h-4v4ZM4,20h4v-4L4,16v4ZM4,14h4v-4L4,10v4ZM10,14h4v-4h-4v4ZM16,4v4h4L20,4h-4ZM10,8h4L14,4h-4v4ZM16,14h4v-4h-4v4ZM16,20h4v-4h-4v4Z", autoMirror = false).also { _filled_Apps = it }

private var _filled_Laptop: ImageVector? = null
val Icons.Filled.Laptop: ImageVector
    get() = _filled_Laptop ?: materialVector("Filled.Laptop", "M20,18c1.1,0,2,-0.9,2,-2V6c0,-1.1,-0.9,-2,-2,-2H4C2.9,4,2,4.9,2,6v10c0,1.1,0.9,2,2,2H0v2h24v-2H20ZM4,6h16v10H4V6Z", autoMirror = false).also { _filled_Laptop = it }

private var _filled_Smartphone: ImageVector? = null
val Icons.Filled.Smartphone: ImageVector
    get() = _filled_Smartphone ?: materialVector("Filled.Smartphone", "M17,1.01L7,1c-1.1,0,-2,0.9,-2,2v18c0,1.1,0.9,2,2,2h10c1.1,0,2,-0.9,2,-2V3c0,-1.1,-0.9,-1.99,-2,-1.99ZM17,19H7V5h10v14Z", autoMirror = false).also { _filled_Smartphone = it }

private var _filled_HighQuality: ImageVector? = null
val Icons.Filled.HighQuality: ImageVector
    get() = _filled_HighQuality ?: materialVector("Filled.HighQuality", "M19,4L5,4c-1.11,0,-2,0.9,-2,2v12c0,1.1,0.89,2,2,2h14c1.1,0,2,-0.9,2,-2L21,6c0,-1.1,-0.9,-2,-2,-2ZM11,15L9.5,15v-2h-2v2L6,15L6,9h1.5v2.5h2L9.5,9L11,9v6ZM18,14c0,0.55,-0.45,1,-1,1h-0.75v1.5h-1.5L14.75,15L14,15c-0.55,0,-1,-0.45,-1,-1v-4c0,-0.55,0.45,-1,1,-1h3c0.55,0,1,0.45,1,1v4ZM14.5,13.5h2v-3h-2v3Z", autoMirror = false).also { _filled_HighQuality = it }

private var _filled_Save: ImageVector? = null
val Icons.Filled.Save: ImageVector
    get() = _filled_Save ?: materialVector("Filled.Save", "M17,3L5,3c-1.11,0,-2,0.9,-2,2v14c0,1.1,0.89,2,2,2h14c1.1,0,2,-0.9,2,-2L21,7l-4,-4ZM12,19c-1.66,0,-3,-1.34,-3,-3s1.34,-3,3,-3s3,1.34,3,3s-1.34,3,-3,3ZM15,9L5,9L5,5h10v4Z", autoMirror = false).also { _filled_Save = it }

private var _filled_StayCurrentPortrait: ImageVector? = null
val Icons.Filled.StayCurrentPortrait: ImageVector
    get() = _filled_StayCurrentPortrait ?: materialVector("Filled.StayCurrentPortrait", "M17,1.01L7,1c-1.1,0,-1.99,0.9,-1.99,2v18c0,1.1,0.89,2,1.99,2h10c1.1,0,2,-0.9,2,-2V3c0,-1.1,-0.9,-1.99,-2,-1.99ZM17,19H7V5h10v14Z", autoMirror = false).also { _filled_StayCurrentPortrait = it }

private var _outlined_Wallpaper: ImageVector? = null
val Icons.Outlined.Wallpaper: ImageVector
    get() = _outlined_Wallpaper ?: materialVector("Outlined.Wallpaper", "M4,4h7L11,2L4,2c-1.1,0,-2,0.9,-2,2v7h2L4,4ZM10,13l-4,5h12l-3,-4l-2.03,2.71L10,13ZM17,8.5c0,-0.83,-0.67,-1.5,-1.5,-1.5S14,7.67,14,8.5s0.67,1.5,1.5,1.5S17,9.33,17,8.5ZM20,2h-7v2h7v7h2L22,4c0,-1.1,-0.9,-2,-2,-2ZM20,20h-7v2h7c1.1,0,2,-0.9,2,-2v-7h-2v7ZM4,13L2,13v7c0,1.1,0.9,2,2,2h7v-2L4,20v-7Z", autoMirror = false).also { _outlined_Wallpaper = it }
