package com.example.codelens
import com.example.codelens.SupportedLanguage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CodeLensScreen() {
    var codeInput by remember { mutableStateOf("") }
    var userQuery by remember { mutableStateOf("") }
    var showResult by remember { mutableStateOf(false) }

    val analyzer = OfflineCodeAnalyzer
    val analysisResult by remember(codeInput, userQuery, showResult) {
        derivedStateOf {
            if (!showResult) null
            else buildCodeLensReport(codeInput, userQuery, analyzer)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "CodeLens",
            color = Color(0xFF38BDF8),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Offline code check, query answer aur execution diagram.",
            color = Color(0xFF94A3B8),
            fontSize = 14.sp
        )

        OutlinedTextField(
            value = codeInput,
            onValueChange = {
                codeInput = it
                showResult = false
            },
            label = { Text("Code paste karo") },
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            textStyle = LocalTextStyle.current.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                color = Color.White
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF38BDF8),
                unfocusedBorderColor = Color(0xFF334155),
                focusedLabelColor = Color(0xFF38BDF8),
                unfocusedLabelColor = Color(0xFF94A3B8)
            )
        )

        OutlinedTextField(
            value = userQuery,
            onValueChange = {
                userQuery = it
                showResult = false
            },
            label = { Text("Aapki query (e.g. loop, null, complexity, bug)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF22C55E),
                unfocusedBorderColor = Color(0xFF334155),
                focusedLabelColor = Color(0xFF22C55E),
                unfocusedLabelColor = Color(0xFF94A3B8),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { showResult = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
            ) {
                Text("Analyze", color = Color.White, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = {
                    codeInput = """
                        fun process(items: List<String>?): Int {
                            var count = 0
                            if (items == null) return 0
                            for (item in items) {
                                if (item.isNotEmpty()) count++
                            }
                            return count
                        }
                    """.trimIndent()
                    userQuery = "loop aur null handling check karo"
                    showResult = true
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Sample", color = Color(0xFF38BDF8))
            }
        }

        analysisResult?.let { report ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Query Response",
                        color = Color(0xFF22C55E),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Query: ${report.queryLabel}",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp
                    )
                    Text(
                        text = report.queryAnswer,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Text(
                        text = report.summaryLine,
                        color = Color(0xFFCBD5E1),
                        fontSize = 13.sp
                    )
                    report.findings.forEach { finding ->
                        Text(
                            text = "• $finding",
                            color = Color(0xFFFDE68A),
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Diagram View",
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    FlowDiagramView(steps = report.diagramSteps)
                }
            }
        }
    }
}

private data class CodeLensReport(
    val queryLabel: String,
    val queryAnswer: String,
    val summaryLine: String,
    val findings: List<String>,
    val diagramSteps: List<String>
)

private fun buildCodeLensReport(
    code: String,
    query: String,
    analyzer: OfflineCodeAnalyzer = OfflineCodeAnalyzer
): CodeLensReport {
    val cleanQuery = query.trim().ifEmpty { "General code review" }
    val qLower = cleanQuery.lowercase()

    if (code.isBlank()) {
        return CodeLensReport(
            queryLabel = cleanQuery,
            queryAnswer = "Code empty hai — pehle snippet paste karo ya 'Sample' dabao.",
            summaryLine = "0 lines analyzed",
            findings = emptyList(),
            diagramSteps = listOf("Start", "No Code Found", "End")
        )
    }

    val analyzerNotes = runCatching {
        listOf(analyzer.analyze(code, SupportedLanguage.KOTLIN).toString().take(180))
    }.getOrDefault(emptyList())

    val lines = code.lines()
    val nonEmptyCount = lines.count { it.isNotBlank() }
    val hasLoop = code.contains("for ") || code.contains("while ") || code.contains(".forEach")
    val hasBranch = code.contains("if ") || code.contains("when ") || code.contains("switch")
    val hasReturn = code.contains("return")
    val hasNullable = code.contains("?") || code.contains("null", ignoreCase = true)

    val queryAnswer = when {
        "loop" in qLower || "complexity" in qLower || "slow" in qLower ->
            if (hasLoop) "Loop/iteration detect hua hai; nested loops ho to complexity O(n^2) ja sakti hai."
            else "Explicit loop nahi mila; linear/constant flow lag raha hai."
        "null" in qLower || "crash" in qLower || "npe" in qLower ->
            if (hasNullable) "Nullable/null references maujood hain; safe call (?.) ya early guard check verify karo."
            else "Direct null markers kam dikhe; input validation phir bhi check karo."
        "bug" in qLower || "error" in qLower || "fix" in qLower ->
            "Branches ($hasBranch), loops ($hasLoop) aur returns ($hasReturn) ke edge cases check karo."
        else ->
            "Query '$cleanQuery' ke hisaab se code ka structure $nonEmptyCount active lines par mapped hai."
    }

    val findings = buildList {
        if (hasNullable) add("Null/nullable handling present")
        if (hasLoop) add("Loop construct detected")
        if (hasBranch) add("Conditional branch detected")
        addAll(analyzerNotes)
    }

    val steps = buildList {
        add("Entry")
        if (hasBranch) add("Condition Check")
        if (hasLoop) add("Loop Block")
        add("Core Logic")
        if (hasReturn) add("Return / Exit") else add("End")
    }

    return CodeLensReport(
        queryLabel = cleanQuery,
        queryAnswer = queryAnswer,
        summaryLine = "Active lines: $nonEmptyCount | Branches: $hasBranch | Loops: $hasLoop",
        findings = findings.distinct(),
        diagramSteps = steps
    )
}

@Composable
private fun FlowDiagramView(steps: List<String>) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        steps.forEachIndexed { index, label ->
            Box(
                modifier = Modifier
                    .width(230.dp)
                    .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}. $label",
                    color = Color(0xFFE2E8F0),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (index < steps.lastIndex) {
                Canvas(
                    modifier = Modifier
                        .width(24.dp)
                        .height(26.dp)
                ) {
                    val midX = size.width / 2
                    drawLine(
                        color = Color(0xFF38BDF8),
                        start = Offset(midX, 0f),
                        end = Offset(midX, size.height - 6f),
                        strokeWidth = 3f
                    )
                    val arrowHead = Path().apply {
                        moveTo(midX - 6f, size.height - 10f)
                        lineTo(midX + 6f, size.height - 10f)
                        lineTo(midX, size.height)
                        close()
                    }
                    drawPath(arrowHead, color = Color(0xFF38BDF8))
                }
            }
        }
    }
}
