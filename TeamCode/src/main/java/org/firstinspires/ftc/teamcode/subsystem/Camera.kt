package org.firstinspires.ftc.teamcode.subsystem

import com.pedropathing.math.Pose
import com.qualcomm.hardware.limelightvision.LLResult
import com.qualcomm.hardware.limelightvision.Limelight3A
import com.qualcomm.robotcore.hardware.HardwareMap
import org.firstinspires.ftc.teamcode.utils.Telemetry

class Camera(hardwareMap: HardwareMap, val isRed: Boolean) {
    val camera: Limelight3A = hardwareMap.get(Limelight3A::class.java, "Limelight Camera").also {
        it.pipelineSwitch(0)
        it.start()
    }

    var result: LLResult = camera.latestResult

    fun update() {
        result = camera.latestResult
        Telemetry.put("AprilTags Visible") { getAprilTagsInView() }
        Telemetry.put("Is Hive Visible") { getAprilTagsInView() }
    }

    fun getAprilTagsInView(): List<Int> {
        if (result.isValid){
            val tags = result.fiducialResults
            val aprilTags: MutableList<Int> = mutableListOf()
            for (tag in tags) {
                aprilTags.add(tag.fiducialId)
            }
            return aprilTags
        }
        return emptyList()
    }

    fun isHiveUp(y: Double): Boolean {
        val farSide: Boolean = y >= 70.75

        fun redCondition(tag: Int) = (tag in 30..33 && farSide) || (tag in 34..37 && !farSide)
        fun blueCondition(tag: Int) = (tag in 38..41 && farSide) || (tag in 42..45 && !farSide)

        var points: Int = 0

        points += getAprilTagsInView().count { tag ->
            if (isRed) redCondition(tag) else blueCondition(tag)
        }

        return points > 2
    }
}
