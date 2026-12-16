package com.example.snakegame.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.snakegame.model.Direction
import com.example.snakegame.model.Position
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

val FigmaSnakePurple = Color(0xFF664BA6)

fun DrawScope.drawFigmaSnake(
    snake: List<Position>,
    prevSnake: List<Position> = snake,
    direction: Direction,
    prevDirection: Direction = direction,
    moveProgress: Float = 1f,
    wavePhase: Float = 0f,
    eyeBlinkScaleY: Float = 1f,
    gulpProgress: Float = 1f,
    foodPos: Position? = null,
    isGameOver: Boolean = false,
    cols: Int,
    rows: Int,
    cellWidth: Float,
    cellHeight: Float,
    snakeColor: Color,
    eyeScleraColor: Color,
    eyePupilColor: Color,
) {
    if (snake.isEmpty()) return

    val cellMin = min(cellWidth, cellHeight)
    val gapInset = cellMin * 0.035f
    val segW = cellWidth - (gapInset * 2f)
    val segH = cellHeight - (gapInset * 2f)
    val segMin = min(segW, segH)

    val rStraight = segMin * 0.34f
    val rSmall = segMin * 0.12f
    val rOuterCorner = segMin * 0.86f
    val rTailTip = segMin * 0.50f

    val canAnimateStep = isSingleStepTransition(prevSnake, snake, cols, rows) && moveProgress < 0.999f
    val t = if (canAnimateStep) moveProgress.coerceIn(0f, 1f) else 1f
    val grew = snake.size > prevSnake.size

    // 1. Stary ogon płynnie chowający się w stronę nowego ogona (gdy wąż nie urósł)
    if (canAnimateStep && !grew && prevSnake.size >= 2 && snake.size >= 2) {
        val oldTail = prevSnake.last()
        val newTail = snake.last()
        val tailRadii = computeTailRadii(prevSnake.lastIndex, prevSnake, cols, rows, rStraight, rSmall, rTailTip)
        val tailScale = lerpFloat(1f, 0.72f, t * t)

        drawMovingCell(
            from = oldTail,
            to = newTail,
            t = t,
            cols = cols,
            rows = rows,
            cellWidth = cellWidth,
            cellHeight = cellHeight,
            gapInset = gapInset,
            segW = segW,
            segH = segH,
            radii = tailRadii,
            scale = tailScale,
            color = snakeColor,
        )
    }

    // 2. Segmenty ciała od ogona do szyi (głowa na końcu, zawsze na wierzchu)
    val gulpWaveCenter = if (gulpProgress < 1f) {
        gulpProgress * snake.size.coerceAtMost(10).toFloat()
    } else {
        -100f
    }

    for (index in snake.lastIndex downTo 1) {
        val pos = snake[index]
        val left = (pos.x * cellWidth) + gapInset
        val top = (pos.y * cellHeight) + gapInset

        val radii = if (index == snake.lastIndex) {
            val targetTailRadii = computeTailRadii(index, snake, cols, rows, rStraight, rSmall, rTailTip)
            if (canAnimateStep && !grew && prevSnake.lastIndex - 1 >= 1) {
                val prevBodyRadii = computeBodyRadii(
                    index = prevSnake.lastIndex - 1,
                    snake = prevSnake,
                    cols = cols,
                    rows = rows,
                    rStraight = rStraight,
                    rSmall = rSmall,
                    rOuterCorner = rOuterCorner,
                )
                lerpQuadRadii(prevBodyRadii, targetTailRadii, t)
            } else {
                targetTailRadii
            }
        } else {
            computeBodyRadii(index, snake, cols, rows, rStraight, rSmall, rOuterCorner)
        }

        // Szyja (index == 1) wyłania się spod głowy w trakcie kroku, żeby nie wystawać przy t = 0
        val neckRevealScale = if (canAnimateStep && index == 1) {
            lerpFloat(0.62f, 1f, min(1f, t * 1.35f))
        } else {
            1f
        }

        val breath = 1f + (0.022f * sin(wavePhase - (index * 0.65f)))
        val gulpBoost = if (gulpProgress < 1f) {
            val dist = abs(index - gulpWaveCenter)
            if (dist < 1.6f) {
                0.14f * (1f - (dist / 1.6f)) * sin(gulpProgress * PI).toFloat().coerceAtLeast(0.35f)
            } else {
                0f
            }
        } else {
            0f
        }
        val segmentScale = neckRevealScale * (breath + gulpBoost)

        val cx = left + (segW * 0.5f)
        val cy = top + (segH * 0.5f)
        withTransform(
            transformBlock = {
                scale(scaleX = segmentScale, scaleY = segmentScale, pivot = Offset(cx, cy))
            },
        ) {
            drawRoundedSegment(
                left = left,
                top = top,
                segW = segW,
                segH = segH,
                radii = radii,
                color = snakeColor,
            )
        }
    }

    // 3. Animowana głowa (płynny ruch, płynny obrót na zakrętach, mruganie i śledzenie jedzenia)
    val targetHead = snake.first()
    val resolvedTargetDir = if (snake.size >= 2) {
        oppositeOf(directionBetween(targetHead, snake[1], cols, rows)) ?: direction
    } else {
        direction
    }
    val startHead = if (canAnimateStep) prevSnake.first() else targetHead
    val resolvedStartDir = if (canAnimateStep && prevSnake.size >= 2) {
        oppositeOf(directionBetween(startHead, prevSnake[1], cols, rows)) ?: prevDirection
    } else {
        resolvedTargetDir
    }

    val startAngle = directionToDegrees(resolvedStartDir)
    val endAngle = directionToDegrees(resolvedTargetDir)
    val turnT = if (canAnimateStep) min(1f, t * 1.65f) else 1f
    val headRotation = lerpAngleDegrees(startAngle, endAngle, turnT)

    val headBreath = 1f + (0.025f * sin(wavePhase))
    val headGulp = if (gulpProgress < 0.35f) {
        0.12f * sin((gulpProgress / 0.35f) * PI).toFloat()
    } else {
        0f
    }
    val headScale = headBreath + headGulp

    val lookOffsetLocal = computeLocalLookOffset(
        headPos = targetHead,
        foodPos = foodPos,
        headRotationDegrees = headRotation,
    )

    val dx = targetHead.x - startHead.x
    val dy = targetHead.y - startHead.y
    val wraps = abs(dx) > 1 || abs(dy) > 1

    if (!wraps) {
        val hx = lerpFloat(startHead.x.toFloat(), targetHead.x.toFloat(), t)
        val hy = lerpFloat(startHead.y.toFloat(), targetHead.y.toFloat(), t)
        drawFigmaSnakeHead(
            centerX = (hx + 0.5f) * cellWidth,
            centerY = (hy + 0.5f) * cellHeight,
            rotationDegrees = headRotation,
            headScale = headScale,
            eyeBlinkScaleY = eyeBlinkScaleY,
            lookOffsetLocal = lookOffsetLocal,
            isGameOver = isGameOver,
            cellWidth = cellWidth,
            cellHeight = cellHeight,
            snakeColor = snakeColor,
            eyeScleraColor = eyeScleraColor,
            eyePupilColor = eyePupilColor,
        )
    } else {
        val stepX = wrapStep(dx, cols)
        val stepY = wrapStep(dy, rows)
        clipRect(0f, 0f, size.width, size.height) {
            // Głowa wychodząca poza krawędź
            drawFigmaSnakeHead(
                centerX = (startHead.x + (stepX * t) + 0.5f) * cellWidth,
                centerY = (startHead.y + (stepY * t) + 0.5f) * cellHeight,
                rotationDegrees = headRotation,
                headScale = headScale,
                eyeBlinkScaleY = eyeBlinkScaleY,
                lookOffsetLocal = lookOffsetLocal,
                isGameOver = isGameOver,
                cellWidth = cellWidth,
                cellHeight = cellHeight,
                snakeColor = snakeColor,
                eyeScleraColor = eyeScleraColor,
                eyePupilColor = eyePupilColor,
            )
            // Głowa wchodząca z przeciwnej krawędzi
            drawFigmaSnakeHead(
                centerX = (targetHead.x - (stepX * (1f - t)) + 0.5f) * cellWidth,
                centerY = (targetHead.y - (stepY * (1f - t)) + 0.5f) * cellHeight,
                rotationDegrees = headRotation,
                headScale = headScale,
                eyeBlinkScaleY = eyeBlinkScaleY,
                lookOffsetLocal = lookOffsetLocal,
                isGameOver = isGameOver,
                cellWidth = cellWidth,
                cellHeight = cellHeight,
                snakeColor = snakeColor,
                eyeScleraColor = eyeScleraColor,
                eyePupilColor = eyePupilColor,
            )
        }
    }
}

