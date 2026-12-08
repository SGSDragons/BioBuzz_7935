package org.firstinspires.ftc.teamcode.subsystem

import com.acmerobotics.dashboard.config.Config
import com.pedropathing.follower.Follower
import com.pedropathing.localization.Localizer
import com.pedropathing.math.Pose
import com.pedropathing.math.Vector2D
import com.pedropathing.math.Velocity
import com.qualcomm.hardware.sparkfun.SparkFunOTOS
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D
import org.firstinspires.ftc.teamcode.subsystem.TargetSpeed
import org.firstinspires.ftc.teamcode.utils.Telemetry
import org.firstinspires.ftc.teamcode.utils.Vector3
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

@Config
object TargetSpeed {
    @JvmField var overrideSpeed = false
    @JvmField var speed = -1500.0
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
        get() = Vector3(localizer.pose().x() + -2.75* Math.sin(localizer.pose().heading()),
                        localizer.pose().y() + -2.75*Math.cos(localizer.pose().heading()),
                        11.0)

    private val velocityLookupTable: List<List<Double>> =
        listOf(
                 //   -1      0      1       2       3       4      5
            listOf(1625.0, 1550.0, 1480.0, 1420.0, 1480.0, 1550.0, 1625.0), // 0
            listOf(1600.0, 1500.0, 1380.0, 1400.0, 1380.0, 1500.0, 1600.0), // 1
            listOf(1000.0, 1000.0, 1000.0, 1000.0, 1000.0, 1000.0, 1000.0), // 2 Always low velocity, cant see hive
            listOf(1000.0, 1000.0, 1000.0, 1000.0, 1000.0, 1000.0, 1000.0), // 2 Low velocity
            listOf(1600.0, 1500.0, 1380.0, 1400.0, 1380.0, 1500.0, 1600.0), // 1
            listOf(1625.0, 1550.0, 1480.0, 1420.0, 1480.0, 1550.0, 1625.0), // 0
        )

    private val tofLookupTable: List<List<Double>> =
        listOf(
            //   -1      0      1       2       3       4      5
            listOf(0.7, 0.65, 0.6, 0.65, 0.7, 0.8, 0.9), // 0
            listOf(0.7, 0.6, 0.55, 0.6, 0.7, 0.7, 0.9), // 1
            listOf(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0), // 2 Always low velocity, cant see hive
            listOf(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0), // 2 Low velocity
            listOf(0.7, 0.6, 0.55, 0.6, 0.7, 0.7, 0.9), // 1
            listOf(0.7, 0.65, 0.6, 0.65, 0.7, 0.8, 0.9), // 0
        )

    private fun getVelocityFromXY(x: Double, y: Double): Double {
        val tileSize = 24.0
        val halfTile = 12.0

        // Your table: 6 rows (y tiles 0..5) by 7 columns (indices 0..6).
        val maxRow = velocityLookupTable.size - 1
        val maxCol = velocityLookupTable[0].size - 1

        // Blue reads columns 0..5, red reads columns 1..6.
        val colOffset = if (isRed) 1.0 else 0.0

        // Continuous table coordinates. Whole numbers land on tile centers.
        val gx = ((x - halfTile) / tileSize + colOffset).coerceIn(0.0, maxCol.toDouble())
        val gy = ((y - halfTile) / tileSize).coerceIn(0.0, maxRow.toDouble())

        // Lower corner of the cell. Capped so x0 + 1 and y0 + 1 stay in range.
        val x0 = kotlin.math.floor(gx).toInt().coerceAtMost(maxCol - 1)
        val y0 = kotlin.math.floor(gy).toInt().coerceAtMost(maxRow - 1)
        val x1 = x0 + 1
        val y1 = y0 + 1

        // Fractions across the cell.
        val dx = gx - x0
        val dy = gy - y0

        val v00 = velocityLookupTable[y0][x0]
        val v10 = velocityLookupTable[y0][x1]
        val v01 = velocityLookupTable[y1][x0]
        val v11 = velocityLookupTable[y1][x1]

        // Bilinear blend.
        val top = v00 + (v10 - v00) * dx
        val bottom = v01 + (v11 - v01) * dx
        val result = top + (bottom - top) * dy

        val currentTileX = kotlin.math.floor((x - halfTile) / tileSize + 0.5).toInt().coerceIn(0, 5)
        val currentTileY = kotlin.math.floor((y - halfTile) / tileSize + 0.5).toInt().coerceIn(0, 5)

        Telemetry.put("targeter/expectedVelocity") { result }
        Telemetry.put("targeter/currentTileX") { currentTileX }
        Telemetry.put("targeter/currentTileY") { currentTileY }

        return result
    }

    private fun getTofFromXY(x: Double, y: Double): Double {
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

        val v00 = tofLookupTable[y0][x0]
        val v10 = tofLookupTable[y0][x1]
        val v01 = tofLookupTable[y1][x0]
        val v11 = tofLookupTable[y1][x1]

        val top = v00 + (v10 - v00) * dx
        val bottom = v01 + (v11 - v01) * dx

        return -(top + (bottom - top) * dy)
    }

    private fun velocityAdjustedPose(pose: Pose, velocity: Velocity): Pose {
        var predictedX = pose.x()
        var predictedY = pose.y()

        // Basing the adjusting aiming off the initial velocity and tof slightly off because the tof changes while the robot is in motion
        // Repeating the process a few times should get it close enough
        repeat(3) {
            val tof = -getTofFromXY(predictedX, predictedY)

            predictedX = pose.x() + velocity.vx * tof
            predictedY = pose.y() + velocity.vy * tof
        }

        return Pose(predictedX, predictedY, pose.heading())
    }

    val flywheelSpeed: Double get() {
        return if (TargetSpeed.overrideSpeed) {
            TargetSpeed.speed
        } else {
//           return getVelocityFromXY(localizer.pose().x(), localizer.pose().y()) + -TargetSpeed.speedBias
            val adjustedPose = velocityAdjustedPose(turretVector3.getAsPose(), localizer.velocity())
            getVelocityFromXY(adjustedPose.x(), adjustedPose.y())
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
//            val p = localizer.pose()
            val p = velocityAdjustedPose(turretVector3.getAsPose(),localizer.velocity())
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