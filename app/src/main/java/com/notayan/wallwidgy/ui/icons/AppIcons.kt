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
    get() = _filled_Autorenew ?: materialVector(
        "Filled.Autorenew",
        "M12,6v3l4,-4l-4,-4v3c-4.42,0,-8,3.58,-8,8c0,1.57,0.46,3.03,1.24,4.26L6.7,14.8c-0.45,-0.83,-0.7,-1.79,-0.7,-2.8c0,-3.31,2.69,-6,6,-6ZM18.76,7.74L17.3,9.2c0.44,0.84,0.7,1.79,0.7,2.8c0,3.31,-2.69,6,-6,6v-3l-4,4l4,4v-3c4.42,0,8,-3.58,8,-8c0,-1.57,-0.46,-3.03,-1.24,-4.26Z"
    ).also { _filled_Autorenew = it }

private var _outlined_Autorenew: ImageVector? = null
val Icons.Outlined.Autorenew: ImageVector
    get() = _outlined_Autorenew ?: materialVector(
        "Outlined.Autorenew",
        "M12,6v3l4,-4l-4,-4v3c-4.42,0,-8,3.58,-8,8c0,1.57,0.46,3.03,1.24,4.26L6.7,14.8c-0.45,-0.83,-0.7,-1.79,-0.7,-2.8c0,-3.31,2.69,-6,6,-6ZM18.76,7.74L17.3,9.2c0.44,0.84,0.7,1.79,0.7,2.8c0,3.31,-2.69,6,-6,6v-3l-4,4l4,4v-3c4.42,0,8,-3.58,8,-8c0,-1.57,-0.46,-3.03,-1.24,-4.26Z"
    ).also { _outlined_Autorenew = it }

private var _automirrored_outlined_HelpOutline: ImageVector? = null
val Icons.AutoMirrored.Outlined.HelpOutline: ImageVector
    get() = _automirrored_outlined_HelpOutline ?: materialVector(
        "AutoMirrored.Outlined.HelpOutline",
        "M11,18h2v-2h-2v2ZM12,2C6.48,2,2,6.48,2,12s4.48,10,10,10s10,-4.48,10,-10S17.52,2,12,2ZM12,20c-4.41,0,-8,-3.59,-8,-8s3.59,-8,8,-8s8,3.59,8,8s-3.59,8,-8,8ZM12,6c-2.21,0,-4,1.79,-4,4h2c0,-1.1,0.9,-2,2,-2s2,0.9,2,2c0,2,-3,1.75,-3,5h2c0,-2.25,3,-2.5,3,-5c0,-2.21,-1.79,-4,-4,-4Z",
        autoMirror = true
    ).also { _automirrored_outlined_HelpOutline = it }

private var _automirrored_outlined_OpenInNew: ImageVector? = null
val Icons.AutoMirrored.Outlined.OpenInNew: ImageVector
    get() = _automirrored_outlined_OpenInNew ?: materialVector(
        "AutoMirrored.Outlined.OpenInNew",
        "M19,19H5V5h7V3H5c-1.11,0,-2,0.9,-2,2v14c0,1.1,0.89,2,2,2h14c1.1,0,2,-0.9,2,-2v-7h-2v7ZM14,3v2h3.59l-9.83,9.83l1.41,1.41L19,6.41V10h2V3h-7Z",
        autoMirror = true
    ).also { _automirrored_outlined_OpenInNew = it }

private var _outlined_Code: ImageVector? = null
val Icons.Outlined.Code: ImageVector
    get() = _outlined_Code ?: materialVector(
        "Outlined.Code",
        "M9.4,16.6L4.8,12l4.6,-4.6L8,6l-6,6l6,6l1.4,-1.4ZM14.6,16.6l4.6,-4.6l-4.6,-4.6L16,6l6,6l-6,6l-1.4,-1.4Z"
    ).also { _outlined_Code = it }

private var _outlined_DeleteOutline: ImageVector? = null
val Icons.Outlined.DeleteOutline: ImageVector
    get() = _outlined_DeleteOutline ?: materialVector(
        "Outlined.DeleteOutline",
        "M6,19c0,1.1,0.9,2,2,2h8c1.1,0,2,-0.9,2,-2V7H6V19ZM8,9h8v10H8V9ZM15.5,4l-1,-1h-5l-1,1H5v2h14V4H15.5Z"
    ).also { _outlined_DeleteOutline = it }

private var _outlined_Download: ImageVector? = null
val Icons.Outlined.Download: ImageVector
    get() = _outlined_Download ?: materialVector(
        "Outlined.Download",
        "M19,9h-4V3H9v6H5l7,7l7,-7ZM11,11V5h2v6h1.17L12,13.17L9.83,11H11ZM5,18h14v2H5V18Z"
    ).also { _outlined_Download = it }

