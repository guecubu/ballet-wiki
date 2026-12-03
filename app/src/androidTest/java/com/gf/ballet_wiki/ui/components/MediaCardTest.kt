package com.gf.ballet_wiki.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gf.ballet_wiki.ui.theme.EnPointeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MediaCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun mediaCardDisplaysTitleAndComposer() {
        composeTestRule.setContent {
            EnPointeTheme {
                MediaCard(
                        title = "El Lago de los Cisnes",
                        composer = "Piotr Ilich Chaikovski",
                        imageUrl = null,
                        styleBadge = "Clásico",
                        actsBadge = "4 Actos"
                         )
            }
        }

        composeTestRule.onNodeWithText("El Lago de los Cisnes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Piotr Ilich Chaikovski").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clásico").assertIsDisplayed()
    }

    @Test
    fun mediaCardTriggersOnClick() {
        var clicked = false

        composeTestRule.setContent {
            EnPointeTheme {
                MediaCard(
                        title = "Giselle",
                        composer = "Adolphe Adam",
                        imageUrl = null,
                        onClick = { clicked = true }
                         )
            }
        }

        composeTestRule.onNodeWithText("Giselle").performClick()
        assertTrue(clicked)
    }
}
