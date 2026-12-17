package org.firstinspires.ftc.teamcode.opmode

import com.qualcomm.robotcore.eventloop.opmode.OpMode
import com.qualcomm.robotcore.eventloop.opmode.TeleOp
import org.firstinspires.ftc.teamcode.pedro.Localization
import org.firstinspires.ftc.teamcode.utils.RobotController

@TeleOp(name = "Blue TeleOp 1")
class TeleOpBlue1: OpMode() {

    private lateinit var robotController: RobotController

    override fun init() {
        robotController = RobotController(gamepad1, gamepad2, hardwareMap, false)
        robotController.setToPrevPose()
    }

    override fun start() { }

    override fun loop() {
        robotController.update()
    }
}