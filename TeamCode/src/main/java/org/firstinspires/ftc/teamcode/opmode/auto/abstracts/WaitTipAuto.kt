package org.firstinspires.ftc.teamcode.opmode.auto.abstracts

import com.pedropathing.api.PoseFactory
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.commands.Commands.waitMs
import com.pedropathing.ivy.commands.Commands.waitUntil
import com.pedropathing.ivy.groups.Groups.race
import com.pedropathing.ivy.groups.Groups.sequential
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import org.firstinspires.ftc.teamcode.pedro.Constants
import org.firstinspires.ftc.teamcode.utils.PointArrayLoader
import org.firstinspires.ftc.teamcode.utils.Automator
import org.firstinspires.ftc.teamcode.utils.enqueue

abstract class WaitTipAuto(val isRed: Boolean): OpMode() {

    val poseFactory: PoseFactory = PoseFactory.degrees().let {
        if (isRed) {
            it
        } else {
            it.mirrorAroundPoint(70.75, 70.75)
        }
    }

    val auto = PointArrayLoader.load("WaitTipAuto", poseFactory).also {
        it.customize("Load") { path ->
            path.with(
                Constants.foresightConfig.maxPathSpeed.at(20.0)
            )
        }
    }
    lateinit var a: Automator
    lateinit var sequence: Command

    override fun init() {
        a = Automator(hardwareMap, auto.startPose, isRed)

        sequence = sequential(
            race(
                sequential(
                    waitUntil { a.isHiveUp },
                    waitMs(1000.0),
                    a.shoot,
                    a.goto(auto["Flower"].path()),
                    a.flowerIntake(auto["Load"], auto["Backup"], doShoot=true)
                ),
                waitMs(27000.0)
            ),
            a.gotoFromHere(auto["Park"])
        )
    }

    override fun start() {
        sequence.enqueue()
    }

    override fun loop() {
        a.update()
    }

}