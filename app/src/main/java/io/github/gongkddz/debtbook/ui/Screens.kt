package io.github.gongkddz.debtbook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gongkddz.debtbook.core.Engine
import io.github.gongkddz.debtbook.core.Money
import io.github.gongkddz.debtbook.core.Snapshot
import io.github.gongkddz.debtbook.data.LedgerData
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale

// ---------------- 借款列表 ----------------

@Composable
fun DebtsScreen(data: LedgerData, snap: Snapshot, onOpen: (Long) -> Unit) {
    if (snap.states.isEmpty()) {
        EmptyHint("还没有借款", "点右下角「+」记第一笔")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(snap.states.sortedByDescending { it.debt.startSec }) { st ->
            val creditor = data.creditors.firstOrNull { it.id == st.debt.creditorId }?.name ?: "债主"
            val ratio = if (st.debt.principal0.signum() > 0)
                (st.paidPrincipal.toFloat() / st.debt.principal0.toFloat()).coerceIn(0f, 1f) else 0f
            Panel(Modifier.clickable { onOpen(st.debt.id) }) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(creditor, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(8.dp))
                        Text(rateStr(st.debt.monthlyRate), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.weight(1f))
                        if (st.settled) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                            Text(" 已结清", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        } else {
                            Text(dateStr(st.debt.startSec), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("¥" + money(st.outstanding), fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Spacer(Modifier.width(6.dp))
                        Text("欠", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f), modifier = Modifier.padding(bottom = 4.dp))
                        Spacer(Modifier.weight(1f))
                        Text("借 ¥" + money(st.debt.principal0), style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), fontFamily = FontFamily.Monospace)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        SmallStat("已还本", "¥" + money(st.paidPrincipal), Modifier.weight(1f))
                        SmallStat("已付息", "¥" + money(st.paidInterest), Modifier.weight(1f))
                        SmallStat("欠息", "¥" + money(st.interest), Modifier.weight(1f), highlight = true)
                    }
                    if (st.debt.note.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(st.debt.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

// ---------------- 还款列表 ----------------

@Composable
fun PaymentsScreen(data: LedgerData, snap: Snapshot, onDelete: (Long) -> Unit) {
    if (data.payments.isEmpty()) {
        EmptyHint("还没有还款记录", "记一笔还款，会自动按从老到新分摊")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(data.payments.sortedByDescending { it.paySec }) { p ->
            val allocs = snap.allocations.filter { it.paymentId == p.id }
            Panel {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(dateStr(p.paySec), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                        Spacer(Modifier.weight(1f))
                        Text("− ¥" + money(p.amount), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.height(10.dp))
                    allocs.forEach { a ->
                        if (a.debtId == -1L) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                Text("多还挂账", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.weight(1f))
                                Text("¥" + money(a.spillOver), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            val debt = data.debts.firstOrNull { it.id == a.debtId }
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                Text("${dateShort(debt?.startSec ?: 0)} 那笔", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                Spacer(Modifier.weight(1f))
                                Text("本 ¥${money(a.principalPaid)}  息 ¥${money(a.interestPaid)}",
                                    fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                            }
                        }
                    }
                    if (p.note.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(p.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        androidx.compose.material3.TextButton(onClick = { onDelete(p.id) }) {
                            Text("删除这笔还款", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }
    }
}

// ---------------- 统计 ----------------

@Composable
fun StatsScreen(data: LedgerData, snap: Snapshot, nowSec: Long) {
    val firstStart = data.debts.minOfOrNull { it.startSec } ?: nowSec
    val daily = remember(data, nowSec / 3600) {
        val span = (nowSec - firstStart).coerceAtLeast(3600)
        val points = 60
        val step = (span / points).coerceAtLeast(3600)
        (0..points).map { i ->
            val t = firstStart + step * i
            Engine.snapshot(data.debts, data.payments, t).total
        }
    }
    val months = remember(data) { last12Months() }
    val monthly = remember(data, months) {
        months.map { (start, end) ->
            data.payments.filter { it.paySec in start until end }.fold(BigDecimal.ZERO) { a, b -> a + b.amount }
        }
    }
    val paidPrincipalTotal = snap.states.fold(BigDecimal.ZERO) { a, b -> a + b.paidPrincipal }
    val paidInterestTotal = snap.states.fold(BigDecimal.ZERO) { a, b -> a + b.paidInterest }
    val borrowTotal = data.debts.fold(BigDecimal.ZERO) { a, b -> a + b.principal0 }

    var monthlyText by remember { mutableStateOf("1000") }
    val monthlyPay = monthlyText.toBigDecimalOrNull()
    val plan = remember(snap.states, monthlyText) {
        if (monthlyPay != null && monthlyPay.signum() > 0 && snap.states.isNotEmpty()) Engine.payoffPlan(snap.states, monthlyPay) else null
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Panel {
                Column {
                Row(Modifier.fillMaxWidth()) {
                    SmallStat("累计借入", "¥" + money(borrowTotal), Modifier.weight(1f))
                    SmallStat("累计还款", "¥" + money(snap.totalPaid - snap.credit), Modifier.weight(1f))
                    SmallStat("累计利息", "¥" + money(snap.accruedInterest), Modifier.weight(1f), highlight = true)
                }
                Spacer(Modifier.height(6.dp))
                Text("${data.debts.size} 笔借款 · ${data.payments.size} 次还款 · 利息含未付部分",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
                }
            }
        }
        item { SectionTitle("还清模拟器") }
        item {
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("如果从现在起每个月固定还这么多，按现在的利率，多久能还清？",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = monthlyText,
                            onValueChange = { v -> monthlyText = v.filter { it.isDigit() || it == '.' } },
                            label = { Text("每月还款（元）") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("500", "1000", "2000", "5000").forEach { v ->
                            AssistChip(onClick = { monthlyText = v }, label = { Text("¥$v", style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    when {
                        plan == null -> Text("输入月供看看要还多久", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        plan.neverClears -> Text("按这个月供永远还不清 —— 还不够每月的利息。",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                        else -> {
                            val years = plan.months / 12
                            val rest = plan.months % 12
                            val dur = if (years > 0) "约 $years 年 $rest 个月（${plan.months} 个月）" else "${plan.months} 个月"
                            Text("预计 $dur 还清", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary)
                            Text("累计再还 ¥${money(plan.totalPaid)}，其中利息 ¥${money(plan.interestPaid)}",
                                style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("欠款走势", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f))
                Text("从第一笔到今天", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f))
            }
        }
        item { Panel { Column { SparkLine(daily) } } }

        item { SectionTitle("已还的钱去哪了") }
        item {
            Panel {
                Donut(
                    parts = listOf("本金" to paidPrincipalTotal, "利息" to paidInterestTotal),
                    colors = ChartColors,
                )
            }
        }

        item { SectionTitle("近 12 个月还款") }
        item {
            Panel {
                Column {
                    BarChart(monthly, months.map { it.third }, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item { SectionTitle("按债主") }
        item {
            val groups = snap.states.groupBy { it.debt.creditorId }
            Panel {
                Donut(
                    parts = groups.map { (cid, list) ->
                        (data.creditors.firstOrNull { it.id == cid }?.name ?: "债主$cid") to
                            list.fold(BigDecimal.ZERO) { a, b -> a + b.outstanding }
                    },
                    colors = ChartColors,
                )
            }
        }
        item {
            Panel {
                Row(Modifier.fillMaxWidth()) {
                    SmallStat("结清笔数", "${snap.states.count { it.settled }} / ${snap.states.size}", Modifier.weight(1f))
                    SmallStat("在借笔数", "${snap.states.count { !it.settled }}", Modifier.weight(1f))
                    SmallStat("平均月息", data.debts.takeIf { it.isNotEmpty() }?.let {
                        rateStr(it.fold(BigDecimal.ZERO) { a, b -> a + b.monthlyRate }
                            .divide(BigDecimal(it.size), 4, java.math.RoundingMode.HALF_UP))
                    } ?: "—", Modifier.weight(1f))
                }
            }
        }
    }
}

private fun last12Months(): List<Triple<Long, Long, String>> {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
    val out = ArrayList<Triple<Long, Long, String>>(12)
    for (i in 11 downTo 0) {
        val c = cal.clone() as Calendar
        c.add(Calendar.MONTH, -i)
        val start = c.timeInMillis / 1000
        val c2 = c.clone() as Calendar
        c2.add(Calendar.MONTH, 1)
        val end = c2.timeInMillis / 1000
        val label = String.format(Locale.CHINA, "%d月", c.get(Calendar.MONTH) + 1)
        out += Triple(start, end, label)
    }
    return out
}

@Composable
private fun SmallStat(label: String, value: String, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
        Text(value, fontSize = 12.sp, fontFamily = FontFamily.Monospace,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            maxLines = 1)
    }
}

@Composable
private fun EmptyHint(title: String, sub: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
    }
}
