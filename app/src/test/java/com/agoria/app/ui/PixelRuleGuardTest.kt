package com.agoria.app.ui

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T-SCREENS-GUARD: enforces the pixel look (Rule 1) on the UI source tree.
 *
 * Scans every `.kt` file under `app/src/main/java/com/agoria/app/ui/` and fails when it finds a
 * forbidden Material widget or round shape outside the whitelist.
 *
 * Whitelist: `AgoriaTheme.kt` may use `RoundedCornerShape(0.dp)` for square theme shapes — nothing
 * else. Read-only scan: no production code is changed by this test. If a violation is found, fix
 * the source file (not the test) and re-run.
 */
class PixelRuleGuardTest {

    private val uiSourceDir = File("app/src/main/java/com/agoria/app/ui")
    private val whitelistedFile = "AgoriaTheme.kt"

    // Forbidden: Material widgets / round shapes that break the pixel look.
    private val forbidden = listOf(
        "RoundedCornerShape(",
        "CircleShape",
        "AlertDialog(",
        "OutlinedTextField(",
        "CircularProgressIndicator(",
        "LinearProgressIndicator(",
        "TextButton(",
        "FilledTonalButton(",
        "TabRow(",
    )

    @Test
    fun uiDirectoryHasNoForbiddenMaterialWidgets() {
        val violations = mutableListOf<String>()
        if (uiSourceDir.exists()) {
            walk(uiSourceDir, violations)
        }
        assertTrue(
            "Pixel rule violations found in app/src/main/java/com/agoria/app/ui/:\n" +
                violations.joinToString("\n") +
                "\nFix the source file (replace Material widget with a Pixel* equivalent) or add the file to the whitelist if intentional.",
            violations.isEmpty(),
        )
    }

    private fun walk(dir: File, violations: MutableList<String>) {
        dir.listFiles()?.forEach { file ->
            if (file.isDirectory) {
                walk(file, violations)
            } else if (file.extension == "kt") {
                scanFile(file, violations)
            }
        }
    }

    private fun scanFile(file: File, violations: MutableList<String>) {
        val fileName = file.name
        val text = file.readText()
        for (pattern in forbidden) {
            var index = 0
            while (true) {
                index = text.indexOf(pattern, index)
                if (index < 0) break
                // AgoriaTheme.kt is whitelisted for RoundedCornerShape( only (square theme shapes).
                val allowed = fileName == whitelistedFile && pattern == "RoundedCornerShape("
                if (!allowed) {
                    val line = text.substring(0, index).count { it == '\n' } + 1
                    violations.add("${file.path}:$pattern at line $line")
                }
                index += pattern.length
            }
        }
    }
}
