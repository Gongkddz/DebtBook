package io.github.gongkddz.debtbook.core

import java.math.BigDecimal

/**
 * 账务引擎：从「借款列表 + 还款列表」这两个原始事实，全量重算任意时刻的快照。
 *
 * 不做增量累加 —— 所以 App 关着的时候利息照算，也不会漂移。
 */
object Engine {

    private class Live(val debt: Debt) {
        var p: BigDecimal = debt.principal0
        var i: BigDecimal = Money.ZERO
        var last: Long = debt.startSec
        var paidP: BigDecimal = Money.ZERO
        var paidI: BigDecimal = Money.ZERO
    }

    private fun accrue(s: Live, at: Long) {
        if (at <= s.last) return
        val total = s.p + s.i
        if (total.signum() != 0) {
            val grown = Interest.grow(total, s.debt.monthlyRate, at - s.last)
            s.i = grown - s.p          // 增长全部记在利息上（利息实时资本化）
            if (s.i.signum() < 0) s.i = Money.ZERO
        }
        s.last = at
    }

    fun snapshot(
        debts: List<Debt>,
        payments: List<Payment>,
        nowSec: Long,
    ): Snapshot {
        val live = LinkedHashMap<Long, Live>()

        // 事件排序：先借款后还款；同一秒按 id
        data class Ev(val t: Long, val kind: Int, val id: Long, val debt: Debt?, val pay: Payment?)
        val events = ArrayList<Ev>(debts.size + payments.size)
        debts.forEach { events += Ev(it.startSec, 0, it.id, it, null) }
        payments.forEach { events += Ev(it.paySec, 1, it.id, null, it) }
        events.sortWith(compareBy({ it.t }, { it.kind }, { it.id }))

        val allocations = ArrayList<Allocation>(payments.size)
        var credit = Money.ZERO
        var totalPaid = Money.ZERO

        for (ev in events) {
            if (ev.t > nowSec) break          // 只重放到"当前时刻"，未来的事件不参与
            live.values.forEach { accrue(it, ev.t) }

            val d = ev.debt
            if (d != null) {
                val s = Live(d)
                live[d.id] = s
                continue
            }

            val pay = ev.pay ?: continue
            totalPaid = totalPaid + pay.amount
            var rest = pay.amount
            val ordered = live.values.sortedWith(compareBy({ it.debt.startSec }, { it.debt.id }))
            var touched = false
            for (s in ordered) {
                if (rest.signum() <= 0) break
                val dP = minOf(rest, s.p)
                if (dP.signum() > 0) { s.p -= dP; s.paidP += dP; rest -= dP }
                val dI = minOf(rest, s.i)
                if (dI.signum() > 0) { s.i -= dI; s.paidI += dI; rest -= dI }
                if (dP.signum() > 0 || dI.signum() > 0) {
                    touched = true
                    allocations += Allocation(pay.id, s.debt.id, dP, dI)
                }
                if (s.p.signum() == 0 && s.i < Money.HALF_CENT) { s.i = Money.ZERO }
            }
            if (rest.signum() > 0) {
                credit += rest
                allocations += Allocation(pay.id, -1L, Money.ZERO, Money.ZERO, rest)
            }
            if (!touched && rest.signum() > 0) credit += Money.ZERO
        }

        live.values.forEach { accrue(it, nowSec) }

        val states = live.values
            .sortedWith(compareBy({ it.debt.startSec }, { it.debt.id }))
            .map { DebtState(it.debt, it.p, it.i, it.paidP, it.paidI) }

        var total = Money.ZERO
        var tP = Money.ZERO
        var tI = Money.ZERO
        var p0 = Money.ZERO
        states.forEach { s ->
            total += s.outstanding; tP += s.principal; tI += s.interest; p0 += s.debt.principal0
        }
        // 对账恒等式：欠款 = 原始本金 + 累计产生利息 - 实际抵扣的还款
        val accrued = total + (totalPaid - credit) - p0

        return Snapshot(
            nowSec = nowSec,
            states = states,
            total = total,
            totalPrincipal = tP,
            totalInterest = tI,
            totalPaid = totalPaid,
            credit = credit,
            accruedInterest = accrued,
            allocations = allocations,
        )
    }

    /**
     * 还清模拟：从现在起每月固定还 [monthlyPayment] 元，按各笔自己的月利率复利，
     * 还款从老到新分摊。返回需要多少个月、还要还多少、其中多少是利息。
     */
    fun payoffPlan(states: List<DebtState>, monthlyPayment: BigDecimal): PayoffPlan {
        if (states.isEmpty() || monthlyPayment.signum() <= 0) return PayoffPlan(0, Money.ZERO, Money.ZERO, false)
        var balances = states.map { it.outstanding to it.debt.monthlyRate }.toMutableList()
        val initial = balances.fold(Money.ZERO) { a, b -> a + b.first }
        var paid = Money.ZERO
        val maxMonths = 600
        for (m in 1..maxMonths) {
            balances = balances.map { Interest.grow(it.first, it.second, Interest.SEC_PER_MONTH) to it.second }.toMutableList()
            var total = balances.fold(Money.ZERO) { a, b -> a + b.first }
            if (m == 1 && monthlyPayment <= total - initial + Money.CENT) {
                return PayoffPlan(-1, Money.ZERO, Money.ZERO, true)
            }
            var rest = if (monthlyPayment < total) monthlyPayment else total
            val pay = rest
            for (i in balances.indices) {
                if (rest.signum() <= 0) break
                val take = minOf(rest, balances[i].first)
                balances[i] = (balances[i].first - take) to balances[i].second
                rest -= take
            }
            paid += pay
            total = balances.fold(Money.ZERO) { a, b -> a + b.first }
            if (total < Money.HALF_CENT) {
                return PayoffPlan(m, paid, paid - initial, false)
            }
        }
        return PayoffPlan(-1, Money.ZERO, Money.ZERO, true)
    }

    /** 各笔按自己的利率增长后求和 —— 用于"不还钱 N 秒之后欠多少"。 */
    fun projectStates(states: List<DebtState>, afterSec: Long): BigDecimal {
        var sum: BigDecimal = Money.ZERO
        states.forEach { st ->
            sum += Interest.grow(st.outstanding, st.debt.monthlyRate, afterSec)
        }
        return sum
    }

    /** 假设从现在起不再还款，[afterSec] 秒之后的总欠款（单一利率近似）。 */
    fun project(total: BigDecimal, afterSec: Long, monthlyRate: BigDecimal = BigDecimal("0.10")): BigDecimal =
        Interest.grow(total, monthlyRate, afterSec)
}
