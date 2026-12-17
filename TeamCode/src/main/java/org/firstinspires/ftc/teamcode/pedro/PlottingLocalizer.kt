package org.firstinspires.ftc.teamcode.pedro

import com.pedropathing.localization.Localizer
import com.pedropathing.localization.MotionState
import com.pedropathing.math.Pose
import com.pedropathing.math.Twist
import com.pedropathing.math.Velocity
import org.firstinspires.ftc.teamcode.utils.FieldDrawing
import org.firstinspires.ftc.teamcode.utils.Telemetry

object Localization {
    @JvmStatic var prevPose: Pose = Pose(0.0, 0.0, 0.0)
}

class PlottingLocalizer(val pinpoint: Localizer): Localizer {

    override fun setPose(p0: Pose?) {
        pinpoint.setPose(p0)
    }

    override fun setX(x: Double) {
        pinpoint.setX(x)
    }

    override fun setY(y: Double) {
        pinpoint.setY(y)
    }

    override fun setHeading(heading: Double) {
        pinpoint.setHeading(heading)
    }

    override fun pose(): Pose? {
        return pinpoint.pose()
    }

    override fun twist(): Twist? {
        return pinpoint.twist()
    }

    override fun velocity(): Velocity? {
        return pinpoint.velocity()
    }

    override fun state(): MotionState? {
        return pinpoint.state()
    }

    override fun update() {
        pinpoint.update()
        val pose = pose()?: return
        Localization.prevPose = pose
        Telemetry.put("RobotX") { pose.x() }
        Telemetry.put("RobotY") { pose.y() }
        FieldDrawing.updateBotPose(pose)
    }

    override fun reset() {
        pinpoint.reset()
    }

    override fun debug(): Map<String?, Any?>? {
        return pinpoint.debug()
    }
}