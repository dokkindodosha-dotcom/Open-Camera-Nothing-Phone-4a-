package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.camera.model.CameraCapabilities
import com.example.camera.model.CameraSettingsState
import com.example.camera.ui.screens.GalleryPreviewScreen
import com.example.camera.ui.screens.SettingsScreen
import com.example.camera.viewmodel.OpenCameraViewModel
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.OpenCameraTheme
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ru")
class OpenCameraLocalizationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `russian locale resolves localized resources for core screens`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val settingsTitle = app.getString(R.string.settings_title)
        val photoMode = app.getString(R.string.mode_photo)
        val galleryEmpty = app.getString(R.string.gallery_empty_title)

        assertNotEquals("Open Camera Settings", settingsTitle)
        assertNotEquals("PHOTO", photoMode)
        assertNotEquals("No captures yet", galleryEmpty)

        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.NOTHING_OBSIDIAN) {
                GalleryPreviewScreen(recentItems = emptyList(), onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(galleryEmpty).assertIsDisplayed()
    }

    @Test
    fun `settings screen displays russian title when system language is russian`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = OpenCameraViewModel(app)
        val expectedTitle = app.getString(R.string.settings_title)

        composeTestRule.setContent {
            OpenCameraTheme(themeStyle = AppThemeStyle.MATERIAL_YOU_DYNAMIC) {
                SettingsScreen(
                    settings = CameraSettingsState(),
                    capabilities = CameraCapabilities(),
                    viewModel = vm,
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(expectedTitle).assertIsDisplayed()
    }
}
