package org.firstinspires.ftc.teamcode.subsystem

import com.acmerobotics.dashboard.config.Config
import com.qualcomm.robotcore.hardware.HardwareMap
import com.qualcomm.robotcore.hardware.Servo
import org.firstinspires.ftc.teamcode.utils.FieldDrawing
import org.firstinspires.ftc.teamcode.utils.Telemetry

@Config
object TurretConfig {
    @JvmField var minAngle: Double = -290.0
    @JvmField var maxAngle: Double = -60.0
    @JvmField var bias: Double = -10.0
}

class Turret(hardwareMap: HardwareMap) {
    val servos: List<Servo> = listOf(
        hardwareMap.get(Servo::class.java, "mini")
            .also { it.direction = Servo.Direction.REVERSE },
        hardwareMap.get(Servo::class.java, "max")
    )

    init {
        setAngle(180.0)
    }

    fun setAngle(setAngle: Double) {
        var angle = setAngle
        angle += TurretConfig.bias
        while (angle > 0) {
            angle -= 360
        }

        val minAngle = TurretConfig.minAngle
        val maxAngle = TurretConfig.maxAngle

        // Ignore it if it's too out of bounds.
        if (angle < minAngle - 15.0 || angle > maxAngle + 15.0) {
            return
        }

        angle = maxOf(minAngle, angle)
        angle = minOf(maxAngle, angle)

        val servoPosition: Double = (angle - minAngle) / (maxAngle - minAngle)
        servos.forEach {
            it.position = servoPosition
        }

        Telemetry.put("turret/servo") { servoPosition }
        Telemetry.put("turret/angle") { angle }
    }
}