private var _outlined_Image: ImageVector? = null
val Icons.Outlined.Image: ImageVector
    get() = _outlined_Image ?: materialVector(
        "Outlined.Image",
        "M19,5v14H5V5h14m0,-2H5c-1.1,0,-2,0.9,-2,2v14c0,1.1,0.9,2,2,2h14c1.1,0,2,-0.9,2,-2V5c0,-1.1,-0.9,-2,-2,-2ZM14.14,11.86l-3,3.87L9,13.14L6,17h12l-3.86,-5.14Z"
    ).also { _outlined_Image = it }

private var _outlined_ImageSearch: ImageVector? = null
val Icons.Outlined.ImageSearch: ImageVector
    get() = _outlined_ImageSearch ?: materialVector(
        "Outlined.ImageSearch",
        "M18,13v7H4V6h5.02c0.05,-0.71,0.22,-1.38,0.48,-2H4c-1.1,0,-2,0.9,-2,2v14c0,1.1,0.9,2,2,2h14c1.1,0,2,-0.9,2,-2v-5l-2,-2ZM16.5,18h-11l2.75,-3.53l1.96,2.36l2.75,-3.54L16.5,18ZM19.3,8.89c0.44,-0.7,0.7,-1.51,0.7,-2.39C20,4.01,17.99,2,15.5,2S11,4.01,11,6.5s2.01,4.5,4.49,4.5c0.88,0,1.7,-0.26,2.39,-0.7L21,13.42L22.42,12L19.3,8.89ZM15.5,9C14.12,9,13,7.88,13,6.5S14.12,4,15.5,4S18,5.12,18,6.5S16.88,9,15.5,9Z"
    ).also { _outlined_ImageSearch = it }

private var _outlined_CloudOff: ImageVector? = null
val Icons.Outlined.CloudOff: ImageVector
    get() = _outlined_CloudOff ?: materialVector(
        "Outlined.CloudOff",
        "M24,15c0,-2.64,-2.05,-4.78,-4.65,-4.96C18.67,6.59,15.64,4,12,4c-1.33,0,-2.57,0.36,-3.65,0.97l1.49,1.49C10.51,6.17,11.23,6,12,6c3.04,0,5.5,2.46,5.5,5.5v0.5H19c1.66,0,3,1.34,3,3c0,1.13,-0.64,2.11,-1.56,2.62l1.45,1.45C23.16,18.16,24,16.68,24,15ZM3,5.27l2.75,2.74C2.56,8.15,0,10.77,0,14c0,3.31,2.69,6,6,6h11.73l2,2L21,20.73L4.27,4L3,5.27ZM7.73,10l8,8H6c-2.21,0,-4,-1.79,-4,-4s1.79,-4,4,-4h1.73Z"
    ).also { _outlined_CloudOff = it }

private var _outlined_Link: ImageVector? = null
val Icons.Outlined.Link: ImageVector
    get() = _outlined_Link ?: materialVector(
        "Outlined.Link",
        "M17,7h-4v2h4c1.65,0,3,1.35,3,3s-1.35,3,-3,3h-4v2h4c2.76,0,5,-2.24,5,-5s-2.24,-5,-5,-5ZM11,15H7c-1.65,0,-3,-1.35,-3,-3s1.35,-3,3,-3h4V7H7c-2.76,0,-5,2.24,-5,5s2.24,5,5,5h4v-2ZM8,11h8v2H8v-2Z"
    ).also { _outlined_Link = it }

private var _outlined_Palette: ImageVector? = null
val Icons.Outlined.Palette: ImageVector
    get() = _outlined_Palette ?: materialVector(
        "Outlined.Palette",
        "M12,22C6.49,22,2,17.51,2,12S6.49,2,12,2s10,4.04,10,9c0,3.31,-2.69,6,-6,6h-1.77c-0.28,0,-0.5,0.22,-0.5,0.5c0,0.12,0.05,0.23,0.13,0.33c0.41,0.47,0.64,1.06,0.64,1.67C14.5,20.88,13.38,22,12,22ZM12,4c-4.41,0,-8,3.59,-8,8s3.59,8,8,8c0.28,0,0.5,-0.22,0.5,-0.5c0,-0.16,-0.08,-0.28,-0.14,-0.35c-0.41,-0.46,-0.63,-1.05,-0.63,-1.65c0,-1.38,1.12,-2.5,2.5,-2.5H16c2.21,0,4,-1.79,4,-4C20,7.14,16.41,4,12,4ZM6.5,10C5.67,10,5,10.67,5,11.5S5.67,13,6.5,13S8,12.33,8,11.5S7.33,10,6.5,10ZM9.5,6C8.67,6,8,6.67,8,7.5S8.67,9,9.5,9S11,8.33,11,7.5S10.33,6,9.5,6ZM14.5,6C13.67,6,13,6.67,13,7.5S13.67,9,14.5,9S16,8.33,16,7.5S15.33,6,14.5,6ZM17.5,10c-0.83,0,-1.5,0.67,-1.5,1.5s0.67,1.5,1.5,1.5s1.5,-0.67,1.5,-1.5S18.33,10,17.5,10Z"
    ).also { _outlined_Palette = it }

