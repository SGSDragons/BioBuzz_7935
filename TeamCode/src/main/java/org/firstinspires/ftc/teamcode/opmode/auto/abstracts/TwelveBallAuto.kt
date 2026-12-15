package org.firstinspires.ftc.teamcode.opmode.auto.abstracts

import android.content.Context
import com.pedropathing.api.Paths
import com.pedropathing.api.PoseFactory
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.groups.Groups.sequential
import com.pedropathing.paths.Path
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import org.firstinspires.ftc.teamcode.utils.Automator
import org.firstinspires.ftc.teamcode.utils.PointArrayLoader
import org.firstinspires.ftc.teamcode.utils.enqueue

abstract class TwelveBallAuto(val isRed: Boolean) : OpMode() {
    val poseFactory: PoseFactory = PoseFactory.degrees().let {
        if (isRed) {
            it
        } else {
            it.mirrorAroundPoint(70.75, 70.75)
        }
    }

    lateinit var start: PointArrayLoader.Loaded
    lateinit var nrm1: PointArrayLoader.Loaded
    lateinit var err1: PointArrayLoader.Loaded
    lateinit var flower2: PointArrayLoader.Loaded
    //val err2: PointArrayLoader.Loaded = PointArrayLoader.load("12BallAutoErr2", poseFactory)
    // Err2 is no longer used

    private val parkStart = poseFactory.of(57.9692, 130.208, 90.0)
    private val park = poseFactory.of(11.3261, 116.582, 0.0)
    private val parkControl1 = poseFactory.of(31.3076, 93.8428, 0.0)

    fun park(): Path = Paths.curve(parkStart, parkControl1, park).linear(parkStart, park)

    lateinit var a: Automator
    lateinit var sequence: Command

    override fun init() {
        val context: Context = hardwareMap.appContext
        start = PointArrayLoader.load("12BallAutoStart", poseFactory, context)
        nrm1 = PointArrayLoader.load("12BallAutoNrm1", poseFactory, context)
        err1 = PointArrayLoader.load("12BallAutoErr1", poseFactory, context)
        flower2 = PointArrayLoader.load("12BallAutoFlower2", poseFactory, context)

        a = Automator(hardwareMap, start.startPose, isRed)

        val flower2command: Command = a.instantCommand {
            a.flowerIntake(flower2["Flower2Pickup"], flower2["Flower2Backup"], doShoot=a.isHiveUp, cycles=2).enqueue()
            a.goto(park()).enqueue()
        }

        sequence = sequential(
            a.shoot,
            a.goto(start["Flower1"].path()),
            a.flowerIntake(start["Flower1Pickup"], start["Flower1Backup"], doShoot=false, cycles=2),
            a.instantCommand {
                if (a.isHiveUp) {
                    sequential(
                        a.goto(err1["Shoot"].path()),
                        a.shoot,
                        a.goto(err1["Flower2"].path()),
                        flower2command
                    ).enqueue()
                } else {
                    sequential(
                        a.goto(nrm1["Shoot"].path()),
                        a.shoot,
                        a.goto(nrm1["Flower2"].path()),
                        flower2command
                    ).enqueue()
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