private fun DrawScope.drawMovingCell(
    from: Position,
    to: Position,
    t: Float,
    cols: Int,
    rows: Int,
    cellWidth: Float,
    cellHeight: Float,
    gapInset: Float,
    segW: Float,
    segH: Float,
    radii: QuadRadii,
    scale: Float,
    color: Color,
) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val wraps = abs(dx) > 1 || abs(dy) > 1

    fun drawAtGrid(gx: Float, gy: Float) {
        val left = (gx * cellWidth) + gapInset
        val top = (gy * cellHeight) + gapInset
        val cx = left + (segW * 0.5f)
        val cy = top + (segH * 0.5f)
        withTransform(
            transformBlock = {
                scale(scaleX = scale, scaleY = scale, pivot = Offset(cx, cy))
            },
        ) {
            drawRoundedSegment(left, top, segW, segH, radii, color)
        }
    }

    if (!wraps) {
        drawAtGrid(lerpFloat(from.x.toFloat(), to.x.toFloat(), t), lerpFloat(from.y.toFloat(), to.y.toFloat(), t))
    } else {
        val stepX = wrapStep(dx, cols)
        val stepY = wrapStep(dy, rows)
        clipRect(0f, 0f, size.width, size.height) {
            drawAtGrid(from.x + (stepX * t), from.y + (stepY * t))
            drawAtGrid(to.x - (stepX * (1f - t)), to.y - (stepY * (1f - t)))
        }
    }
}

