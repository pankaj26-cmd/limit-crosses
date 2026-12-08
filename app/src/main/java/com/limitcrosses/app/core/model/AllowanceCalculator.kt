package com.limitcrosses.app.core.model

data class AllowanceEvaluation(
    val effectiveLimitMinutes: Int,
    val remainingSeconds: Long,
    val remainingBonusMinutes: Int,
    val totalBonusGrantedMinutes: Int
)

object AllowanceCalculator {

    const val MAX_BASE_LIMIT_MINUTES = 45
    const val MAX_ADMIN_EXTENSION_MINUTES = 120 // Up to 2 hours

    /**
     * Computes today's continuous remaining allowance and effective cap given:
     * - baseLimitMinutes (0..45)
     * - totalUsedSeconds (monitored foreground seconds today)
     * - activeExtensions (approved/modified grants active today, sorted chronologically)
     *
     * Anchoring each grant at maxOf(runningCapSec, baseline) ensures:
     * 1. Zero sudden countdown jumps if granted before the base limit expires.
     * 2. Full granted time (up to 120 min = 2 hours per grant) if granted after reaching or overshooting the base limit.
     */
    fun evaluateDailyAllowance(
        baseLimitMinutes: Int,
        totalUsedSeconds: Long,
        activeExtensions: List<ExtensionRequest>
    ): AllowanceEvaluation {
        val safeBaseMin = baseLimitMinutes.coerceIn(0, MAX_BASE_LIMIT_MINUTES)
        val baseLimitSec = safeBaseMin * 60L

        val sorted = activeExtensions.sortedBy { it.respondedAtEpochMs ?: it.requestedAtEpochMs }
        var runningCapSec = baseLimitSec
        var totalBonusGrantedMinutes = 0

        for (ext in sorted) {
            val grantedMin = ext.grantedMinutes.coerceIn(0, MAX_ADMIN_EXTENSION_MINUTES)
            if (grantedMin <= 0) continue

            val baseline = when {
                ext.baselineUsageSecondsAtApproval > 0L -> ext.baselineUsageSecondsAtApproval
                ext.usageSecondsAtRequest > 0L -> ext.usageSecondsAtRequest
                else -> baseLimitSec
            }
            val startAnchorSec = maxOf(runningCapSec, baseline)
            runningCapSec = startAnchorSec + (grantedMin * 60L)
            totalBonusGrantedMinutes += grantedMin
        }

        val totalRemainingSec = (runningCapSec - totalUsedSeconds).coerceAtLeast(0L)
        val bonusCapAboveBaseSec = (runningCapSec - baseLimitSec).coerceAtLeast(0L)
        val remainingBonusSec = totalRemainingSec.coerceAtMost(bonusCapAboveBaseSec)
        val remainingBonusMinutes = if (remainingBonusSec > 0L) {
            ((remainingBonusSec + 59L) / 60L).toInt()
        } else {
            0
        }

        val effectiveLimitMinutes = maxOf(
            safeBaseMin + totalBonusGrantedMinutes,
            ((runningCapSec + 59L) / 60L).toInt()
        )

        return AllowanceEvaluation(
            effectiveLimitMinutes = effectiveLimitMinutes,
            remainingSeconds = totalRemainingSec,
            remainingBonusMinutes = remainingBonusMinutes,
            totalBonusGrantedMinutes = totalBonusGrantedMinutes
        )
    }
}
