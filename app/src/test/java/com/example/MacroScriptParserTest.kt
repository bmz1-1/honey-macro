package com.example

import com.example.engine.MacroScriptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroScriptParserTest {
    @Test
    fun parsesKnownCommandsAndPreservesSourceLines() {
        val result = MacroScriptParser.parse(
            """
            # starter routine
            MOVE_TO FIELD=PineTree
            WAIT SECONDS=3
            """.trimIndent()
        )

        assertTrue(result.isValid)
        assertEquals(listOf("MOVE_TO", "WAIT"), result.steps.map { it.command })
        assertEquals(listOf(2, 3), result.steps.map { it.lineNumber })
        assertEquals(4_800L, result.steps.sumOf { it.estimatedMillis })
    }

    @Test
    fun reportsUnknownInstructionWithLineNumber() {
        val result = MacroScriptParser.parse("WAIT SECONDS=2\nDO_SOMETHING_UNSUPPORTED")

        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("Line 2") && it.contains("DO_SOMETHING_UNSUPPORTED") })
    }

    @Test
    fun rejectsEmptyAndCommentOnlyScripts() {
        assertFalse(MacroScriptParser.parse("").isValid)
        assertFalse(MacroScriptParser.parse("# comment\n// another comment").isValid)
    }

    @Test
    fun waitDurationIsClampedToSupportedRange() {
        val tooShort = MacroScriptParser.parse("WAIT SECONDS=0")
        val tooLong = MacroScriptParser.parse("WAIT SECONDS=999")

        assertTrue(tooShort.isValid)
        assertTrue(tooLong.isValid)
        assertEquals(1_000L, tooShort.steps.single().estimatedMillis)
        assertEquals(30_000L, tooLong.steps.single().estimatedMillis)
    }
}
