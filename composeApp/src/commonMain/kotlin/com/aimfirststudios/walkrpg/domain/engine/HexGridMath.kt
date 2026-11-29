package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class HexPoint(
    val x: Float,
    val y: Float,
)

object HexGridMath {
    private val SQRT3: Float = sqrt(3f)

    fun axialToPixel(coord: HexCoordinate, hexRadius: Float): HexPoint {
        val x = hexRadius * SQRT3 * (coord.q.toFloat() + coord.r.toFloat() * 0.5f)
        val y = hexRadius * 1.5f * coord.r.toFloat()
        return HexPoint(x = x, y = y)
    }

    fun pixelToAxial(x: Float, y: Float, hexRadius: Float): HexCoordinate {
        if (hexRadius <= 0f) return HexCoordinate.ORIGIN
        val fq = ((SQRT3 / 3f) * x - (y / 3f)) / hexRadius
        val fr = ((2f / 3f) * y) / hexRadius
        return axialRound(fq, fr)
    }

    fun hexVertices(center: HexPoint, radius: Float): List<HexPoint> =
        (0 until 6).map { index ->
            val angleRad = ((60f * index - 30f) * PI / 180.0).toFloat()
            HexPoint(
                x = center.x + radius * cos(angleRad),
                y = center.y + radius * sin(angleRad),
            )
        }

    private fun axialRound(fq: Float, fr: Float): HexCoordinate {
        val fs = -fq - fr
        var rq = fq.roundToInt()
        var rr = fr.roundToInt()
        val rs = fs.roundToInt()

        val qDiff = abs(rq - fq)
        val rDiff = abs(rr - fr)
        val sDiff = abs(rs - fs)

        if (qDiff > rDiff && qDiff > sDiff) {
            rq = -rr - rs
        } else if (rDiff > sDiff) {
            rr = -rq - rs
        }
        return HexCoordinate(q = rq, r = rr)
    }
}
