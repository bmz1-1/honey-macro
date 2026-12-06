package com.example

import com.example.engine.MacroScriptParser
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun parser_ignoresCommentsAndTrailingSemicolons() {
    val result = MacroScriptParser.parse(
      """
      # setup comment
      MOVE_TO FIELD=Pine; // inline comment
      WAIT SECONDS=3
      """.trimIndent()
    )

    assertTrue(result.isValid)
    assertEquals(2, result.steps.size)
    assertEquals("MOVE_TO", result.steps[0].command)
    assertEquals("Pine", result.steps[0].args["FIELD"])
  }

  @Test
  fun parser_rejectsUnknownInstruction() {
    val result = MacroScriptParser.parse("FLY_TO FIELD=Pine")

    assertFalse(result.isValid)
    assertTrue(result.errors.any { it.contains("Unknown instruction") })
  }

  @Test
  fun parser_waitDurationIsClamped() {
    val result = MacroScriptParser.parse("WAIT SECONDS=900")

    assertTrue(result.isValid)
    assertEquals(30_000L, result.steps.single().estimatedMillis)
  }
}
