package com.example.codelens

object OfflineCodeAnalyzer {
    fun analyze(source: String, language: SupportedLanguage): AnalysisReport {
        val lines = source.lines()
        val fnRegex = when (language) {
            SupportedLanguage.KOTLIN -> Regex("""\bfun\s+[A-Za-z_][A-Za-z0-9_]*""")
            SupportedLanguage.JAVA, SupportedLanguage.CPP ->
                Regex("""\b[A-Za-z_][A-Za-z0-9_<>\[\]]*\s+[A-Za-z_][A-Za-z0-9_]*\s*\([^;]*\)\s*\{""")
            SupportedLanguage.PYTHON -> Regex("""^\s*def\s+[A-Za-z_][A-Za-z0-9_]*""")
            SupportedLanguage.JAVASCRIPT -> Regex("""\bfunction\s+[A-Za-z_][A-Za-z0-9_]*""")
        }

        val issues = mutableListOf<CodeIssue>()
        lines.forEachIndexed { index, rawLine ->
            val lineNo = index + 1
            val trimmed = rawLine.trim()

            if (trimmed.contains("TODO", true) || trimmed.contains("FIXME", true)) {
                issues += CodeIssue(lineNo, "WARN", "Pending TODO/FIXME comment", "Resolve before release.")
            }
            if (language == SupportedLanguage.KOTLIN && trimmed.contains("!!")) {
                issues += CodeIssue(lineNo, "HIGH", "Non-null assertion (!!)", "Use ?. or ?: instead.")
            }
            if (rawLine.length > 120) {
                issues += CodeIssue(lineNo, "INFO", "Long line (>120 chars)", "Split for readability.")
            }
        }

        val fnCount = lines.count { fnRegex.containsMatchIn(it) }
        val complexity = when {
            lines.size > 250 || fnCount > 15 -> "High"
            lines.size > 80 || fnCount > 5 -> "Medium"
            else -> "Low"
        }

        return AnalysisReport(language, lines.size, fnCount, complexity, issues)
    }
}