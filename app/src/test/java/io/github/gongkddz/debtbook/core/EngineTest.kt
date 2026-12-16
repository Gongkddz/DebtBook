package io.github.gongkddz.debtbook.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

class EngineTest {

    private val t0 = 1_767_225_600L  // 2026-01-01 00:00 UTC
    private val day = 86_400L
    private val month = 30L * day

    private fun d(id: Long = 1, amount: String = "1000", rate: String = "0.10", at: Long = t0) =
        Debt(id, 1L, BigDecimal(amount), BigDecimal(rate), at)

    private fun p(id: Long = 1, amount: String = "500", at: Long = t0) =
        Payment(id, BigDecimal(amount), at)

    private fun y(v: BigDecimal) = v.setScale(2, RoundingMode.HALF_UP).toDouble()

    @Test fun t1_oneDay() {
        val s = Engine.snapshot(listOf(d()), emptyList(), t0 + day)
        assertEquals(1003.182058, s.total.toDouble(), 0.000001)
    }

    @Test fun t2_sevenDays() {
        val s = Engine.snapshot(listOf(d()), emptyList(), t0 + 7 * day)
        assertEquals(1022.488173, s.total.toDouble(), 0.000001)
    }

    @Test fun t3_thirtyDays() {
        val s = Engine.snapshot(listOf(d()), emptyList(), t0 + month)
        assertEquals(1100.0, y(s.total), 0.000001)
    }

    @Test fun t4_360Days() {
        val s = Engine.snapshot(listOf(d()), emptyList(), t0 + 360 * day)
        assertEquals(3138.43, y(s.total), 0.01)
    }

    @Test fun t5_paySameDay() {
        val s = Engine.snapshot(listOf(d()), listOf(p(at = t0)), t0)
        assertEquals(500.0, y(s.total), 0.0001)
        assertEquals(500.0, y(s.states[0].principal), 0.0001)   // 先本后息
        assertEquals(0.0, y(s.states[0].interest), 0.0001)
    }

    @Test fun t6_payAfterOneMonth() {
        val s = Engine.snapshot(listOf(d()), listOf(p(at = t0 + month)), t0 + month)
        assertEquals(500.0, y(s.states[0].principal), 0.0001)
        assertEquals(100.0, y(s.states[0].interest), 0.0001)
        assertEquals(600.0, y(s.total), 0.0001)
    }

    @Test fun t7_overpay() {
        val s = Engine.snapshot(listOf(d()), listOf(p(amount = "1500", at = t0 + month)), t0 + month)
        assertEquals(0.0, y(s.total), 0.0001)
        assertEquals(400.0, y(s.credit), 0.0001)
    }

    @Test fun t8_twoDebtsFifo() {
        val debts = listOf(d(1, "1000", at = t0), d(2, "500", at = t0))
        val s = Engine.snapshot(debts, listOf(p(amount = "1200", at = t0 + month)), t0 + month)
        assertEquals(0.0, y(s.states[0].principal), 0.0001)   // 老笔清
        assertEquals(400.0, y(s.states[1].principal), 0.0001) // 新笔 P=400
        assertEquals(50.0, y(s.states[1].interest), 0.0001)   // 500 涨 30 天 = 50
        assertEquals(450.0, y(s.total), 0.0001)
    }

    @Test fun t9_identity() {
        val debts = listOf(d(1, "1000", at = t0), d(2, "750", rate = "0.08", at = t0 + 3 * day))
        val pays = listOf(p(1, "300", at = t0 + 20 * day), p(2, "800", at = t0 + 45 * day))
        val s = Engine.snapshot(debts, pays, t0 + 90 * day)
        val p0 = debts.fold(BigDecimal.ZERO) { a, b -> a + b.principal0 }
        val lhs = s.total + s.totalPaid + s.credit - p0
        assertEquals(y(lhs), y(s.accruedInterest), 0.01)
        assertTrue(s.accruedInterest.signum() > 0)
    }

    @Test fun t10_monotonic() {
        var last = BigDecimal.ZERO
        for (k in 0..120L) {
            val s = Engine.snapshot(listOf(d()), emptyList(), t0 + k)
            assertTrue("第 $k 秒应当大于上一秒", s.total > last)
            last = s.total
        }
    }

    @Test fun t12_payoffPlan_110() {
        val s = Engine.snapshot(listOf(d()), emptyList(), t0)
        // 月供 110（= 初始月息 100 再加 10）：1000*1.1^n − 1100*(1.1^n−1) 清零点在 26 个月
        val plan = Engine.payoffPlan(s.states, BigDecimal("110"))
        assertEquals(26, plan.months)
        // 最后一个月只需还清尾款，不是整月月供：前 25 个月 ×110 + 第 26 个月尾款 18.18
        assertEquals("2768.18", plan.totalPaid.setScale(2, RoundingMode.HALF_UP).toPlainString())
        assertEquals("1768.18", plan.interestPaid.setScale(2, RoundingMode.HALF_UP).toPlainString())
        assertTrue(!plan.neverClears)
    }

    @Test fun t13_payoffPlan_200() {
        val s = Engine.snapshot(listOf(d()), emptyList(), t0)
        // 月供 200：1.1^n >= 2 → 8 个月，总还 1600，利息 600
        val plan = Engine.payoffPlan(s.states, BigDecimal("200"))
        assertEquals(8, plan.months)
        // 前 7 个月 ×200 + 第 8 个月尾款 56.41
        assertEquals("1456.41", plan.totalPaid.setScale(2, RoundingMode.HALF_UP).toPlainString())
        assertEquals("456.41", plan.interestPaid.setScale(2, RoundingMode.HALF_UP).toPlainString())
    }

    @Test fun t14_payoffPlan_never() {
        val s = Engine.snapshot(listOf(d()), emptyList(), t0)
        // 月供 100 恰好等于首月利息 → 永远还不清
        val plan = Engine.payoffPlan(s.states, BigDecimal("100"))
        assertTrue(plan.neverClears)
        assertEquals(-1, plan.months)
    }

    @Test fun t11_projection() {
        val s = Engine.snapshot(listOf(d()), emptyList(), t0)
        assertEquals(1100.0, y(Engine.project(s.total, month)), 0.0001)
        assertEquals(3138.43, y(Engine.project(s.total, 360 * day)), 0.01)
    }
}
