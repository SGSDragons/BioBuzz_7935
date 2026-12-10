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
import java.util.function.BooleanSupplier

fun Command.forTime(ms: Int): Command = race(this, waitMs(ms.toDouble()))
private var activeAutomator: Automator? = null
fun Command.run() {
    activeAutomator?.scheduleWrapper(this)
}

class Branch(
    val path: Command,
    val requirements: List<() -> Boolean> = emptyList(),
    val restrictions: List<() -> Boolean> = emptyList()
) {
    fun evaluate(): Boolean {
        val allRequirementsMet = requirements.all { it() }
        val anyRestrictionHit = restrictions.any { it() }

        return allRequirementsMet && !anyRestrictionHit
    }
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

    //region Commands
    fun scheduleWrapper(command: Command) {
        schedule(command)
    }

    val windupFlywheel: Command = register(newCommand(
        loop = { flywheel.run(targeter.flywheelSpeed) },
        endCondition = {
            val flywheelSpeed: Double = targeter.flywheelSpeed
            flywheel.velocity in (flywheelSpeed - 50)..(flywheelSpeed + 75)
        }
    ).forTime(5000))

    fun runFlywheel(): Command {
        return register(newCommand(
            loop = {
                flywheel.run(targeter.flywheelSpeed)
                intakeFeeder.feedShooter()
            },
            end = {
                flywheel.stop()
                intakeFeeder.setPowers(0.0, 0.0)
            },
            endCondition = { false }
        ))
    }

    val isHiveUp: Boolean
        get() = camera.isHiveUp(follower.pose().y())

    val startIntake: Command = register(instantCommand { intakeFeeder.setPowers(1.0) })

    val stopIntake: Command = register(instantCommand { intakeFeeder.setPowers(0.0) })

    val lowerRamp: Command = register(instantCommand { ramp.lower() })

    val agitateRamp: Command = register(instantCommand { ramp.agitate() })

    val raiseRamp: Command = register(instantCommand { ramp.raise() })

    val shoot = commandSequence {
            windupFlywheel
            runFlywheel().forTime(2000)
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
        return register(sequential(*parts.toTypedArray()))
    }

    fun gotoGroup(group: PointArrayLoader.Group): Command {
        val parts = ArrayList<Command>()
        if (group.waitBeforeMs > 0) parts += waitMs(group.waitBeforeMs.toDouble())
        group.steps.forEach { parts += goto(it.path()) }
        if (group.waitAfterMs > 0) parts += waitMs(group.waitAfterMs.toDouble())
        return register(sequential(*parts.toTypedArray()))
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
        return register(sequential(*parts.toTypedArray()))
    }

    fun waitFor(bool: BooleanSupplier): Command {
        return register(waitUntil(bool))
    }

    fun wait(ms: Int): Command {
        return register(waitMs(ms.toDouble()))
    }

    private val commandStack = ArrayDeque<MutableList<Command>>()

    fun <T : Command> register(command: T): T {
        commandStack.lastOrNull()?.add(command)
        return command
    }

    fun commandSequence(block: () -> Unit): Command {
        val collected = mutableListOf<Command>()
        commandStack.addLast(collected)
        try {
            block()
        } finally {
            commandStack.removeLast()
        }
        return sequential(*collected.toTypedArray())
    }

    fun concurrentCommand(vararg commands: Command): Command {
        return parallel(*commands)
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

    fun branch(vararg branches: Branch, elsePath: Command): Command {
        return branches.firstOrNull { it.evaluate() }?.path ?: elsePath
    }

    fun update() {
        follower.update()
        ramp.update()
        camera.update()
        Scheduler.execute()
        turret.setAngle(targeter.aimValue)
        flywheel.update()
    }
    //endregion

}