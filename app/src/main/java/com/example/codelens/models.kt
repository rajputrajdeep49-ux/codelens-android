package com.example.codelens

enum class SupportedLanguage(val label: String) {
    KOTLIN("Kotlin"),
    JAVA("Java"),
    PYTHON("Python"),
    CPP("C++"),
    JAVASCRIPT("JavaScript")
}

data class CodeIssue(
    val line: Int,
    val severity: String,
    val title: String,
    val suggestion: String
)

data class AnalysisReport(
    val language: SupportedLanguage,
    val lineCount: Int,
    val functionCount: Int,
    val estimatedComplexity: String,
    val issues: List<CodeIssue>
)