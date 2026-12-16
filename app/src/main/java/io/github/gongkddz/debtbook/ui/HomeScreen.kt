package io.github.gongkddz.debtbook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gongkddz.debtbook.core.Engine
import io.github.gongkddz.debtbook.core.Interest
import io.github.gongkddz.debtbook.core.Money
import io.github.gongkddz.debtbook.core.Snapshot
import io.github.gongkddz.debtbook.data.LedgerData
import java.math.BigDecimal
import java.util.Locale

@Composable
fun HomeScreen(data: LedgerData, snap: Snapshot, nowSec: Long) {
    val todayStart = remember { todayStartSec() }
    val startSnap = remember(data) { Engine.snapshot(data.debts, data.payments, todayStart) }
    val todayDelta = snap.total - startSnap.total
    val perSec = remember(snap) { Interest.perSecond(snap.total, BigDecimal("0.10")) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        // 总欠款
        Panel {
            Column {
                Text("当前总欠款", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Spacer(Modifier.height(6.dp))
                BigNumber(money(snap.total), color = MaterialTheme.colorScheme.onSurface, size = 42)
                Spacer(Modifier.height(6.dp))
                Text(
                    "精确 ¥" + moneyPrecise(snap.total) + "  ·  每秒 +¥" + moneyPrecise(perSec, 6),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Metric("本金", "¥" + money(snap.totalPrincipal))
                    Metric("未付利息", "¥" + money(snap.totalInterest), tone = MaterialTheme.colorScheme.primary)
                    Metric("今日已增", moneySigned(todayDelta), tone = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // 投影
        if (snap.total.signum() > 0) {
        SectionTitle("不还钱的话")
        Panel {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProjCell("明天此刻", Engine.projectStates(snap.states, 86_400L), Modifier.weight(1f))
                ProjCell("一周后", Engine.projectStates(snap.states, 7 * 86_400L), Modifier.weight(1f))
                ProjCell("一月后", Engine.projectStates(snap.states, 30 * 86_400L), Modifier.weight(1f))
                ProjCell("一年后", Engine.projectStates(snap.states, 360 * 86_400L), Modifier.weight(1f))
            }
        }
        }

        // 债主分组
        if (snap.states.isNotEmpty()) {
            SectionTitle("按债主")
            val groups = snap.states.groupBy { it.debt.creditorId }
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    groups.forEach { (cid, list) ->
                        val sum = list.fold(BigDecimal.ZERO) { a, b -> a + b.outstanding }
                        val name = data.creditors.firstOrNull { it.id == cid }?.name ?: "债主$cid"
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(3.dp).height(28.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(2.dp)))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.bodyMedium)
                                Text("${list.size} 笔 · 本金 ¥${money(list.fold(BigDecimal.ZERO) { a, b -> a + b.principal })}",
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                            Text("¥" + money(sum), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 最近还款
        if (data.payments.isNotEmpty()) {
            SectionTitle("最近还款")
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    data.payments.sortedByDescending { it.paySec }.take(3).forEach { p ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(dateStr(p.paySec), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                            Spacer(Modifier.weight(1f))
                            Text("− ¥" + money(p.amount), fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (data.debts.isEmpty()) {
            Panel {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("还没有借款记录", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("点右下角「+」记下第一笔欠款", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                }
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun ProjCell(label: String, value: BigDecimal, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f), maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(String.format(Locale.CHINA, "%,.0f", value), style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, maxLines = 1, fontSize = 13.sp)
    }
}
