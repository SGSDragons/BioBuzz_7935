package org.firstinspires.ftc.teamcode.opmode.tests

import com.acmerobotics.dashboard.config.Config
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.Scheduler
import com.pedropathing.ivy.commands.Commands
import com.pedropathing.ivy.groups.Groups.sequential
import com.qualcomm.robotcore.eventloop.opmode.Autonomous
import com.qualcomm.robotcore.eventloop.opmode.Disabled
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import com.qualcomm.robotcore.hardware.DcMotorSimple

//@Config
object AutoIfTest {
    @JvmField var bool: Boolean = false
}

@Autonomous(name = "Test Bool", group = "Test")
@Disabled
class TestHiveUp: OpMode() {
    lateinit var sequence: Command

    fun instantCommand(op: () -> Unit): Command {
        return Command.build()
            .setStart { op() }
            .setDone { true }
    }

    override fun init() {
        val motor: DcMotorSimple = hardwareMap.get(DcMotorSimple::class.java, "motor")

        sequence = sequential(
            Commands.waitMs(3000.0),
            instantCommand {
                if (AutoIfTest.bool) {
                    Scheduler.schedule(
                        instantCommand {
                            motor.power = 1.0
                        }
                    )
                } else {
                    Scheduler.schedule(
                        instantCommand {
                            motor.power = -0.1
                        }
                    )
                }
            }
        )
    }

    override fun start() {
        Scheduler.schedule(sequence)
    }

    override fun loop() {
        Scheduler.execute()
    }
}