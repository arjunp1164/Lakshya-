package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ArjunaFormattedMessage(
    rawText: String,
    modifier: Modifier = Modifier,
    textColor: Color = Color(0xFFE6EAF2),
    goldAccent: Color = Color(0xFFF5B841)
) {
    val lines = rawText.lines()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        lines.forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> {
                    Spacer(modifier = Modifier.height(2.dp))
                }
                trimmed.startsWith("Final Answer:", ignoreCase = true) ||
                trimmed.startsWith("Answer:", ignoreCase = true) -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = goldAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = parseBoldGoldMarkdown(trimmed, goldAccent, forceBold = true),
                            color = goldAccent,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                trimmed.matches(Regex("^Step\\s+\\d+[:.].*", RegexOption.IGNORE_CASE)) -> {
                    Text(
                        text = trimmed.replace("**", ""),
                        color = goldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                else -> {
                    Text(
                        text = parseBoldGoldMarkdown(line, goldAccent),
                        color = textColor,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp
                    )
                }
            }
        }
    }
}

private fun parseBoldGoldMarkdown(
    text: String,
    goldColor: Color,
    forceBold: Boolean = false
): AnnotatedString {
    return buildAnnotatedString {
        val parts = text.split("**")
        parts.forEachIndexed { index, part ->
            val isBold = forceBold || (index % 2 == 1 && index < parts.lastIndex)
            if (isBold) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = goldColor)) {
                    append(part)
                }
            } else {
                append(part)
            }
        }
    }
}
