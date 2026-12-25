package com.lyrismet.incadent.core.dice

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.random.Random

// the throw, lengths are in sides of a die and a die weighs as if it was made of something light
private const val GRAVITY = 72f
private const val HAND_HEIGHT = 1.5f
private const val HAND_WIDTH = 0.9f
private const val HAND_OPENS = 0.22f
private const val FLIGHT_SECONDS = 0.55f
private const val AIM_TOP = 0.22f
private const val AIM_BOTTOM = 0.72f
private const val CROWD = 24

// dice that already lie on the table jump up one after another
private const val LIFT_DELAY = 0.12f
private const val LIFT_SECONDS = 0.4f
private const val MIN_LIFT = 12f
private const val MAX_LIFT = 17f
private const val LYING_HEIGHT = 0.5f

// the table
private const val IMPACT_SPEED = 1.4f
private const val HARD_IMPACT = 12f
private const val ROLL_RATE = 1.8f
private const val ROLL_GRIP = 0.65f
private const val ROLL_DRIVE = 16f
private const val FAST_ROLL = 6f
private const val ROLL_FRICTION = 13f
private const val SLIDE_FRICTION = 36f
private const val EDGE_PULL = 125f
private const val FULL_FALL = 0.06f
private const val NEAR_FLAT = QUARTER_TURN / 4
private const val SLAM_KEEPS = 0.35f
private const val ROLL_KEEPS = 0.88f
private const val YAW_DAMPING = 8f
private const val BOUNCE_OFF = 0.5f
private const val MAX_PUSH = 0.035f

private const val QUIET_SPIN = 0.6f
private const val QUIET_LEAN = 0.05f
private const val CLEARANCE = 0.001f
private const val DEGREE = QUARTER_TURN / 90
private const val FULL_TURN = 4 * QUARTER_TURN

// what differs from throw to throw
private const val MIN_TOSS = 8f
private const val MAX_TOSS = 13f
private const val MIN_YAW_SPIN = 2f
private const val MAX_YAW_SPIN = 9f
private const val MIN_TIP_SPIN = 9f
private const val MAX_TIP_SPIN = 20f
private const val MIN_BOUNCE = 0.42f
private const val MAX_BOUNCE = 0.62f
private const val MIN_IMPACT_LOSS = 0.2f
private const val MAX_IMPACT_LOSS = 0.42f
private const val YAW_IMPACT_LOSS = 0.5f
private const val MAX_ASIDE = 0.4f
private const val MAX_KICK = 6f

/** one die on its way, lengths are in sides of a die, times in seconds, angles in radians */
internal class ThrownBody(
    var x: Float,
    var y: Float,
    val leavesAt: Float,
    private val lifted: Boolean = false,
) {
    var z = HAND_HEIGHT
    var vx = 0f
    var vy = 0f
    var vz = 0f
    var yaw = 0f
    var tipX = 0f
    var tipY = 0f
    var yawSpin = 0f
    var spinX = 0f
    var spinY = 0f
    var landed = false
    var movedAt = 0f

    val speed: Float get() = hypot(vx, vy)

    /** the spin of a die that rolls the way it moves */
    val rollX: Float get() = (vx * sin(yaw) - vy * cos(yaw)) * ROLL_RATE
    val rollY: Float get() = (vx * cos(yaw) + vy * sin(yaw)) * ROLL_RATE

    private val leaning: Float get() = maxOf(abs(lean(tipX)), abs(lean(tipY)))

    /** 1 when a side lies on the table, 0 when the die stands on its edge */
    val flatness: Float get() = 1f - (leaning * 2 / QUARTER_TURN)

    val quiet: Boolean
        get() =
            landed &&
                vx == 0f &&
                vy == 0f &&
                vz == 0f &&
                maxOf(abs(yawSpin), abs(spinX), abs(spinY)) < QUIET_SPIN &&
                leaning < QUIET_LEAN

    // in the air dice pass over each other, only the ones that were on the table and are at one height meet
    fun meets(other: ThrownBody): Boolean = landed && other.landed && abs(z - other.z) < 1f

    fun sleep() {
        spinX = 0f
        spinY = 0f
        yawSpin = 0f
    }

    fun path() = DiePath(x, y, z, yaw, tipX, tipY)

    // the stop is taken as flat and nearly straight and every moment before it is turned by the same amount
    fun rested(
        path: List<DiePath>,
        random: Random,
    ): ThrownDie {
        val tilt = random.between(-MAX_REST_TILT_DEGREES, MAX_REST_TILT_DEGREES) * DEGREE
        val shift = -lean(yaw - tilt)
        return ThrownDie(
            restsAt = movedAt,
            leavesAt = leavesAt,
            frames = path,
            toRest = turnOf(yaw + shift, tipX, tipY).inverse() * DieTurn.flat(tilt),
            yawShift = shift,
            lifted = lifted,
        )
    }
}

