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
           // error 2
        }

        sequence = sequential(
            // Main
        )
    }

    override fun start() {
        sequence.run()
    }

    override fun loop() {
        a.update()
    }
}