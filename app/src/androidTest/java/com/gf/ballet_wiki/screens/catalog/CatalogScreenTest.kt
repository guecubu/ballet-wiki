package com.gf.ballet_wiki.screens.catalog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.gf.ballet_wiki.ui.theme.EnPointeTheme
import org.junit.Rule
import org.junit.Test

class CatalogScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun catalogScreenDisplaysHeaderTitle() {
        composeTestRule.setContent {
            EnPointeTheme {
                CatalogScreen(
                        onBalletClick = {}
                             )
            }
        }

        composeTestRule.onNodeWithText("En Pointe").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stories Behind the Steps").assertIsDisplayed()
    }
}