// how far an angle is from the nearest quarter turn, where a side lies flat
internal fun lean(angle: Float): Float = angle - round(angle / QUARTER_TURN) * QUARTER_TURN

// how strongly a tilted die falls back onto its nearest side, a bit weaker on the very edge but never balanced there
private fun fall(angle: Float): Float {
    val lean = lean(angle)
    return (lean / FULL_FALL).coerceIn(-1f, 1f) * (1f - abs(lean) / QUARTER_TURN)
}

private fun Random.between(
    from: Float,
    to: Float,
): Float = from + nextFloat() * (to - from)

private fun Random.sign(): Float = if (nextBoolean()) 1f else -1f

/** the table the bodies fly over, hit, roll on and meet each other */
internal class ThrowTable(
    private val space: ThrowSpace,
    private val random: Random,
) {
    // the hand opens on the button, every die is aimed at its own spot and spins its own way
    fun takeInHand(
        index: Int,
        count: Int,
    ): ThrownBody {
        val leavesAt = if (count == 1) 0f else HAND_OPENS * (index + random.nextFloat()) / count
        val body =
            ThrownBody(
                x = inside(space.fromX + random.between(-HAND_WIDTH, HAND_WIDTH), space.width),
                y = inside(space.fromY, space.height),
                leavesAt = leavesAt,
            )
        val bottom = if (count > CROWD) 1f else AIM_BOTTOM
        body.vx = (random.between(0f, space.width) - body.x) / FLIGHT_SECONDS
        body.vy = (random.between(AIM_TOP, bottom) * space.height - body.y) / FLIGHT_SECONDS
        body.vz = random.between(MIN_TOSS, MAX_TOSS)
        body.yaw = random.nextFloat() * FULL_TURN
        body.tipX = random.nextFloat() * FULL_TURN
        body.tipY = random.nextFloat() * FULL_TURN
        spin(body)
        return body
    }

    // every die jumps from its own place towards a new one, flat as it lay
    fun lift(from: DiePose): ThrownBody {
        val body =
            ThrownBody(
                x = inside(from.x, space.width),
                y = inside(from.y, space.height),
                leavesAt = random.nextFloat() * LIFT_DELAY,
                lifted = true,
            )
        body.z = LYING_HEIGHT + from.height.coerceAtLeast(0f)
        body.vx = (random.between(0f, space.width) - body.x) / LIFT_SECONDS
        body.vy = (random.between(0f, space.height) - body.y) / LIFT_SECONDS
        body.vz = random.between(MIN_LIFT, MAX_LIFT)
        body.yaw = from.tilt
        spin(body)
        return body
    }

    private fun spin(body: ThrownBody) {
        body.yawSpin = random.sign() * random.between(MIN_YAW_SPIN, MAX_YAW_SPIN)
        body.spinX = random.sign() * random.between(MIN_TIP_SPIN, MAX_TIP_SPIN)
        body.spinY = random.sign() * random.between(MIN_TIP_SPIN, MAX_TIP_SPIN)
    }

    fun advance(
        bodies: List<ThrownBody>,
        now: Float,
    ) {
        for (body in bodies) {
            if (body.quiet) {
                body.sleep()
            } else if (now >= body.leavesAt) {
                move(body, now)
            }
        }
        knock(bodies, now)
        pushApart(bodies)
    }

    fun settled(bodies: List<ThrownBody>): Boolean {
        var apart = bodies.all { it.quiet }
        if (apart) eachContact(bodies) { _, _, _, _, _ -> apart = false }
        return apart
    }

    private fun move(
        body: ThrownBody,
        now: Float,
    ) {
        body.movedAt = now
        fly(body)
        // the yaw never changes how high a die stands
        val support = (DieTurn.aroundX(body.tipX) * DieTurn.aroundY(body.tipY)).support
        if (body.z <= support) {
            // a die that jumps up turns over its corner, the table must not catch it
            if (body.landed || body.vz <= 0f) touch(body, support) else body.z = support
        }
        walls(body)
    }

    private fun fly(body: ThrownBody) {
        body.vz -= GRAVITY * STEP
        body.x += body.vx * STEP
        body.y += body.vy * STEP
        body.z += body.vz * STEP
        body.yaw += body.yawSpin * STEP
        body.tipX += body.spinX * STEP
        body.tipY += body.spinY * STEP
    }

    private fun touch(
        body: ThrownBody,
        support: Float,
    ) {
        body.z = support
        body.landed = true
        if (body.vz < -IMPACT_SPEED) hit(body) else lie(body)
    }

    // a corner hits the table, the die loses speed, starts to roll the way it goes and is thrown aside a little
    private fun hit(body: ThrownBody) {
        val force = min(1f, -body.vz / HARD_IMPACT)
        body.vz *= -random.between(MIN_BOUNCE, MAX_BOUNCE)
        val kept = 1f - force * random.between(MIN_IMPACT_LOSS, MAX_IMPACT_LOSS)
        val aside = random.between(-MAX_ASIDE, MAX_ASIDE) * force
        val vx = body.vx
        body.vx = (vx - body.vy * aside) * kept
        body.vy = (body.vy + vx * aside) * kept
        val grip = ROLL_GRIP * force
        val kick = min(body.speed, MAX_KICK) * force
        body.spinX += (body.rollX - body.spinX) * grip + random.between(-kick, kick)
        body.spinY += (body.rollY - body.spinY) * grip + random.between(-kick, kick)
        body.yawSpin = body.yawSpin * (1f - YAW_IMPACT_LOSS * force) + random.between(-kick, kick)
    }

    // on the table the die slides to a stop, tips over an edge or falls back onto its side and rocks there
    private fun lie(body: ThrownBody) {
        body.vz = 0f
        val flat = body.flatness
        val speed = body.speed
        val fast = min(1f, speed / FAST_ROLL)
        val left = (speed - (ROLL_FRICTION + (SLIDE_FRICTION - ROLL_FRICTION) * flat) * STEP).coerceAtLeast(0f)
        if (speed > 0f) {
            body.vx *= left / speed
            body.vy *= left / speed
        }
        val drive = ROLL_DRIVE * fast * fast * STEP
        val slam = SLAM_KEEPS + (ROLL_KEEPS - SLAM_KEEPS) * fast
        body.spinX = tipped(body.tipX, body.spinX + (body.rollX - body.spinX) * drive, slam)
        body.spinY = tipped(body.tipY, body.spinY + (body.rollY - body.spinY) * drive, slam)
        body.yawSpin *= 1f - YAW_DAMPING * STEP
    }

    // the weight pulls the die onto its side faster and faster, the side slams on the table and takes most of the spin
    private fun tipped(
        angle: Float,
        spin: Float,
        slam: Float,
    ): Float {
        val falling = spin - EDGE_PULL * fall(angle) * STEP
        val before = lean(angle - spin * STEP)
        return if (before * lean(angle) < 0f && abs(before) < NEAR_FLAT) falling * slam else falling
    }

    private fun walls(body: ThrownBody) {
        val x = inside(body.x, space.width)
        val y = inside(body.y, space.height)
        if (x != body.x) {
            body.x = x
            body.vx *= -BOUNCE_OFF
            body.yawSpin = -body.yawSpin
            body.spinY *= -BOUNCE_OFF
        }
        if (y != body.y) {
            body.y = y
            body.vy *= -BOUNCE_OFF
            body.yawSpin = -body.yawSpin
            body.spinX *= -BOUNCE_OFF
        }
    }

    private fun inside(
        value: Float,
        size: Float,
    ): Float = value.coerceIn(DIE_REACH, maxOf(DIE_REACH, size - DIE_REACH))

    // dice that lie on each other slide apart a little every step, never in a visible jump
    private fun pushApart(bodies: List<ThrownBody>) =
        eachContact(bodies) { a, b, nx, ny, depth ->
            val push = min(depth / 2 + CLEARANCE, MAX_PUSH)
            a.x = inside(a.x - nx * push, space.width)
            a.y = inside(a.y - ny * push, space.height)
            b.x = inside(b.x + nx * push, space.width)
            b.y = inside(b.y + ny * push, space.height)
        }

    private fun knock(
        bodies: List<ThrownBody>,
        now: Float,
    ) = eachContact(bodies) { a, b, nx, ny, _ ->
        a.movedAt = now
        b.movedAt = now
        val closing = (a.vx - b.vx) * nx + (a.vy - b.vy) * ny
        if (closing > 0f) {
            val swap = closing * (1f + BOUNCE_OFF) / 2
            a.vx -= swap * nx
            a.vy -= swap * ny
            b.vx += swap * nx
            b.vy += swap * ny
            val spin = min(swap, MAX_KICK)
            a.yawSpin += random.between(-spin, spin)
            b.yawSpin += random.between(-spin, spin)
            b.spinX -= ny * spin
            b.spinY += nx * spin
        }
    }

    private inline fun eachContact(
        bodies: List<ThrownBody>,
        found: (ThrownBody, ThrownBody, Float, Float, Float) -> Unit,
    ) {
        for (i in bodies.indices) {
            for (j in i + 1 until bodies.size) {
                val a = bodies[i]
                val b = bodies[j]
                val dx = b.x - a.x
                val dy = b.y - a.y
                // most pairs are far apart and the root is slow for a full table
                if (abs(dx) >= 2 * DIE_REACH || abs(dy) >= 2 * DIE_REACH) continue
                val distance = hypot(dx, dy)
                if (distance < 2 * DIE_REACH && a.meets(b)) {
                    val together = distance == 0f
                    found(
                        a,
                        b,
                        if (together) 1f else dx / distance,
                        if (together) 0f else dy / distance,
                        2 * DIE_REACH - distance,
                    )
                }
            }
        }
    }
}