private fun DrawScope.drawRoundedSegment(
    left: Float,
    top: Float,
    segW: Float,
    segH: Float,
    radii: QuadRadii,
    color: Color,
) {
    val segmentPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = left,
                top = top,
                right = left + segW,
                bottom = top + segH,
                topLeftCornerRadius = CornerRadius(radii.topLeft, radii.topLeft),
                topRightCornerRadius = CornerRadius(radii.topRight, radii.topRight),
                bottomRightCornerRadius = CornerRadius(radii.bottomRight, radii.bottomRight),
                bottomLeftCornerRadius = CornerRadius(radii.bottomLeft, radii.bottomLeft),
            )
        )
    }
    drawPath(path = segmentPath, color = color)
}

private fun DrawScope.drawFigmaSnakeHead(
    centerX: Float,
    centerY: Float,
    rotationDegrees: Float,
    headScale: Float,
    eyeBlinkScaleY: Float,
    lookOffsetLocal: Offset,
    isGameOver: Boolean,
    cellWidth: Float,
    cellHeight: Float,
    snakeColor: Color,
    eyeScleraColor: Color,
    eyePupilColor: Color,
) {
    val cellMin = min(cellWidth, cellHeight)

    // Głowa lekko szersza niż segment ciała, zgodnie z proporcjami z Figmy
    val headLength = cellMin * 1.08f
    val headBreadth = cellMin * 1.22f

    withTransform(
        transformBlock = {
            rotate(degrees = rotationDegrees, pivot = Offset(centerX, centerY))
            scale(scaleX = headScale, scaleY = headScale, pivot = Offset(centerX, centerY))
        },
    ) {
        // Lekkie przesunięcie w przód (w lewo), aby zachować odstęp od pierwszego segmentu ciała
        val left = centerX - (headLength * 0.52f)
        val top = centerY - (headBreadth * 0.50f)

        fun pt(nx: Float, ny: Float) = Offset(
            x = left + (nx * headLength),
            y = top + (ny * headBreadth),
        )

        val vertices = listOf(
            pt(0.00f, 0.38f), // Górna krawędź pyska
            pt(0.58f, 0.00f), // Górny szczyt głowy
            pt(1.00f, 0.32f), // Górny tył głowy
            pt(1.00f, 0.68f), // Dolny tył głowy
            pt(0.58f, 1.00f), // Dolny szczyt głowy
            pt(0.00f, 0.62f), // Dolna krawędź pyska
        )
        val cornerTrims = listOf(
            headBreadth * 0.14f, // Górna krawędź pyska
            headBreadth * 0.22f, // Górny szczyt
            headBreadth * 0.18f, // Górny tył
            headBreadth * 0.18f, // Dolny tył
            headBreadth * 0.22f, // Dolny szczyt
            headBreadth * 0.14f, // Dolna krawędź pyska
        )

        val headPath = buildRoundedPolygonPath(vertices, cornerTrims)
        drawPath(path = headPath, color = snakeColor)

        // Oczy w całości wewnątrz głowy (z mruganiem, śledzeniem jedzenia lub X przy Game Over)
        val eyeRadius = headBreadth * 0.088f
        val pupilRadius = eyeRadius * 0.44f
        val eyeX = left + (headLength * 0.27f)
        val topEyeCenter = Offset(eyeX, top + (headBreadth * 0.34f))
        val bottomEyeCenter = Offset(eyeX, top + (headBreadth * 0.66f))

        val effectiveBlink = if (isGameOver) 1f else eyeBlinkScaleY.coerceIn(0.10f, 1f)
        val pupilForwardShift = eyeRadius * 0.28f
        val pupilInwardShift = eyeRadius * 0.08f
        val foodShiftX = lookOffsetLocal.x * (eyeRadius * 0.20f)
        val foodShiftY = lookOffsetLocal.y * (eyeRadius * 0.20f)

        listOf(
            topEyeCenter to pupilInwardShift,
            bottomEyeCenter to -pupilInwardShift,
        ).forEach { (eyeCenter, inwardY) ->
            withTransform(
                transformBlock = {
                    scale(scaleX = 1f, scaleY = effectiveBlink, pivot = eyeCenter)
                },
            ) {
                drawCircle(color = eyeScleraColor, radius = eyeRadius, center = eyeCenter)

                if (isGameOver) {
                    val crossHalf = eyeRadius * 0.42f
                    val strokeW = eyeRadius * 0.22f
                    drawLine(
                        color = eyePupilColor,
                        start = Offset(eyeCenter.x - crossHalf, eyeCenter.y - crossHalf),
                        end = Offset(eyeCenter.x + crossHalf, eyeCenter.y + crossHalf),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = eyePupilColor,
                        start = Offset(eyeCenter.x - crossHalf, eyeCenter.y + crossHalf),
                        end = Offset(eyeCenter.x + crossHalf, eyeCenter.y - crossHalf),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                    )
                } else {
                    drawCircle(
                        color = eyePupilColor,
                        radius = pupilRadius,
                        center = Offset(
                            x = eyeCenter.x - pupilForwardShift + foodShiftX,
                            y = eyeCenter.y + inwardY + foodShiftY,
                        ),
                    )
                }
            }
        }
    }
}