private var _outlined_Schedule: ImageVector? = null
val Icons.Outlined.Schedule: ImageVector
    get() = _outlined_Schedule ?: materialVector(
        "Outlined.Schedule",
        "M11.99,2C6.47,2,2,6.48,2,12s4.47,10,9.99,10C17.52,22,22,17.52,22,12S17.52,2,11.99,2ZM12,20c-4.42,0,-8,-3.58,-8,-8s3.58,-8,8,-8s8,3.58,8,8s-3.58,8,-8,8ZM12.5,7H11v6l5.25,3.15l0.75,-1.23l-4.5,-2.67Z"
    ).also { _outlined_Schedule = it }

private var _outlined_Shield: ImageVector? = null
val Icons.Outlined.Shield: ImageVector
    get() = _outlined_Shield ?: materialVector(
        "Outlined.Shield",
        "M12,2L4,5v6.09c0,5.05,3.41,9.76,8,10.91c4.59,-1.15,8,-5.86,8,-10.91V5L12,2ZM18,11.09c0,4,-2.55,7.7,-6,8.83c-3.45,-1.13,-6,-4.82,-6,-8.83V6.31l6,-2.12l6,2.12V11.09Z"
    ).also { _outlined_Shield = it }

private var _outlined_SystemUpdate: ImageVector? = null
val Icons.Outlined.SystemUpdate: ImageVector
    get() = _outlined_SystemUpdate ?: materialVector(
        "Outlined.SystemUpdate",
        "M17,1.01L7,1c-1.1,0,-2,0.9,-2,2v18c0,1.1,0.9,2,2,2h10c1.1,0,2,-0.9,2,-2L19,3c0,-1.1,-0.9,-1.99,-2,-1.99ZM17,19L7,19L7,5h10v14ZM16,13h-3L13,8h-2v5L8,13l4,4l4,-4Z"
    ).also { _outlined_SystemUpdate = it }

private var _outlined_WarningAmber: ImageVector? = null
val Icons.Outlined.WarningAmber: ImageVector
    get() = _outlined_WarningAmber ?: materialVector(
        "Outlined.WarningAmber",
        "M12,5.99L19.53,19H4.47L12,5.99M12,2L1,21h22L12,2L12,2ZM13,16h-2v2h2V16ZM13,10h-2v4h2V10Z"
    ).also { _outlined_WarningAmber = it }

private var _outlined_Casino: ImageVector? = null
val Icons.Outlined.Casino: ImageVector
    get() = _outlined_Casino ?: materialVector(
        "Outlined.Casino",
        "M19,3H5C3.9,3,3,3.9,3,5v14c0,1.1,0.9,2,2,2h14c1.1,0,2,-0.9,2,-2V5C21,3.9,20.1,3,19,3ZM19,19H5V5h14V19ZM7.5,18c0.83,0,1.5,-0.67,1.5,-1.5S8.33,15,7.5,15S6,15.67,6,16.5S6.67,18,7.5,18ZM7.5,9C8.33,9,9,8.33,9,7.5S8.33,6,7.5,6S6,6.67,6,7.5S6.67,9,7.5,9ZM12,13.5c0.83,0,1.5,-0.67,1.5,-1.5s-0.67,-1.5,-1.5,-1.5s-1.5,0.67,-1.5,1.5S11.17,13.5,12,13.5ZM16.5,18c0.83,0,1.5,-0.67,1.5,-1.5s-0.67,-1.5,-1.5,-1.5S15,15.67,15,16.5S15.67,18,16.5,18ZM16.5,9C17.33,9,18,8.33,18,7.5S17.33,6,16.5,6S15,6.67,15,7.5S15.67,9,16.5,9Z"
    ).also { _outlined_Casino = it }

private var _outlined_Category: ImageVector? = null
val Icons.Outlined.Category: ImageVector
    get() = _outlined_Category ?: materialVector(
        "Outlined.Category",
        "M12,2l-5.5,9h11L12,2ZM12,5.84L13.93,9h-3.87L12,5.84ZM17.5,13c-2.49,0,-4.5,2.01,-4.5,4.5s2.01,4.5,4.5,4.5s4.5,-2.01,4.5,-4.5S19.99,13,17.5,13ZM17.5,20c-1.38,0,-2.5,-1.12,-2.5,-2.5s1.12,-2.5,2.5,-2.5s2.5,1.12,2.5,2.5S18.88,20,17.5,20ZM3,21.5h8v-8H3V21.5ZM5,15.5h4v4H5V15.5Z"
    ).also { _outlined_Category = it }

