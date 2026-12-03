package org.firstinspires.ftc.teamcode.subsystem

import com.acmerobotics.dashboard.config.Config
import com.pedropathing.follower.Follower
import com.pedropathing.localization.Localizer
import com.pedropathing.math.Vector2D
import com.qualcomm.hardware.sparkfun.SparkFunOTOS
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D
import org.firstinspires.ftc.teamcode.subsystem.TargetSpeed
import org.firstinspires.ftc.teamcode.utils.Telemetry
import org.firstinspires.ftc.teamcode.utils.Vector3
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Config
object TargetSpeed {
    @JvmField var overrideSpeed = false
    @JvmField var speed: Double = -1350.0
    @JvmField var speedBias: Double = -80.0
}

class Targeter(follower: Follower, private val isRed: Boolean) {
    // named spot on field
    data class Target(
        val name: String,
        val x: Double, // Field inches
        val y: Double  // Field inches
    )

    private val localizer: Localizer = follower.localizer
    private val targets: MutableList<Target> = ArrayList()
    private var currentIndex = 0

    // The turret is 2.75 inches from the center of the robot
    private val turretVector3: Vector3
        get() = Vector3(localizer.pose().x() + -2.75*sin(localizer.pose().heading()),
                        localizer.pose().y() + -2.75*cos(localizer.pose().heading()),
                        11.0)

    private val velocityLookupTable: List<List<Double>> =
        listOf(
                 //   -1      0      1       2       3       4      5
            listOf(1500.0, 1420.0, 1400.0, 1420.0, 1500.0, 1550.0, 1625.0), // 0
            listOf(1480.0, 1400.0, 1380.0, 1400.0, 1480.0, 1500.0, 1600.0), // 1
            listOf(1000.0, 1000.0, 1000.0, 1000.0, 1000.0, 1000.0, 1000.0), // 2 Always low velocity, cant see hive
            listOf(1000.0, 1000.0, 1000.0, 1000.0, 1000.0, 1000.0, 1000.0), // 2 Low velocity
            listOf(1480.0, 1400.0, 1380.0, 1400.0, 1480.0, 1500.0, 1600.0), // 1
            listOf(1500.0, 1420.0, 1400.0, 1420.0, 1500.0, 1550.0, 1625.0), // 0
        )

    private fun getVelocityFromXY(x: Double, y: Double): Double {
        val tileSize = 140.0 / 6.0
        val halfTile = tileSize / 2.0

        // Red uses columns 0..5 (indices 0..5)
        // Blue shifts +1 to use columns 1..6 (indices 1..6)
        val colOffset = if (isRed) 1.0 else 0.0
        val minCol = if (isRed) 1 else 0
        val maxCol = if (isRed) 5 else 4

        val gridX = ((x - halfTile) / tileSize) + colOffset
        val gridY = (y - halfTile) / tileSize

        val x0 = gridX.toInt().coerceIn(minCol, maxCol)
        val y0 = gridY.toInt().coerceIn(0, 4)

        val x1 = x0 + 1
        val y1 = y0 + 1

        val dx = (gridX - x0).coerceIn(0.0, 1.0)
        val dy = (gridY - y0).coerceIn(0.0, 1.0)

        val v00 = velocityLookupTable[y0][x0]
        val v10 = velocityLookupTable[y0][x1]
        val v01 = velocityLookupTable[y1][x0]
        val v11 = velocityLookupTable[y1][x1]

        val top = v00 + (v10 - v00) * dx
        val bottom = v01 + (v11 - v01) * dx

        return -(top + (bottom - top) * dy)
    }

    val flywheelSpeed: Double get() {
        if (TargetSpeed.overrideSpeed) {
            return TargetSpeed.speed
        } else {
            return getVelocityFromXY(localizer.pose().x(), localizer.pose().y()) + -TargetSpeed.speedBias
        }
    }

    fun addTarget(t: Target?) {
        targets.add(t!!)
    }

    fun setTarget(index: Int) {
        if (index >= 0 && index < targets.size) {
            currentIndex = index
        } else {
            throw IndexOutOfBoundsException("Target index out of bounds")
        }
    }

    val currentTarget: Target
        get() = targets[currentIndex]

    // Turret range in radians, reflective to the robot's forward direction TUNE
    private val turretMinAngle = 0.0
    private val turretMaxAngle = 2 * Math.PI

    // Constructor: gets the Localizer from the Follower
    init {
        // Placeholder positions. Replace with real field coordinates.
        if (isRed) {
            addTarget(Target("A", 58.0, 50.0))
            addTarget(Target("B", 58.0, 90.0))
        } else {
            addTarget(Target("A", 84.0, 90.0))
            addTarget(Target("B", 84.0, 50.0))
        }
    }

    private fun distanceToTarget(): Double {
        val p = turretVector3
        val t = this.currentTarget
        val t3 = Vector3(t.x, t.y, 60.0)
        val hypot: Double = hypot(hypot(t3.x - p.x, t3.y - p.y), t3.z - p.z)
        Telemetry.put("targeter/distance") { hypot }
        return hypot
    }

    val aimValue: Double
        // 0-1 turret position for the turret aimer./
        get() {
            val p = localizer.pose()
            val t = this.currentTarget

            val fieldAngle = atan2(t.y - p.y(), t.x - p.x())
            val turretAngle = wrap(fieldAngle - p.heading())

            val value = (turretAngle - turretMinAngle) / (turretMaxAngle - turretMinAngle)
            return 360 * max(0.0, min(1.0, value))
        }

    // Wrap an angle into -PI to PI
    private fun wrap(a: Double): Double {
        var a = a
        while (a > turretMaxAngle) a -= 2 * Math.PI
        while (a < turretMinAngle) a += 2 * Math.PI
        return a
    }
}