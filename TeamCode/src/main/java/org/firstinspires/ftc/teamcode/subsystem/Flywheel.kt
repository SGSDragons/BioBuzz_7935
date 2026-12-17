package org.firstinspires.ftc.teamcode.subsystem

import com.acmerobotics.dashboard.config.Config
import com.qualcomm.robotcore.hardware.DcMotor
import com.qualcomm.robotcore.hardware.DcMotorEx
import com.qualcomm.robotcore.hardware.DcMotorSimple
import com.qualcomm.robotcore.hardware.HardwareMap
import org.firstinspires.ftc.teamcode.utils.Telemetry
import org.firstinspires.ftc.teamcode.utils.Telemetry.put
import java.util.concurrent.TimeoutException
import kotlin.math.abs
import kotlin.math.sqrt


@Config
class Flywheel(hardwareMap: HardwareMap) {
    private val leftMotor: DcMotorEx = hardwareMap.get(DcMotorEx::class.java, "leftshooter")
    private val rightMotor: DcMotorEx = hardwareMap.get(DcMotorEx::class.java, "rightshooter")
    private var targetSpeed = 0.0
    private var closedLoop = true // init() switches to open loop, forcing the first mode write

    private var startTime: Int = -1;
    var atSpeed = false;

    init {
        setClosedLoop(false)
        leftMotor.zeroPowerBehavior = DcMotor.ZeroPowerBehavior.FLOAT
        rightMotor.zeroPowerBehavior = DcMotor.ZeroPowerBehavior.FLOAT

        leftMotor.direction = if (LEFT_FORWARD) DcMotorSimple.Direction.FORWARD else DcMotorSimple.Direction.REVERSE
        rightMotor.direction = if (RIGHT_FORWARD) DcMotorSimple.Direction.FORWARD else DcMotorSimple.Direction.REVERSE

        reconfigure()
    }

    fun reconfigure() {
        leftMotor.setVelocityPIDFCoefficients(kP, kI, kD, kF)
        rightMotor.setVelocityPIDFCoefficients(kP, kI, kD, kF)
    }

    val velocity: Double get() = (leftMotor.velocity + rightMotor.velocity) / 2

    // RUN_USING_ENCODER = firmware velocity control; RUN_WITHOUT_ENCODER = open-loop power
    // (encoders still report velocity), so a stopped flywheel coasts instead of braking to 0 velocity.
    private fun setClosedLoop(enabled: Boolean) {
        if (enabled == closedLoop) return
        val mode = if (enabled) DcMotor.RunMode.RUN_USING_ENCODER else DcMotor.RunMode.RUN_WITHOUT_ENCODER
        leftMotor.mode = mode
        rightMotor.mode = mode
        closedLoop = enabled
    }

    fun run(speed: Double) {
        if (!closedLoop) {
            setClosedLoop(true)
            targetSpeed = 0.0 // force the velocity command below to be re-sent
        }
        if (kotlin.math.abs(targetSpeed - speed) > 2) {
            targetSpeed = speed
            leftMotor.velocity = speed
            rightMotor.velocity = speed
        }

        // If flywheel is at speed for more than 0.25 seconds
        if (abs(velocity - targetSpeed) <= errorTolerance) {
            if (startTime == -1) {
                startTime = System.currentTimeMillis().toInt()
            } else if (System.currentTimeMillis() - startTime >= speedTimeout) {
                atSpeed = true
            }
        } else {
            atSpeed = false
            startTime = -1
        }
    }

    fun stop() {
        targetSpeed = 0.0
        setClosedLoop(false)
        leftMotor.power = 0.0
        rightMotor.power = 0.0
        atSpeed = false
        startTime = -1
    }

    fun update() {
        if (Telemetry.PRACTICE_MODE) {
            reconfigure()
        }

        val leftVelocity = leftMotor.velocity
        val rightVelocity = rightMotor.velocity

        put("flywheel/target") { targetSpeed }
        put("flywheel/left/velocity") { leftVelocity }
        put("flywheel/right/velocity") { rightVelocity }
        put("flywheel/averageVelocity") { velocity }
    }

    @Config
    companion object {
        val defaultKF = 16.0
        @JvmField var kF: Double = defaultKF
        @JvmField var kP: Double = 75.0
        @JvmField var kI: Double = 0.0
        @JvmField var kD: Double = 0.0
        @JvmField var LEFT_FORWARD: Boolean = true
        @JvmField var RIGHT_FORWARD: Boolean = true
        @JvmField var errorTolerance: Double = 50.0
        @JvmField var speedTimeout: Int = 250
    }
}


