package org.firstinspires.ftc.teamcode.opmode.auto

import com.qualcomm.robotcore.eventloop.opmode.Autonomous
import org.firstinspires.ftc.teamcode.opmode.auto.abstracts.WaitTipAuto

@Autonomous(name = "Red Wait Tip")
class RedWaitTipAuto: WaitTipAuto(true)