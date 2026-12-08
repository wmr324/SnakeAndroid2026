package com.example.snakegame.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MenuWithScrollbar(
    selectedIndex: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )

        // Pokaż suwak tylko wtedy, gdy elementów jest więcej niż 4 (czyli gdy faktycznie zajmują dużo miejsca)
        if (itemCount > 4) {
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(200.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(50.dp)
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                val fraction = selectedIndex.toFloat() / (itemCount - 1)
                val maxOffset = 176f // 200 - 24 height of thumb
                val offsetY = (fraction * maxOffset).dp

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .offset(y = offsetY)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50.dp)
                        )
                )
            }
        }
    }
}
