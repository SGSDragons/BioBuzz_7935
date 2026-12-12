package org.firstinspires.ftc.teamcode.opmode

import com.pedropathing.api.Paths
import com.pedropathing.api.PoseFactory
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.Scheduler
import com.pedropathing.ivy.groups.Groups.sequential
import com.pedropathing.paths.Path
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import org.firstinspires.ftc.teamcode.pedro.PointArrayLoader
import org.firstinspires.ftc.teamcode.subsystem.Automator
import org.firstinspires.ftc.teamcode.subsystem.enqueue

abstract class TwelveBallAuto(val isRed: Boolean) : OpMode() {
    val poseFactory: PoseFactory = PoseFactory.degrees()

    val start: PointArrayLoader.Loaded = PointArrayLoader.load("12BallAutoStart", poseFactory)
    val nrm1: PointArrayLoader.Loaded = PointArrayLoader.load("12BallAutoNrm1", poseFactory)
    val err1: PointArrayLoader.Loaded = PointArrayLoader.load("12BallAutoErr1", poseFactory)
    val flower2: PointArrayLoader.Loaded = PointArrayLoader.load("12BallAutoFlower2", poseFactory)
    val err2: PointArrayLoader.Loaded = PointArrayLoader.load("12BallAutoErr2", poseFactory)

    private val parkStart = poseFactory.of(57.9692, 130.208, 90.0)
    private val park = poseFactory.of(11.3261, 116.582, 0.0)
    private val parkControl1 = poseFactory.of(31.3076, 93.8428, 0.0)

    fun park(): Path = Paths.curve(parkStart, parkControl1, park).linear(parkStart, park)

    lateinit var a: Automator
    lateinit var sequence: Command

    override fun init() {
        a = Automator(hardwareMap, start.startPose, isRed)

        val flower2command: Command = a.instantCommand {
            Scheduler.schedule(a.flowerIntake(flower2["Flower2Pickup"], flower2["Flower2Backup"], doShoot=a.isHiveUp, cycles=2))
            if (a.isHiveUp) {
                a.goto(park()).enqueue()
            } else {
                sequential(
                    a.goto(err2["Shoot"].path()),
                    a.shoot,
                    a.goto(err2["Park"].path())
                ).enqueue()
            }
        }

        sequence = sequential(
            a.shoot,
            a.goto(start["Flower1"].path()),
            a.flowerIntake(start["Flower1Pickup"], start["Flower1Backup"], doShoot=false, cycles=2),
            a.instantCommand {
                if (a.isHiveUp) {
                    Scheduler.schedule(
                        sequential(
                            a.goto(err1["Shoot"].path()),
                            a.shoot,
                            a.goto(err1["Flower2"].path()),
                            flower2command
                        )
                    )
                } else {
                    Scheduler.schedule(
                        sequential(
                            a.goto(nrm1["Shoot"].path()),
                            a.shoot,
                            a.goto(nrm1["Flower2"].path()),
                            flower2command
                        )
                    )
                }
            }
        )
    }

    override fun start() {
        sequence.enqueue()
    }

    override fun loop() {
        a.update()
    }
}