private fun computeBodyRadii(
    index: Int,
    snake: List<Position>,
    cols: Int,
    rows: Int,
    rStraight: Float,
    rSmall: Float,
    rOuterCorner: Float,
): QuadRadii {
    val pos = snake[index]
    val dirToPrev = directionBetween(pos, snake[index - 1], cols, rows)
    val dirToNext = directionBetween(pos, snake[index + 1], cols, rows)

    return if (dirToPrev != null && dirToNext != null && !areOpposite(dirToPrev, dirToNext) && dirToPrev != dirToNext) {
        when (setOf(dirToPrev, dirToNext)) {
            setOf(Direction.LEFT, Direction.DOWN) ->
                QuadRadii(rSmall, rOuterCorner, rSmall, rSmall)
            setOf(Direction.LEFT, Direction.UP) ->
                QuadRadii(rSmall, rSmall, rOuterCorner, rSmall)
            setOf(Direction.RIGHT, Direction.DOWN) ->
                QuadRadii(rOuterCorner, rSmall, rSmall, rSmall)
            setOf(Direction.RIGHT, Direction.UP) ->
                QuadRadii(rSmall, rSmall, rSmall, rOuterCorner)
            else -> QuadRadii(rStraight, rStraight, rStraight, rStraight)
        }
    } else {
        QuadRadii(rStraight, rStraight, rStraight, rStraight)
    }
}

