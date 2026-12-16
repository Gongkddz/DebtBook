package io.github.gongkddz.debtbook.core

import java.math.BigDecimal

/**
 * 连续复利：把「月复利 r」折算成每秒连续增长。
 *
 * 约束：恰好 30 天增长到 ×(1+r)；一年按 360 天。
 *   factor(dt) = (1 + r) ^ (dt / 30天)
 *              = exp( ln(1+r) * dt / 2592000 )
 * 该函数对任意 dt 连续可导，因此可以做到「每秒都在涨」。
 */
object Interest {
    const val SEC_PER_DAY = 86_400L
    const val SEC_PER_MONTH = 30L * SEC_PER_DAY   // 2_592_000
    const val SEC_PER_YEAR = 360L * SEC_PER_DAY

    /** 每秒连续增长指数 λ，r=0.10 时约 3.677090e-8。 */
    fun lambda(monthlyRate: BigDecimal): Double = Math.log(1.0 + monthlyRate.toDouble()) / SEC_PER_MONTH

    fun growthFactor(monthlyRate: BigDecimal, dtSec: Long): Double =
        Math.exp(lambda(monthlyRate) * dtSec.toDouble())

    fun grow(amount: BigDecimal, monthlyRate: BigDecimal, dtSec: Long): BigDecimal {
        if (amount.signum() == 0 || dtSec <= 0L) return amount
        return amount.multiply(BigDecimal(growthFactor(monthlyRate, dtSec)), MC)
    }

    /** 每秒增量（用于界面显示"每秒 +X 元"）。 */
    fun perSecond(amount: BigDecimal, monthlyRate: BigDecimal): BigDecimal =
        amount.multiply(BigDecimal(lambda(monthlyRate)), MC)
}
