package org.firstinspires.ftc.teamcode.opmode

import com.pedropathing.api.PoseFactory
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.Scheduler
import com.pedropathing.ivy.groups.Groups.sequential
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import org.firstinspires.ftc.teamcode.pedro.Constants
import org.firstinspires.ftc.teamcode.pedro.PointArrayLoader
import org.firstinspires.ftc.teamcode.subsystem.Automator
import org.firstinspires.ftc.teamcode.subsystem.forTime
import org.firstinspires.ftc.teamcode.subsystem.run
import org.firstinspires.ftc.teamcode.utils.Telemetry

abstract class TwelveBallAuto(val isRed: Boolean) : OpMode() {
    val poseFactory: PoseFactory = PoseFactory.degrees()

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

        val err2: Command = a.instantCommand {
            if (a.isHiveUp) {
                Scheduler.schedule(
                    a.shoot,
                    a.log("Path", "Flower2Backup"),
                    a.goto(auto["Flower2Backup"].path()),
                    a.raiseRamp,
                    a.stopIntake,
                    a.log("Path", "Park"),
                    a.goto(auto["Park"].path())
                )
            } else {
                Scheduler.schedule(a.log("Path", "Flower2Backup"),
                    a.goto(auto["Flower2Backup"].path()),
                    a.raiseRamp,
                    a.stopIntake,
                    a.log("Path", "ErrShoot2"),
                    a.goto(auto["ErrShoot2"].path()),
                    a.shoot,
                    a.log("Path", "AltPark"),
                    a.goto(auto["AltPark"].path())
                )
            }
        }

        sequence = sequential(
            a.shoot,
            a.log("Path", "Flower1"),
            a.goto(auto["Flower1"].path()),
            a.lowerRamp,
            a.startIntake,
            a.log("Path", "Flower1Pickup"),
            a.goto(auto["Flower1Pickup"].path()).forTime(1000),
            a.agitateRamp,
            a.wait(2000),
            a.log("Path", "Flower1Backup"),
            a.goto(auto["Flower1Backup"].path()),
            a.raiseRamp,
            a.stopIntake,
            a.instantCommand {
                if (a.isHiveUp) {
                    Scheduler.schedule(
                            a.log("Path", "ErrShoot1"),
                        a.goto(auto["ErrShoot1"].path()),
                        a.shoot,
                        a.log("Path", "ErrFlower2"),
                        a.goto(auto["ErrFlower2"].path()),
                        a.lowerRamp,
                        a.startIntake,
                        a.log("Path", "Flower2Pickup"),
                        a.goto(auto["Flower2Pickup"].path()),
                        a.agitateRamp,
                        a.wait(2000),
                        err2
                    )
                } else {
                    Scheduler.schedule(
                        a.log("Path", "Shoot"),
                        a.goto(auto["Shoot"].path()),
                        a.shoot,
                        a.log("Path", "Flower2"),
                        a.goto(auto["Flower2"].path()),
                        a.lowerRamp,
                        a.startIntake,
                        a.log("Path", "Flower2Pickup"),
                        a.goto(auto["Flower2Pickup"].path()).forTime(1000),
                        a.agitateRamp,
                        a.wait(2000),
                        err2
                    )
                }
            }
        )
    }

    override fun start() {
        sequence.run()
    }

    override fun loop() {
        a.update()
    }
}