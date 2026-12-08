package org.firstinspires.ftc.teamcode.subsystem

import com.acmerobotics.dashboard.config.Config
import com.qualcomm.robotcore.hardware.DcMotorEx
import com.qualcomm.robotcore.hardware.DcMotorSimple
import com.qualcomm.robotcore.hardware.HardwareMap
import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit
import org.firstinspires.ftc.teamcode.utils.Telemetry.put
import kotlin.math.floor

@Config
class IntakeFeeder(hardwareMap: HardwareMap) {

    private val intakeMotor: DcMotorEx = hardwareMap.get(DcMotorEx::class.java, "intake")
    private val feederMotor: DcMotorEx = hardwareMap.get(DcMotorEx::class.java, "feeder")

    init {
        intakeMotor.direction = DcMotorSimple.Direction.FORWARD
        feederMotor.direction = DcMotorSimple.Direction.REVERSE
    }

    fun setPowers(intake: Double = intakeMotor.power, feeder: Double = feederMotor.power) {
        intakeMotor.power = intake
        feederMotor.power = feeder
    }

    fun feedShooter() {
        feederMotor.power = feederPower
        intakeMotor.power = intakePower
    }

    fun update() {
        put("intake/current") { intakeMotor.getCurrent(CurrentUnit.AMPS) }
        put("feeder/current") { feederMotor.getCurrent(CurrentUnit.AMPS) }
    }

    @Config
    companion object {
        @JvmField var intakePower: Double = 1.0
        @JvmField var feederPower: Double = 1.0
    }
}

