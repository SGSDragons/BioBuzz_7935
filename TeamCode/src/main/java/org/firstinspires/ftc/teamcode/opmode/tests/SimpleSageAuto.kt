package org.firstinspires.ftc.teamcode.opmode.tests

import com.pedropathing.api.Paths
import com.pedropathing.api.PoseFactory
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.Scheduler
import com.pedropathing.ivy.commands.Commands.waitUntil
import com.pedropathing.ivy.groups.Groups.sequential
import com.pedropathing.paths.Path
import com.qualcomm.robotcore.eventloop.opmode.Autonomous
import com.qualcomm.robotcore.eventloop.opmode.Disabled
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import com.qualcomm.robotcore.util.ElapsedTime
import org.firstinspires.ftc.teamcode.pedro.PointArrayLoader
import org.firstinspires.ftc.teamcode.subsystem.Automator
import org.firstinspires.ftc.teamcode.subsystem.enqueue

@Autonomous(name = "Simple Sage")
@Disabled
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

    private val emergencyPark = poseFactory.of(6.6466, 121.1327, 0.0)
    private val emergencyParkControl1 = poseFactory.of(59.3497, 111.911, 0.0)
    private val emergencyParkControl2 = poseFactory.of(22.4314, 119.9383, 0.0)

    val timer: ElapsedTime = ElapsedTime()

    fun emergencyPark(): Path = Paths.curve(auto.startPose, emergencyParkControl1, emergencyParkControl2, emergencyPark).linear(auto.startPose, emergencyPark)

    override fun init() {
        a = Automator(hardwareMap, auto.startPose, isRed)

        val tooLong: Command = a.instantCommand { a.goto(emergencyPark()) }

        path = sequential(
            waitUntil { a.isHiveUp || timer.milliseconds() > 20000 },
            a.instantCommand {
                if (a.isHiveUp) {
                    Scheduler.schedule(
                        a.shoot,
                        a.goto(auto["Park"].path())
                    )
                } else{
                    Scheduler.schedule(
                        a.goto(auto["Park"].path())
                    )
                }
            }
        )
    }

    override fun start() {
        timer.reset()
        path.enqueue()
    }

    override fun loop() {
        a.update()
    }

}