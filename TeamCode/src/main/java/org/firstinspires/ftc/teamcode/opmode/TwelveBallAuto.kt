package org.firstinspires.ftc.teamcode.opmode

import com.pedropathing.api.PoseFactory
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.commands.Commands.waitMs
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import org.firstinspires.ftc.teamcode.pedro.Constants
import org.firstinspires.ftc.teamcode.pedro.PointArrayLoader
import org.firstinspires.ftc.teamcode.subsystem.Automator
import org.firstinspires.ftc.teamcode.subsystem.run

abstract class TwelveBallAuto(val isRed: Boolean) : OpMode() {
    val poseFactory: PoseFactory = PoseFactory.degrees().let {
        if (isRed) {
            it.mirrorAroundPoint(70.75, 70.75)
        } else {
            it
        }
    }

    val auto: PointArrayLoader.Loaded = PointArrayLoader.load("12BallAuto", poseFactory)
    lateinit var a: Automator
    lateinit var sequence: Command

    override fun init() {
        a = Automator(hardwareMap, auto.startPose, isRed)

        listOf(
            auto["Flower1Pickup"],
            auto["Flower2Pickup"]
        ).forEach { command ->
            command.customize() { it.with(Constants.foresightConfig.maxPathSpeed.at(0.4)) }
        }

        val err2: Command = a.scheduledCommand {
            if (a.isHiveUp) {
                +a.shoot
                +a.goto(auto["Flower2Backup"].path())
                +a.raiseRamp
                +a.stopIntake
                +a.goto(auto["Park"].path())
            } else {
                +a.goto(auto["Flower2Backup"].path())
                +a.raiseRamp
                +a.stopIntake
                +a.goto(auto["ErrShoot2"].path())
                +a.shoot
                +a.goto(auto["AltPark"].path())
            }
        }

        sequence = a.scheduledCommand {
            +a.shoot
            +a.goto(auto["Flower1"].path())
            +a.lowerRamp
            +a.startIntake
            +a.goto(auto["Flower1Pickup"].path())
            +a.agitateRamp
            +waitMs(2000.0)
            +a.goto(auto["Flower1Backup"].path())
            +a.raiseRamp
            +a.stopIntake
            +a.goto(auto["Shoot"].path())
            if (a.isHiveUp) {
                +a.shoot
                +a.goto(auto["Flower2"].path())
                +a.lowerRamp
                +a.startIntake
                +a.goto(auto["Flower2Pickup"].path())
                +a.agitateRamp
                +waitMs(2000.0)
                +err2
            } else {
                +a.goto(auto["ErrShoot1"].path())
                +a.shoot
                +a.goto(auto["ErrFlower2"].path())
                +a.lowerRamp
                +a.startIntake
                +a.goto(auto["Flower2Pickup"].path())
                +a.agitateRamp
                +waitMs(2000.0)
                +err2
            }
        }
    }

    override fun start() {
        sequence.run()
    }

    override fun loop() {
        a.update()
    }
}