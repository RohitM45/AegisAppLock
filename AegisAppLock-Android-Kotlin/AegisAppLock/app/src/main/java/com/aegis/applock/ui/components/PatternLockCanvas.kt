package com.aegis.applock.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.hypot

/**
 * Hardware-accelerated Compose Canvas 3x3 pattern gesture lock.
 * Automatically interpolates intermediate nodes (e.g. 0 -> 2 visits 1) to match standard Android UX.
 */
@Composable
fun PatternLockCanvas(
    isError: Boolean = false,
    onPatternComplete: (List<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val selectedNodes = remember { mutableStateListOf<Int>() }
    var currentTouchOffset by remember { mutableStateOf<Offset?>(null) }
    var nodeCenters by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val activeColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val idleDotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val lineColor = activeColor.copy(alpha = 0.85f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        selectedNodes.clear()
                        currentTouchOffset = startOffset
                        hitTestNode(startOffset, nodeCenters, hitRadius = size.width * 0.11f)?.let { index ->
                            selectedNodes.add(index)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pos = change.position
                        currentTouchOffset = pos
                        val hit = hitTestNode(pos, nodeCenters, hitRadius = size.width * 0.11f)
                        if (hit != null && hit !in selectedNodes) {
                            // Fill intermediate skipped node on straight lines (e.g. 0 -> 2 adds 1)
                            selectedNodes.lastOrNull()?.let { prev ->
                                intermediateNode(prev, hit)?.let { mid ->
                                    if (mid !in selectedNodes) {
                                        selectedNodes.add(mid)
                                    }
                                }
                            }
                            selectedNodes.add(hit)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        currentTouchOffset = null
                        if (selectedNodes.isNotEmpty()) {
                            onPatternComplete(selectedNodes.toList())
                            selectedNodes.clear()
                        }
                    },
                    onDragCancel = {
                        currentTouchOffset = null
                        selectedNodes.clear()
                    }
                )
            }
    ) {
        val cellW = size.width / 3f
        val cellH = size.height / 3f
        val centers = List(9) { idx ->
            val row = idx / 3
            val col = idx % 3
            Offset(
                x = col * cellW + cellW / 2f,
                y = row * cellH + cellH / 2f
            )
        }
        nodeCenters = centers

        // Draw connecting segments between selected nodes
        for (i in 0 until selectedNodes.size - 1) {
            val from = centers[selectedNodes[i]]
            val to = centers[selectedNodes[i + 1]]
            drawLine(
                color = lineColor,
                start = from,
                end = to,
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )
        }

        // Draw live trailing segment to active finger position
        val lastIdx = selectedNodes.lastOrNull()
        val pointer = currentTouchOffset
        if (lastIdx != null && pointer != null) {
            drawLine(
                color = lineColor.copy(alpha = 0.55f),
                start = centers[lastIdx],
                end = pointer,
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
        }

        // Draw 9 grid nodes with outer halo when selected
        centers.forEachIndexed { idx, center ->
            val isSelected = idx in selectedNodes
            if (isSelected) {
                drawCircle(
                    color = activeColor.copy(alpha = 0.18f),
                    radius = size.width * 0.085f,
                    center = center
                )
                drawCircle(
                    color = activeColor,
                    radius = size.width * 0.085f,
                    center = center,
                    style = Stroke(width = 3f, join = StrokeJoin.Round)
                )
            }
            drawCircle(
                color = if (isSelected) activeColor else idleDotColor,
                radius = if (isSelected) 15f else 11f,
                center = center
            )
        }
    }
}

private fun hitTestNode(offset: Offset, centers: List<Offset>, hitRadius: Float): Int? {
    centers.forEachIndexed { index, center ->
        if (hypot(offset.x - center.x, offset.y - center.y) <= hitRadius) {
            return index
        }
    }
    return null
}

private fun intermediateNode(a: Int, b: Int): Int? {
    val rowA = a / 3
    val colA = a % 3
    val rowB = b / 3
    val colB = b % 3
    if ((rowA + rowB) % 2 == 0 && (colA + colB) % 2 == 0) {
        val midRow = (rowA + rowB) / 2
        val midCol = (colA + colB) / 2
        val candidate = midRow * 3 + midCol
        if (candidate != a && candidate != b) return candidate
    }
    return null
}
