package com.example.snakegame.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun KeypadView(
    onKeyClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val keys = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("*", "0", "#"),
    )

    val rowHeight = if (compact) 34.dp else 40.dp
    val spacing = if (compact) 4.dp else 6.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        keys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
            ) {
                row.forEach { key ->
                    OutlinedButton(
                        onClick = { onKeyClick(key) },
                        modifier = Modifier
                            .weight(1f)
                            .height(rowHeight),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(text = key, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