private fun computeTailRadii(
    index: Int,
    snake: List<Position>,
    cols: Int,
    rows: Int,
    rStraight: Float,
    rSmall: Float,
    rTailTip: Float,
): QuadRadii {
    val pos = snake[index]
    return when (directionBetween(pos, snake[index - 1], cols, rows)) {
        Direction.UP -> QuadRadii(rSmall, rSmall, rTailTip, rTailTip)
        Direction.DOWN -> QuadRadii(rTailTip, rTailTip, rSmall, rSmall)
        Direction.LEFT -> QuadRadii(rSmall, rTailTip, rTailTip, rSmall)
        Direction.RIGHT -> QuadRadii(rTailTip, rSmall, rSmall, rTailTip)
        null -> QuadRadii(rStraight, rStraight, rStraight, rStraight)
    }
}

private fun isSingleStepTransition(
    prevSnake: List<Position>,
    snake: List<Position>,
    cols: Int,
    rows: Int,
): Boolean {
    if (prevSnake.size < 2 || snake.size < 2) return false
    if (snake.size != prevSnake.size && snake.size != prevSnake.size + 1) return false
    if (snake[1] != prevSnake[0]) return false
    return directionBetween(prevSnake[0], snake[0], cols, rows) != null
}

private fun computeLocalLookOffset(
    headPos: Position,
    foodPos: Position?,
    headRotationDegrees: Float,
): Offset {
    if (foodPos == null || foodPos == headPos) return Offset.Zero
    val dx = (foodPos.x - headPos.x).toFloat()
    val dy = (foodPos.y - headPos.y).toFloat()
    val len = hypot(dx, dy)
    if (len < 0.001f) return Offset.Zero
    val nx = dx / len
    val ny = dy / len

    // Obrót wektora ze świata gry do lokalnego układu głowy (obróconej o headRotationDegrees)
    val rad = (-headRotationDegrees * PI / 180.0)
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    return Offset(
        x = (nx * cosA) - (ny * sinA),
        y = (nx * sinA) + (ny * cosA),
    )
}

private fun buildRoundedPolygonPath(points: List<Offset>, trims: List<Float>): Path {
    val path = Path()
    val count = points.size
    if (count < 3) return path

    for (i in 0 until count) {
        val prev = points[(i - 1 + count) % count]
        val curr = points[i]
        val next = points[(i + 1) % count]

        val v1 = prev - curr
        val v2 = next - curr
        val len1 = v1.getDistance()
        val len2 = v2.getDistance()

        val trim = min(trims[i], min(len1, len2) * 0.48f)
        val pStart = curr + Offset(v1.x / len1 * trim, v1.y / len1 * trim)
        val pEnd = curr + Offset(v2.x / len2 * trim, v2.y / len2 * trim)

        if (i == 0) {
            path.moveTo(pStart.x, pStart.y)
        } else {
            path.lineTo(pStart.x, pStart.y)
        }

        // Cubic Bezier zaokrąglający narożnik w stylu Figmy
        val c1 = pStart + ((curr - pStart) * 0.58f)
        val c2 = pEnd + ((curr - pEnd) * 0.58f)
        path.cubicTo(c1.x, c1.y, c2.x, c2.y, pEnd.x, pEnd.y)
    }
    path.close()
    return path
}

private fun directionBetween(from: Position, to: Position, cols: Int, rows: Int): Direction? {
    val dx = to.x - from.x
    val dy = to.y - from.y
    return when {
        dx == 1 || dx == -(cols - 1) -> Direction.RIGHT
        dx == -1 || dx == (cols - 1) -> Direction.LEFT
        dy == 1 || dy == -(rows - 1) -> Direction.DOWN
        dy == -1 || dy == (rows - 1) -> Direction.UP
        else -> null
    }
}

private fun wrapStep(delta: Int, limit: Int): Float = when {
    delta == 1 -> 1f
    delta == -1 -> -1f
    delta == -(limit - 1) -> 1f
    delta == (limit - 1) -> -1f
    else -> 0f
}

private fun directionToDegrees(direction: Direction): Float = when (direction) {
    Direction.LEFT -> 0f
    Direction.UP -> 90f
    Direction.RIGHT -> 180f
    Direction.DOWN -> 270f
}

private fun lerpAngleDegrees(start: Float, end: Float, t: Float): Float {
    var delta = (end - start) % 360f
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return start + (delta * t)
}

private fun lerpFloat(start: Float, end: Float, t: Float): Float = start + ((end - start) * t)

