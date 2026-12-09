package com.example.engine

import com.example.model.LogCategory

data class ParsedMacroStep(
    val lineNumber: Int,
    val command: String,
    val args: Map<String, String>,
    val category: LogCategory,
    val summary: String,
    val estimatedMillis: Long
)

data class ScriptParseResult(
    val steps: List<ParsedMacroStep>,
    val errors: List<String>
) {
    val isValid: Boolean get() = errors.isEmpty() && steps.isNotEmpty()
}

object MacroScriptParser {

    private val knownCommands = setOf(
        "MOVE_TO",
        "PATTERN",
        "COLLECT_TOKENS",
        "QUEST_CYCLE",
        "HIVE_UPGRADE",
        "GEAR_UPGRADE",
        "DRIFT_CHECK",
        "ANTI_BAN_BREAK",
        "RECONNECT_CHECK",
        "CONVERT_HIVE",
        "PLACE_SPRINKLER",
        "USE_ITEM",
        "CLAIM_WORLD",
        "CHECK_VISION",
        "CAMERA_ALIGN",
        "ZOOM_OUT",
        "ANT_CHALLENGE",
        "WIND_SHRINE",
        "STICKER_STACK",
        "BLEND",
        "ROBO_CHALLENGE",
        "WAIT"
    )

    fun parse(scriptBody: String): ScriptParseResult {
        val steps = mutableListOf<ParsedMacroStep>()
        val errors = mutableListOf<String>()

        scriptBody.lines().forEachIndexed { idx, rawLine ->
            val lineNum = idx + 1
            val trimmed = rawLine
                .substringBefore("//")
                .substringBefore("#")
                .trim()
                .trimEnd(';')
                .trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                return@forEachIndexed
            }

            val tokens = trimmed.split(Regex("\\s+"))
            val cmd = tokens.firstOrNull()?.uppercase() ?: return@forEachIndexed
            if (cmd !in knownCommands) {
                errors.add("Line $lineNum: Unknown instruction '$cmd'")
                return@forEachIndexed
            }

            val args = linkedMapOf<String, String>()
            tokens.drop(1).forEach { token ->
                val parts = token.split("=", limit = 2)
                if (parts.size == 2) {
                    args[parts[0].uppercase()] = parts[1]
                } else {
                    args["VALUE"] = token
                }
            }

            val (category, summary, durationMs) = when (cmd) {
                "MOVE_TO" -> Triple(
                    LogCategory.FARM,
                    "Navigate via Bezier path to ${args["FIELD"] ?: args["VALUE"] ?: "Target Field"}",
                    1800L
                )
                "PATTERN" -> Triple(
                    LogCategory.FARM,
                    "Execute ${args["VALUE"] ?: "CORNER_SNAKE"} gather sweep (${args["JITTER"] ?: "18%"} jitter)",
                    2200L
                )
                "COLLECT_TOKENS" -> Triple(
                    LogCategory.TOKEN,
                    "Magnet sweep tokens (${args["PRIORITY"] ?: "LINK_AND_ABILITY"})",
                    1500L
                )
                "QUEST_CYCLE" -> Triple(
                    LogCategory.QUEST,
                    "Check & claim quests (${args["GIVERS"] ?: "All Bears"})",
                    1900L
                )
                "HIVE_UPGRADE" -> Triple(
                    LogCategory.HIVE,
                    "Hive slot/bee upgrade pass (${args["STRATEGY"] ?: "BALANCED_SLOTS"})",
                    1700L
                )
                "GEAR_UPGRADE" -> Triple(
                    LogCategory.GEAR,
                    "Auto gear buy/craft check (${args["TARGET"] ?: "PETAL_WAND"})",
                    1700L
                )
                "DRIFT_CHECK" -> Triple(
                    LogCategory.DRIFT,
                    "Anchor drift lock (${args["ANCHOR"] ?: "CORNER_NW"}, sens ${args["SENSITIVITY"] ?: "85"})",
                    1400L
                )
                "ANTI_BAN_BREAK" -> Triple(
                    LogCategory.ANTIBAN,
                    "Gaussian human pause & camera micro-pan",
                    1600L
                )
                "RECONNECT_CHECK" -> Triple(
                    LogCategory.RECONNECT,
                    "Verify server heartbeat (${args["COOLDOWN"] ?: "15s"} watchdog)",
                    1200L
                )
                "CONVERT_HIVE" -> Triple(
                    LogCategory.HIVE,
                    "Reset & convert backpack at Hive",
                    2200L
                )
                "PLACE_SPRINKLER" -> Triple(
                    LogCategory.FARM,
                    "Place calibrated sprinkler (${args["TYPE"] ?: "Equipped"})",
                    900L
                )
                "USE_ITEM" -> Triple(
                    LogCategory.TOKEN,
                    "Trigger hotbar slot #${args["SLOT"] ?: "2"} (${args["ITEM"] ?: "Buff"})",
                    850L
                )
                "CLAIM_WORLD" -> Triple(
                    LogCategory.QUEST,
                    "Visit & claim world objective (${args["ID"] ?: "wealth"})",
                    2000L
                )
                "CHECK_VISION" -> Triple(
                    LogCategory.VISION,
                    "Inspect ML Kit OCR quest, honey & backpack %",
                    900L
                )
                "CAMERA_ALIGN" -> Triple(
                    LogCategory.DRIFT,
                    "Reset camera pitch & zoom (${args["PINCHES"] ?: "2"} pinches)",
                    1100L
                )
                "ZOOM_OUT" -> Triple(
                    LogCategory.DRIFT,
                    "Pinch-zoom camera out (${args["PINCHES"] ?: "2"}x)",
                    800L
                )
                "ANT_CHALLENGE" -> Triple(
                    LogCategory.FARM,
                    "Enter & run Ant Challenge pass",
                    2400L
                )
                "WIND_SHRINE" -> Triple(
                    LogCategory.BOOST,
                    "Donate ${args["ITEM"] ?: "Cloud Vial"} at Wind Shrine",
                    1800L
                )
                "STICKER_STACK" -> Triple(
                    LogCategory.BOOST,
                    "Refresh Sticker Stacker machine buff",
                    1800L
                )
                "BLEND" -> Triple(
                    LogCategory.GEAR,
                    "Queue Blender craft (${args["RECIPE"] ?: "Enzymes"})",
                    1600L
                )
                "ROBO_CHALLENGE" -> Triple(
                    LogCategory.FARM,
                    "Run Robo Bear Challenge waves (${args["ROUNDS"] ?: "10"} rounds)",
                    2800L
                )
                else -> {
                    val secs = (args["SECONDS"]?.toLongOrNull() ?: 2L).coerceIn(1L, 30L)
                    Triple(LogCategory.SCRIPT, "Wait ${secs}s with anti-ban micro-idle", secs * 1000L)
                }
            }

            steps.add(
                ParsedMacroStep(
                    lineNumber = lineNum,
                    command = cmd,
                    args = args,
                    category = category,
                    summary = summary,
                    estimatedMillis = durationMs
                )
            )
        }

        if (steps.isEmpty() && errors.isEmpty()) {
            errors.add("Script has no executable instructions.")
        }

        return ScriptParseResult(steps = steps, errors = errors)
    }
}
