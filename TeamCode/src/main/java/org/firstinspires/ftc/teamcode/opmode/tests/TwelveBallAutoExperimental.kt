package org.firstinspires.ftc.teamcode.opmode.tests

import com.pedropathing.api.PoseFactory
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.Scheduler.schedule
import com.pedropathing.ivy.groups.Groups.parallel
import com.pedropathing.ivy.groups.Groups.sequential
import com.qualcomm.robotcore.eventloop.opmode.Autonomous
import com.qualcomm.robotcore.eventloop.opmode.Disabled
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode
import org.firstinspires.ftc.teamcode.pedro.Constants
import org.firstinspires.ftc.teamcode.pedro.PointArrayLoader
import org.firstinspires.ftc.teamcode.utils.Automator
import org.firstinspires.ftc.teamcode.utils.Telemetry

@Autonomous(name = "TwelveBallAutoExperimental", group = "Test")
@Disabled
class TwelveBallAutoExperimental : LinearOpMode() {
    val isRed = true
    val poseFactory: PoseFactory = PoseFactory.degrees().let {
        if (isRed) {
            it
        } else {
            it.mirrorAroundPoint(70.75, 70.75)
        }
    }

    lateinit var automator: Automator
    val auto = PointArrayLoader.load("ExperimentalTwelveBallAuto", poseFactory).also { it ->
        listOf("FlowerPickup1", "FlowerPickup2").forEach { name ->
            it.customize(name) { it.with(Constants.foresightConfig.maxPathSpeed.at(0.4)) }
        }
    }

    fun autoRoutine(a: Automator): Command = sequential(
        a.windupFlywheel,
        a.shoot,

        // Take from flower 1
        a.startIntake,
        a.goto(auto["PrepFlowerPickup1"].path()),
        a.lowerRamp,
        parallel(
            a.goto(auto["FlowerPickup1"].path()),
            a.agitateRamp
        ),
        a.goto(auto["FlowerBackup1"].path()),
        a.raiseRamp,
        a.stopIntake,

        // Traverse and shoot
        a.goto(auto["Traverse1"].path()),
        a.shoot,

        // Take from flower 2
        a.startIntake,
        a.goto(auto["PrepFlowerPickup2"].path()),
        a.lowerRamp,
        sequential(
            a.goto(auto["FlowerPickup2"].path()),
            a.agitateRamp
        ),
        a.goto(auto["FlowerBackup2"].path()),
        a.raiseRamp,
        a.stopIntake,

        // Shoot
        a.goto(auto["Traverse2"].path()),
        a.shoot,
        a.goto(auto["Park"].path())

    )

    override fun runOpMode() {

        automator = Automator(hardwareMap, auto.startPose, isRed)

        waitForStart()
        schedule(autoRoutine(automator))

        while (opModeIsActive()) {
            automator.update()
            Telemetry.send()
        }
    }
}