package com.notayan.wallwidgy

import androidx.compose.material.icons.Icons
import com.notayan.wallwidgy.ui.icons.Autorenew
import com.notayan.wallwidgy.ui.icons.BugReport
import com.notayan.wallwidgy.ui.icons.Casino
import com.notayan.wallwidgy.ui.icons.Category
import com.notayan.wallwidgy.ui.icons.Circle
import com.notayan.wallwidgy.ui.icons.CloudOff
import com.notayan.wallwidgy.ui.icons.Code
import com.notayan.wallwidgy.ui.icons.ContentCopy
import com.notayan.wallwidgy.ui.icons.DeleteOutline
import com.notayan.wallwidgy.ui.icons.DesktopWindows
import com.notayan.wallwidgy.ui.icons.Download
import com.notayan.wallwidgy.ui.icons.Folder
import com.notayan.wallwidgy.ui.icons.HelpOutline
import com.notayan.wallwidgy.ui.icons.HighQuality
import com.notayan.wallwidgy.ui.icons.Image
import com.notayan.wallwidgy.ui.icons.ImageSearch
import com.notayan.wallwidgy.ui.icons.Link
import com.notayan.wallwidgy.ui.icons.OpenInNew
import com.notayan.wallwidgy.ui.icons.Palette
import com.notayan.wallwidgy.ui.icons.SaveAlt
import com.notayan.wallwidgy.ui.icons.Schedule
import com.notayan.wallwidgy.ui.icons.Shield
import com.notayan.wallwidgy.ui.icons.StayCurrentPortrait
import com.notayan.wallwidgy.ui.icons.SystemUpdate
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.icons.Wallpaper
import com.notayan.wallwidgy.ui.icons.WarningAmber
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconsTest {
    @Test
    fun allCustomIconsConstructValidVectors() {
        val icons = listOf(
            Icons.Filled.Autorenew,
            Icons.Outlined.Autorenew,
            Icons.AutoMirrored.Outlined.HelpOutline,
            Icons.AutoMirrored.Outlined.OpenInNew,
            Icons.Outlined.Code,
            Icons.Outlined.DeleteOutline,
            Icons.Outlined.Download,
            Icons.Outlined.Image,
            Icons.Outlined.ImageSearch,
            Icons.Outlined.CloudOff,
            Icons.Outlined.Link,
            Icons.Outlined.Palette,
            Icons.Outlined.Schedule,
            Icons.Outlined.Shield,
            Icons.Outlined.SystemUpdate,
            Icons.Outlined.WarningAmber,
            Icons.Outlined.Casino,
            Icons.Outlined.Category,
            Icons.Outlined.Circle,
            Icons.Outlined.HighQuality,
            Icons.Outlined.SaveAlt,
            Icons.Outlined.StayCurrentPortrait,
            Icons.Outlined.Wallpaper,
            Icons.Outlined.DesktopWindows,
            Icons.Outlined.Folder,
            Icons.Outlined.ContentCopy,
            Icons.Outlined.BugReport,
            WallIcons.HomeOutlined,
            WallIcons.HomeFilled,
            WallIcons.HeartOutlined,
            WallIcons.HeartFilled,
            WallIcons.RotateOutlined,
            WallIcons.RotateFilled,
            WallIcons.SettingsOutlined,
            WallIcons.SettingsFilled,
            WallIcons.Search,
            WallIcons.Dice,
            WallIcons.Phone,
            WallIcons.Monitor,
            WallIcons.Edit,
            WallIcons.Share,
            WallIcons.Download,
            WallIcons.Wallpaper,
            WallIcons.ArrowBack,
            WallIcons.Users,
            WallIcons.Upload,
            WallIcons.Flag,
            WallIcons.Check,
            WallIcons.Trash
        )

        icons.forEach { icon ->
            assertTrue("Expected non-empty vector for ${icon.name}", icon.root.size > 0)
        }
    }
}
