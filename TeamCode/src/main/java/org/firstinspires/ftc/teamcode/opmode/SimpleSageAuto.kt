package org.firstinspires.ftc.teamcode.opmode

import com.pedropathing.api.PoseFactory
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.commands.Commands.waitUntil
import com.qualcomm.robotcore.eventloop.opmode.Autonomous
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import org.firstinspires.ftc.teamcode.pedro.PointArrayLoader
import org.firstinspires.ftc.teamcode.subsystem.Automator
import org.firstinspires.ftc.teamcode.subsystem.run

@Autonomous(name = "Simple Sage")
class SimpleSageAuto: OpMode() {
    val isRed: Boolean = true

    val poseFactory: PoseFactory = PoseFactory.degrees().let {
        if (isRed) {
            it
        } else {
            it.mirrorAroundPoint(70.75, 70.75)
        }
    }

    lateinit var a: Automator
    val auto = PointArrayLoader.load("Simple Sage", poseFactory)

    lateinit var path: Command

    override fun init() {
        a = Automator(hardwareMap, auto.startPose, isRed)

        path = a.scheduledCommand(
            waitUntil { a.isHiveUp },
            a.shoot,
            a.goto(auto["Park"].path())
        )
    }

    override fun start() {
        path.run()
    }

    override fun loop() {
        a.update()
    }

}