package org.firstinspires.ftc.teamcode.opmode.auto.abstracts

import com.pedropathing.api.Paths.*
import com.pedropathing.api.PoseFactory
import com.pedropathing.ivy.Command
import com.pedropathing.ivy.groups.Groups.sequential
import com.pedropathing.paths.Path
import com.qualcomm.robotcore.eventloop.opmode.OpMode
import org.firstinspires.ftc.teamcode.subsystem.Automator
import org.firstinspires.ftc.teamcode.subsystem.enqueue

abstract class SimplyMoveAuto(val isRed: Boolean): OpMode() {
    val poseFactory: PoseFactory = PoseFactory.degrees().let {
        if (isRed) {
            it
        } else {
            it.mirrorAroundPoint(70.75, 70.75)
        }
    }

    private val simple = poseFactory.of(15.5461, 133.7975, 90.0)
    private val park = poseFactory.of(7.5618, 114.2464, 0.0)
    private val parkControl1 = poseFactory.of(19.7777, 110.008, 0.0)

    fun Park(): Path = curve(simple, parkControl1, park).linear(simple, park)

    lateinit var a: Automator

    override fun init() {
        a = Automator(hardwareMap, simple, isRed)
    }

    override fun start() {
        a.goto(Park()).enqueue()
    }

    override fun loop() {
        a.update()
    }
}