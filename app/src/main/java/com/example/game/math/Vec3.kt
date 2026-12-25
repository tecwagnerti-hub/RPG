package com.example.game.math

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    operator fun unaryMinus() = Vec3(-x, -y, -z)

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z

    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )

    fun lengthSq(): Float = x * x + y * y + z * z
    fun length(): Float = sqrt(lengthSq())

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    companion object {
        val ZERO = Vec3(0f, 0f, 0f)
        val UP = Vec3(0f, 1f, 0f)
    }
}

data class Rgb(val r: Float, val g: Float, val b: Float) {
    fun scale(f: Float) = Rgb((r * f).coerceIn(0f, 1f), (g * f).coerceIn(0f, 1f), (b * f).coerceIn(0f, 1f))
    fun mix(o: Rgb, t: Float): Rgb {
        val k = t.coerceIn(0f, 1f)
        return Rgb(r + (o.r - r) * k, g + (o.g - g) * k, b + (o.b - b) * k)
    }
    fun jitter(amount: Float, seed: Int): Rgb {
        val h = hashFloat(seed) * 2f - 1f
        return Rgb(
            (r + h * amount).coerceIn(0f, 1f),
            (g + h * amount * 0.9f).coerceIn(0f, 1f),
            (b + h * amount * 0.8f).coerceIn(0f, 1f),
        )
    }

    companion object {
        fun fromHex(hex: Int): Rgb = Rgb(
            ((hex shr 16) and 0xFF) / 255f,
            ((hex shr 8) and 0xFF) / 255f,
            (hex and 0xFF) / 255f,
        )
    }
}

fun hashFloat(seed: Int): Float {
    var x = seed
    x = ((x ushr 16) xor x) * 0x45d9f3b
    x = ((x ushr 16) xor x) * 0x45d9f3b
    x = (x ushr 16) xor x
    return ((x and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat())
}

fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

fun clamp(v: Float, lo: Float, hi: Float): Float = v.coerceIn(lo, hi)

fun normalizeAngle(angleRad: Float): Float {
    var a = angleRad
    val twoPi = (2.0 * PI).toFloat()
    while (a > PI.toFloat()) a -= twoPi
    while (a < -PI.toFloat()) a += twoPi
    return a
}

fun lerpAngle(from: Float, to: Float, t: Float): Float {
    val diff = normalizeAngle(to - from)
    return from + diff * t.coerceIn(0f, 1f)
}

fun yawFromDir(dx: Float, dz: Float): Float = atan2(dx, dz)

fun dirFromYaw(yaw: Float): Vec3 = Vec3(sin(yaw), 0f, cos(yaw))

fun rotateY(v: Vec3, yaw: Float): Vec3 {
    val c = cos(yaw)
    val s = sin(yaw)
    return Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c)
}

fun rotateX(v: Vec3, pitch: Float): Vec3 {
    val c = cos(pitch)
    val s = sin(pitch)
    return Vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c)
}

fun rotateZ(v: Vec3, roll: Float): Vec3 {
    val c = cos(roll)
    val s = sin(roll)
    return Vec3(v.x * c - v.y * s, v.x * s + v.y * c, v.z)
}
