package com.gf.ballet_wiki.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ThemeTest {

    @Test
    fun `test Light theme colors are initialized correctly`() {
        assertEquals(0xFFB84D65.toInt(), BalletRoseAccentLight.value.toLong().shr(32).toInt())
        assertEquals(0xFF8A5920.toInt(), BalletGoldPrimaryLight.value.toLong().shr(32).toInt())
        assertEquals(0xFF1D171B.toInt(), BalletTextHighEmphasisLight.value.toLong().shr(32).toInt())
    }

    @Test
    fun `test Dark theme colors are initialized correctly`() {
        assertEquals(0xFFE88096.toInt(), BalletRoseAccentDark.value.toLong().shr(32).toInt())
        assertEquals(0xFFE2A96B.toInt(), BalletGoldPrimaryDark.value.toLong().shr(32).toInt())
        assertEquals(0xFFF8F3ED.toInt(), BalletTextHighEmphasisDark.value.toLong().shr(32).toInt())
    }

    @Test
    fun `test Typography styles are configured`() {
        assertNotNull(EnPointeTypography.displayLarge)
        assertNotNull(EnPointeTypography.headlineLarge)
        assertNotNull(EnPointeTypography.titleLarge)
        assertNotNull(EnPointeTypography.bodyLarge)
        assertEquals(32f, EnPointeTypography.displayLarge.fontSize.value, 0.01f)
    }
}
