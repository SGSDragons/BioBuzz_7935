package org.firstinspires.ftc.teamcode.utils

import com.pedropathing.api.Paths
import com.pedropathing.follower.Follower
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.Scheduler
import com.pedropathing.ivy.Scheduler.schedule
import com.pedropathing.ivy.commands.Commands
import com.pedropathing.ivy.commands.Commands.waitMs
import com.pedropathing.ivy.groups.Groups.race
import com.pedropathing.ivy.groups.Groups.sequential
import com.pedropathing.ivy.pedro.PedroCommands.follow
import com.pedropathing.math.Pose
import com.pedropathing.paths.Path
import com.qualcomm.robotcore.hardware.HardwareMap
import org.firstinspires.ftc.teamcode.pedro.Constants
import org.firstinspires.ftc.teamcode.pedro.PointArrayLoader
import org.firstinspires.ftc.teamcode.subsystem.Camera
import org.firstinspires.ftc.teamcode.subsystem.Flywheel
import org.firstinspires.ftc.teamcode.subsystem.IntakeFeeder
import org.firstinspires.ftc.teamcode.subsystem.Ramp
import org.firstinspires.ftc.teamcode.subsystem.Targeter
import org.firstinspires.ftc.teamcode.subsystem.Turret
import kotlin.math.cos
import kotlin.math.sin
import kotlin.reflect.KMutableProperty0

fun Command.forTime(ms: Int): Command = race(this, waitMs(ms.toDouble()))
var activeAutomator: Automator? = null
fun Command.enqueue() {
    activeAutomator?.scheduleWrapper(this)
}

class Automator(val hardwareMap: HardwareMap, val start: Pose, val isRed: Boolean) {

    //region Class Definitions
    val follower: Follower = Constants.create(hardwareMap).also { it.setPose(start) }
    val targeter: Targeter = Targeter(follower, isRed)
    val flywheel: Flywheel = Flywheel(hardwareMap)
    val turret: Turret = Turret(hardwareMap)
    val intakeFeeder: IntakeFeeder = IntakeFeeder(hardwareMap)
    val ramp: Ramp = Ramp(hardwareMap)
    val camera: Camera = Camera(hardwareMap, isRed)

    //endregion

    init {
        Scheduler.reset()
        activeAutomator = this
        turret.setAngle(targeter.aimValue)
    }

    // region Commands
    fun scheduleWrapper(command: Command) {
        schedule(command)
    }

    val windupFlywheel: Command = newCommand(
        loop = { flywheel.run(targeter.flywheelSpeed) },
        endCondition = {
            val flywheelSpeed: Double = targeter.flywheelSpeed
            flywheel.velocity in (flywheelSpeed - 50)..(flywheelSpeed + 75)
        }
    ).forTime(5000)

    val runFlywheel: Command = newCommand(
        loop = {
            flywheel.run(targeter.flywheelSpeed)
            intakeFeeder.feedShooter()
        },
        end = {
            flywheel.stop()
            intakeFeeder.setPowers(0.0, 0.0)
        },
        endCondition = { false }
    )

    val isHiveUp: Boolean
        get() = camera.isHiveUp(follower.pose().y())

    val startIntake: Command = instantCommand { intakeFeeder.setPowers(1.0) }

    val stopIntake: Command = instantCommand { intakeFeeder.setPowers(0.0) }

    val lowerRamp: Command = instantCommand { ramp.lower() }

    val agitateRamp: Command = instantCommand { ramp.agitate() }

    val raiseRamp: Command = instantCommand { ramp.raise() }

    val shoot: Command = sequential(
        instantCommand { follower.stop() },
        windupFlywheel,
        runFlywheel.forTime(2000)
    )
    //endregion

    //region Helper Functions
    fun goto(path: Path): Command {
        val drive = follow(follower, path)
        val waits = PointArrayLoader.waitsFor(path)
        if (waits == null || !waits.any) return drive

        val parts = ArrayList<Command>()
        if (waits.beforeMs > 0) parts += waitMs(waits.beforeMs.toDouble())
        parts += drive
        if (waits.afterMs > 0) parts += waitMs(waits.afterMs.toDouble())
        return sequential(*parts.toTypedArray())
    }

    fun gotoFromHere(step: PointArrayLoader.Step): Command =
        Commands.lazy {
            follow(follower, step.pathFrom(follower.pose()))
        }

    fun log(key: String, value: Any): Command {
        return instantCommand {
            Telemetry.put(key) { value }
        }
    }

    fun <T> setVar(prop: KMutableProperty0<T>, value: T): Command {
        return instantCommand {
            prop.set(value)
        }
    }

    fun flowerIntake(approachPath: PointArrayLoader.Step, exitPath: PointArrayLoader.Step, doShoot: Boolean, cycles: Int = 3): Command {
        val sequence = mutableListOf<Command>()
        sequence += lowerRamp
        sequence += waitMs(250.0)
        sequence += startIntake
        sequence += goto(approachPath.path()).forTime(1000)

        sequence += agitateRamp
        sequence += waitMs(250.0)
        sequence += lowerRamp

        repeat(cycles) {
            sequence += reverseForward(approachPath.path().endPose(), 3.0, 0.0).forTime(1000)
        }

        if (doShoot) {
            sequence += shoot
        }
        sequence += goto(exitPath.path()).forTime(3000)
        sequence += raiseRamp
        sequence += stopIntake
        return sequential(*sequence.toTypedArray())

    }

    fun instantCommand(op: () -> Unit): Command {
        return Command.build()
            .setStart { op() }
            .setDone { true }
    }

    fun newCommand(
        start: () -> Unit = {},
        loop: () -> Unit = {},
        end: () -> Unit = {},
        endCondition: () -> Boolean = { false }
    ): Command {
        return Command.build()
            .setStart { start() }
            .setExecute { loop() }
            .setDone { endCondition() }
            .setEnd { end() }
    }

    fun update() {
        follower.update()
        ramp.update()
        camera.update()
        Scheduler.execute()
        turret.setAngle(targeter.aimValue)
        flywheel.update()
        Telemetry.send()
    }
    //endregion

    fun reverseForward(startPose: Pose, reverse: Double, strafe: Double): Command {
        val heading = startPose.heading() // radians in Pedro's coordinate system

        // Step backward along (-cos(heading), -sin(heading)) so it works for any pose
        val reversePose = Pose(
            startPose.x() - reverse * cos(heading) - strafe * sin(heading),
            startPose.y() - reverse * sin(heading) + strafe * cos(heading),
            heading
        )

        val reversePath = Paths.line(startPose, reversePose).constant(heading)
        val forwardPath = Paths.line(reversePose, startPose).constant(heading)

        return goto(Paths.path(reversePath, forwardPath))
    }


}