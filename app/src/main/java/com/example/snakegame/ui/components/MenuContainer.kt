package com.example.snakegame.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MenuContainer(
    selectedIndex: Int,
    itemCount: Int,
    showKeypad: Boolean,
    showDpad: Boolean,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit
) {
    val isConstrained = showKeypad || showDpad
    val listState = rememberLazyListState()

    val safeSelectedIndex = if (itemCount > 0) selectedIndex.coerceIn(0, itemCount - 1) else 0

    // Automatyczne przewijanie listy do zaznaczonego elementu
    LaunchedEffect(safeSelectedIndex, itemCount) {
        if (itemCount > 0) {
            listState.animateScrollToItem(safeSelectedIndex)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .let {
                    if (isConstrained) {
                        it.heightIn(max = 300.dp)
                    } else {
                        it
                    }
                },
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .let {
                            if (isConstrained) {
                                it.heightIn(max = 280.dp)
                            } else {
                                it.heightIn(max = 320.dp)
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content
                )

                if (isConstrained && itemCount > 3) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(180.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(50.dp)
                            ),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val fraction = safeSelectedIndex.toFloat() / (itemCount - 1)
                        val maxOffset = 156f // 180 - 24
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
    }
}