private var _outlined_Circle: ImageVector? = null
val Icons.Outlined.Circle: ImageVector
    get() = _outlined_Circle ?: materialVector(
        "Outlined.Circle",
        "M12,2C6.47,2,2,6.47,2,12c0,5.53,4.47,10,10,10s10,-4.47,10,-10C22,6.47,17.53,2,12,2ZM12,20c-4.42,0,-8,-3.58,-8,-8c0,-4.42,3.58,-8,8,-8s8,3.58,8,8C20,16.42,16.42,20,12,20Z"
    ).also { _outlined_Circle = it }

private var _outlined_HighQuality: ImageVector? = null
val Icons.Outlined.HighQuality: ImageVector
    get() = _outlined_HighQuality ?: materialVector(
        "Outlined.HighQuality",
        "M19,4L5,4c-1.11,0,-2,0.9,-2,2v12c0,1.1,0.89,2,2,2h14c1.1,0,2,-0.9,2,-2L21,6c0,-1.1,-0.9,-2,-2,-2ZM19,18L5,18L5,6h14v12ZM7.5,13h2v2L11,15L11,9L9.5,9v2.5h-2L7.5,9L6,9v6h1.5v-2ZM14,15h0.75v1.5h1.5L16.25,15L17,15c0.55,0,1,-0.45,1,-1v-4c0,-0.55,-0.45,-1,-1,-1h-3c-0.55,0,-1,0.45,-1,1v4c0,0.55,0.45,1,1,1ZM14.5,10.5h2v3h-2v-3Z"
    ).also { _outlined_HighQuality = it }

private var _outlined_SaveAlt: ImageVector? = null
val Icons.Outlined.SaveAlt: ImageVector
    get() = _outlined_SaveAlt ?: materialVector(
        "Outlined.SaveAlt",
        "M19,12v7H5v-7H3v7c0,1.1,0.9,2,2,2h14c1.1,0,2,-0.9,2,-2v-7H19ZM13,12.67l2.59,-2.58L17,11.5l-5,5l-5,-5l1.41,-1.41L11,12.67V3h2V12.67Z"
    ).also { _outlined_SaveAlt = it }

private var _outlined_StayCurrentPortrait: ImageVector? = null
val Icons.Outlined.StayCurrentPortrait: ImageVector
    get() = _outlined_StayCurrentPortrait ?: materialVector(
        "Outlined.StayCurrentPortrait",
        "M17,1.01L7,1c-1.1,0,-1.99,0.9,-1.99,2v18c0,1.1,0.89,2,1.99,2h10c1.1,0,2,-0.9,2,-2V3c0,-1.1,-0.9,-1.99,-2,-1.99ZM17,19H7V5h10v14Z"
    ).also { _outlined_StayCurrentPortrait = it }

private var _outlined_Wallpaper: ImageVector? = null
val Icons.Outlined.Wallpaper: ImageVector
    get() = _outlined_Wallpaper ?: materialVector(
        "Outlined.Wallpaper",
        "M4,4h7L11,2L4,2c-1.1,0,-2,0.9,-2,2v7h2L4,4ZM10,13l-4,5h12l-3,-4l-2.03,2.71L10,13ZM17,8.5c0,-0.83,-0.67,-1.5,-1.5,-1.5S14,7.67,14,8.5s0.67,1.5,1.5,1.5S17,9.33,17,8.5ZM20,2h-7v2h7v7h2L22,4c0,-1.1,-0.9,-2,-2,-2ZM20,20h-7v2h7c1.1,0,2,-0.9,2,-2v-7h-2v7ZM4,13L2,13v7c0,1.1,0.9,2,2,2h7v-2L4,20v-7Z"
    ).also { _outlined_Wallpaper = it }

private var _outlined_DesktopWindows: ImageVector? = null
val Icons.Outlined.DesktopWindows: ImageVector
    get() = _outlined_DesktopWindows ?: materialVector(
        "Outlined.DesktopWindows",
        "M21,2L3,2c-1.1,0,-2,0.9,-2,2v12c0,1.1,0.9,2,2,2h7v2L8,20v2h8v-2h-2v-2h7c1.1,0,2,-0.9,2,-2L23,4c0,-1.1,-0.9,-2,-2,-2ZM21,16L3,16L3,4h18v12Z"
    ).also { _outlined_DesktopWindows = it }
