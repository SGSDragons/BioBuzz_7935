package org.firstinspires.ftc.teamcode.subsystem

import com.pedropathing.follower.Follower
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.Scheduler
import com.pedropathing.ivy.Scheduler.schedule
import com.pedropathing.ivy.commands.Commands.waitMs
import com.pedropathing.ivy.commands.Commands.waitUntil
import com.pedropathing.ivy.groups.Groups.parallel
import com.pedropathing.ivy.groups.Groups.race
import com.pedropathing.ivy.groups.Groups.sequential
import com.pedropathing.ivy.pedro.PedroCommands.follow
import com.pedropathing.math.Pose
import com.pedropathing.paths.Path
import com.qualcomm.robotcore.hardware.HardwareMap
import org.firstinspires.ftc.teamcode.pedro.Constants
import org.firstinspires.ftc.teamcode.pedro.PointArrayLoader
import org.firstinspires.ftc.teamcode.utils.Telemetry
import java.util.function.BooleanSupplier
import kotlin.reflect.KMutableProperty0

fun Command.forTime(ms: Int): Command = race(this, waitMs(ms.toDouble()))
var activeAutomator: Automator? = null
fun Command.run() {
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

    val shoot: Command = commandSequence(
        windupFlywheel,
        runFlywheel.forTime(2000)
    )

    fun waitFor(bool: BooleanSupplier): Command {
        return waitUntil(bool)
    }

    fun wait(ms: Int): Command {
        return waitMs(ms.toDouble())
    }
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
        return commandSequence(*parts.toTypedArray())
    }

    fun gotoName(name: String, auto: PointArrayLoader.Loaded): Command {
        return goto(auto[name].path())
    }

    fun gotoGroup(group: PointArrayLoader.Group): Command {
        val parts = ArrayList<Command>()
        if (group.waitBeforeMs > 0) parts += waitMs(group.waitBeforeMs.toDouble())
        group.steps.forEach { parts += goto(it.path()) }
        if (group.waitAfterMs > 0) parts += waitMs(group.waitAfterMs.toDouble())
        return commandSequence(*parts.toTypedArray())
    }

    fun runSequence(auto: PointArrayLoader.Loaded): Command {
        val seq = auto.sequence
        val parts = ArrayList<Command>()
        for ((i, step) in seq.withIndex()) {
            val g = step.group
            if (g != null && g !== seq.getOrNull(i - 1)?.group && g.waitBeforeMs > 0) {
                parts += waitMs(g.waitBeforeMs.toDouble())
            }
            parts += goto(step.path())
            if (g != null && g !== seq.getOrNull(i + 1)?.group && g.waitAfterMs > 0) {
                parts += waitMs(g.waitAfterMs.toDouble())
            }
        }
        return commandSequence(*parts.toTypedArray())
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

    fun commandSequence(vararg commands: Command): Command {
        return sequential(*commands)
    }

    fun concurrentCommand(vararg commands: Command): Command {
        return parallel(*commands)
    }

    fun instantCommand(op: () -> Unit): Command {
        return Command.build()
            .setStart { op() }
            .setDone { true }
    }

    fun gotoFromHere(step: PointArrayLoader.Step): Command =
        com.pedropathing.ivy.commands.Commands.lazy {
            follow(follower, step.pathFrom(follower.pose()))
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

}