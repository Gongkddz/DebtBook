package io.github.gongkddz.debtbook.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** 全局精度：中间计算保留 DECIMAL128，只在实际展示时收敛到分。 */
val MC: MathContext = MathContext.DECIMAL128

object Money {
    @JvmField val ZERO: BigDecimal = BigDecimal.ZERO
    @JvmField val CENT: BigDecimal = BigDecimal("0.01")
    @JvmField val HALF_CENT: BigDecimal = BigDecimal("0.005")

    fun of(v: String): BigDecimal = BigDecimal(v)
    fun of(v: Double): BigDecimal = BigDecimal.valueOf(v)
    fun of(v: Long): BigDecimal = BigDecimal.valueOf(v)

    fun BigDecimal.cents(): BigDecimal = setScale(2, RoundingMode.HALF_UP)
    fun BigDecimal.yuan(): String = String.format("%,.2f", this.setScale(2, RoundingMode.HALF_UP))
}