private fun lerpQuadRadii(start: QuadRadii, end: QuadRadii, t: Float): QuadRadii = QuadRadii(
    topLeft = lerpFloat(start.topLeft, end.topLeft, t),
    topRight = lerpFloat(start.topRight, end.topRight, t),
    bottomRight = lerpFloat(start.bottomRight, end.bottomRight, t),
    bottomLeft = lerpFloat(start.bottomLeft, end.bottomLeft, t),
)

private fun oppositeOf(dir: Direction?): Direction? = when (dir) {
    Direction.UP -> Direction.DOWN
    Direction.DOWN -> Direction.UP
    Direction.LEFT -> Direction.RIGHT
    Direction.RIGHT -> Direction.LEFT
    null -> null
}

private fun areOpposite(a: Direction, b: Direction): Boolean = oppositeOf(a) == b

private data class QuadRadii(
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float,
)

@Preview(name = "Figma Snake Pose")
@Composable
private fun FigmaSnakePosePreview() {
    Box(
        modifier = Modifier
            .size(300.dp)
            .background(Color(0xFF1E1E1E))
            .padding(24.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 4
            val rows = 4
            val cellW = size.width / cols
            val cellH = size.height / rows
            val sampleSnake = listOf(
                Position(1, 1),
                Position(2, 1),
                Position(3, 1),
                Position(3, 2),
                Position(3, 3),
            )
            drawFigmaSnake(
                snake = sampleSnake,
                direction = Direction.LEFT,
                cols = cols,
                rows = rows,
                cellWidth = cellW,
                cellHeight = cellH,
                snakeColor = FigmaSnakePurple,
                eyeScleraColor = Color.White,
                eyePupilColor = Color.Black,
            )
        }
    }
}

@Preview(name = "Figma Snake Mid-Step Animation")
@Composable
private fun FigmaSnakeMidStepPreview() {
    Box(
        modifier = Modifier
            .size(300.dp)
            .background(Color(0xFF1E1E1E))
            .padding(24.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 5
            val rows = 5
            val cellW = size.width / cols
            val cellH = size.height / rows
            val prevSnake = listOf(
                Position(2, 1),
                Position(3, 1),
                Position(3, 2),
                Position(3, 3),
                Position(3, 4),
            )
            val nextSnake = listOf(
                Position(1, 1),
                Position(2, 1),
                Position(3, 1),
                Position(3, 2),
                Position(3, 3),
            )
            drawFigmaSnake(
                snake = nextSnake,
                prevSnake = prevSnake,
                direction = Direction.LEFT,
                prevDirection = Direction.UP,
                moveProgress = 0.55f,
                gulpProgress = 0.25f,
                cols = cols,
                rows = rows,
                cellWidth = cellW,
                cellHeight = cellH,
                snakeColor = FigmaSnakePurple,
                eyeScleraColor = Color.White,
                eyePupilColor = Color.Black,
            )
        }
    }
}

@Preview(name = "Figma Snake Multi-Turn Board")
@Composable
private fun FigmaSnakeBoardPreview() {
    Box(
        modifier = Modifier
            .size(280.dp)
            .aspectRatio(1f)
            .background(Color(0xFF1C1B1F))
            .padding(16.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 8
            val rows = 8
            val cellW = size.width / cols
            val cellH = size.height / rows
            for (x in 0 until cols) {
                for (y in 0 until rows) {
                    drawRect(
                        color = if ((x + y) % 2 == 0) Color(0xFF2B2930) else Color(0xFF232128),
                        topLeft = Offset(x * cellW, y * cellH),
                        size = Size(cellW, cellH),
                    )
                }
            }
            val sampleSnake = listOf(
                Position(2, 2),
                Position(2, 3),
                Position(2, 4),
                Position(3, 4),
                Position(4, 4),
                Position(4, 3),
                Position(5, 3),
                Position(6, 3),
                Position(6, 4),
                Position(6, 5),
            )
            drawFigmaSnake(
                snake = sampleSnake,
                direction = Direction.UP,
                cols = cols,
                rows = rows,
                cellWidth = cellW,
                cellHeight = cellH,
                snakeColor = FigmaSnakePurple,
                eyeScleraColor = Color.White,
                eyePupilColor = Color.Black,
            )
        }
    }
}
