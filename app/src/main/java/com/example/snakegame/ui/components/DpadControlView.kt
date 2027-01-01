package com.example.snakegame.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun DpadControlView(
    onChoose: () -> Unit,
    onBack: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    modifier: Modifier = Modifier,
    onLeft: () -> Unit = {},
    onRight: () -> Unit = {},
    compact: Boolean = false,
) {
    val buttonSize = if (compact) 40.dp else 48.dp
    val spacing = if (compact) 4.dp else 8.dp
    val actionPadding = if (compact) PaddingValues(horizontal = 12.dp, vertical = 4.dp) else ButtonDefaults.ContentPadding

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onChoose,
                shape = RoundedCornerShape(8.dp),
                contentPadding = actionPadding,
                modifier = if (compact) Modifier.height(36.dp) else Modifier,
            ) {
                Text("Wybierz")
            }
            OutlinedButton(
                onClick = onUp,
                modifier = Modifier.size(buttonSize),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(8.dp),
            ) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Up")
            }
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(8.dp),
                contentPadding = actionPadding,
                modifier = if (compact) Modifier.height(36.dp) else Modifier,
            ) {
                Text("Wstecz")
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onLeft,
                modifier = Modifier.size(buttonSize),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(8.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Left")
            }
            OutlinedButton(
                onClick = onChoose,
                modifier = Modifier.size(buttonSize),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 10.dp else 12.dp)
                        .background(MaterialTheme.colorScheme.outline, RoundedCornerShape(50.dp)),
                )
            }
            OutlinedButton(
                onClick = onRight,
                modifier = Modifier.size(buttonSize),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(8.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Right")
            }
        }

        OutlinedButton(
            onClick = onDown,
            modifier = Modifier.size(buttonSize),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(8.dp),
        ) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Down")
        }
    }
}
