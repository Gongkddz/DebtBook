package io.github.gongkddz.debtbook.core

import java.math.BigDecimal

data class Creditor(val id: Long, val name: String)

/** 一笔借款。利率是"月复利"，默认 10%。 */
data class Debt(
    val id: Long,
    val creditorId: Long,
    val principal0: BigDecimal,
    val monthlyRate: BigDecimal = BigDecimal("0.10"),
    val startSec: Long,
    val note: String = "",
)

/** 一次还款。金额是整体，按从老到新分摊。 */
data class Payment(
    val id: Long,
    val amount: BigDecimal,
    val paySec: Long,
    val note: String = "",
)

/** 还款分摊到某笔借款的结果。debtId = -1 表示"多还余额"。 */
data class Allocation(
    val paymentId: Long,
    val debtId: Long,
    val principalPaid: BigDecimal,
    val interestPaid: BigDecimal,
    val spillOver: BigDecimal = Money.ZERO,
)

data class DebtState(
    val debt: Debt,
    val principal: BigDecimal,       // P 未还本金
    val interest: BigDecimal,        // I 未付利息
    val paidPrincipal: BigDecimal,
    val paidInterest: BigDecimal,
) {
    val outstanding: BigDecimal get() = principal + interest
    val settled: Boolean get() = principal.signum() == 0 && interest < Money.HALF_CENT
}

data class Snapshot(
    val nowSec: Long,
    val states: List<DebtState>,
    val total: BigDecimal,
    val totalPrincipal: BigDecimal,
    val totalInterest: BigDecimal,
    val totalPaid: BigDecimal,
    val credit: BigDecimal,
    val accruedInterest: BigDecimal,
    val allocations: List<Allocation>,
)

/** 还清模拟结果。months = -1 表示按这个月供永远还不清。 */
data class PayoffPlan(
    val months: Int,
    val totalPaid: BigDecimal,
    val interestPaid: BigDecimal,
    val neverClears: Boolean,
)
