package org.firstinspires.ftc.teamcode.opmode

import com.qualcomm.robotcore.eventloop.opmode.OpMode
import com.qualcomm.robotcore.eventloop.opmode.TeleOp
import org.firstinspires.ftc.teamcode.pedro.Localization
import org.firstinspires.ftc.teamcode.utils.RobotController


@TeleOp(name = "Red TeleOp 1")
class TeleOpRed1: OpMode() {


    private lateinit var robotController: RobotController

    override fun init() {
        robotController = RobotController(gamepad1, gamepad2, hardwareMap, true)
        robotController.setToPrevPose()
    }

    override fun start() { }

    override fun loop() {
        robotController.update()
    }
}