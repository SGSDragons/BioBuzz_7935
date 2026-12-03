package org.firstinspires.ftc.teamcode.utils

import com.pedropathing.math.Pose

class Vector4(
    var x: Double,
    var y: Double,
    var z: Double,
    var w: Double,
    var yaw: Double = 0.0,
    var pitch: Double = 0.0,
    var roll: Double = 0.0,
    var anaYaw: Double = 0.0,
    var anaPitch: Double = 0.0,
    var anaRoll: Double = 0.0
) {
    fun getAsVector3(): Vector3 {
        return Vector3(x, y, z, yaw, pitch, roll)
    }
}

class Vector3(
    var x: Double,
    var y: Double,
    var z: Double,
    var yaw: Double = 0.0,
    var pitch: Double = 0.0,
    var roll: Double = 0.0
) {
    fun getAsPose(): Pose {
        return Pose(x, y, Math.toRadians(yaw))
    }
}


class Vector2(
    var x: Double,
    var y: Double,
    var heading: Double = 0.0
) {
    fun getAsPose(): Pose {
        return Pose(x, y, Math.toRadians(heading))
    }
}