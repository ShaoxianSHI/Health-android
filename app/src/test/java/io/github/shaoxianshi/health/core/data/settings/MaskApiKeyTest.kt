package io.github.shaoxianshi.health.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaskApiKeyTest {
    @Test
    fun longKeysKeepOnlyPrefixAndLastFourCharacters() {
        val fakeKey = "GCDC_1234-5678-90ab-cdef.example+secret=tail9876"
        val masked = maskApiKey(fakeKey)
        assertEquals("GCDC_1234…9876", masked)
        assertFalse(masked.contains("5678"))
        assertFalse(masked.contains("secret"))
    }

    @Test
    fun shortValuesAreFullyHidden() {
        val masked = maskApiKey("short-key")
        assertEquals("•••••••••", masked)
        assertTrue(masked.all { it == '•' })
    }
}
