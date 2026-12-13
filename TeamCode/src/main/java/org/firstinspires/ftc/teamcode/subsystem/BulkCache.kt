package org.firstinspires.ftc.teamcode.subsystem

import com.qualcomm.hardware.lynx.LynxModule
import com.qualcomm.robotcore.hardware.HardwareMap

/**
 * Puts every hub into manual bulk caching. Call [clear] once at the top of each loop,
 * before any subsystem update, so all reads in that loop share one hub transaction.
 */
class BulkCache(hardwareMap: HardwareMap) {
    private val hubs: List<LynxModule> = hardwareMap.getAll(LynxModule::class.java).onEach {
        it.bulkCachingMode = LynxModule.BulkCachingMode.MANUAL
    }

    fun clear() {
        hubs.forEach { it.clearBulkCache() }
    }
}
