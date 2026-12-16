package io.github.gongkddz.debtbook.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import io.github.gongkddz.debtbook.core.*
import io.github.gongkddz.debtbook.data.LedgerData
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val df = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
private fun parseDate(s: String): Long? = runCatching {
    df.parse(s.trim())?.time?.div(1000)
}.getOrNull()

@Composable
private fun DateChips(text: String, onChange: (String) -> Unit) {
    val now = System.currentTimeMillis() / 1000
    val presets = listOf(
        "今天" to now,
        "昨天" to now - 86_400,
        "3 天前" to now - 3 * 86_400,
        "一周前" to now - 7 * 86_400,
        "一个月前" to now - 30 * 86_400,
    )
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { (label, sec) ->
            FilterChip(
                selected = text == dateStr(sec),
                onClick = { onChange(dateStr(sec)) },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDebtSheet(
    data: LedgerData,
    onDismiss: () -> Unit,
    onSave: (creditor: String, amount: BigDecimal, startSec: Long, rate: BigDecimal, note: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by remember { mutableStateOf("") }
    var creditor by remember { mutableStateOf(data.creditors.firstOrNull()?.name ?: "") }
    var dateText by remember { mutableStateOf(dateStr(System.currentTimeMillis() / 1000)) }
    var ratePct by remember { mutableStateOf("10") }
    var note by remember { mutableStateOf("") }

    val amountV = amount.toBigDecimalOrNull()
    val rateV = ratePct.toBigDecimalOrNull()?.divide(BigDecimal(100))
    val sec = parseDate(dateText)
    val valid = amountV != null && amountV.signum() > 0 && creditor.isNotBlank() && sec != null && rateV != null && rateV.signum() >= 0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f).padding(horizontal = 20.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("记一笔借款", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("每笔独立计息，还款时按从老到新自动分摊", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))

            OutlinedTextField(
                value = amount,
                onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' } },
                label = { Text("借了多少（元）") },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("500", "1000", "2000", "5000").forEach { v ->
                    AssistChip(onClick = { amount = v }, label = { Text("¥$v", style = MaterialTheme.typography.labelSmall) })
                }
            }

            OutlinedTextField(
                value = creditor,
                onValueChange = { creditor = it },
                label = { Text("债主") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (data.creditors.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.creditors.forEach { c ->
                        FilterChip(selected = creditor == c.name, onClick = { creditor = c.name }, label = { Text(c.name, style = MaterialTheme.typography.labelSmall) })
                    }
                }
            }

            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("借款日期") },
                singleLine = true,
                isError = sec == null,
                modifier = Modifier.fillMaxWidth(),
            )
            DateChips(dateText) { dateText = it }

            OutlinedTextField(
                value = ratePct,
                onValueChange = { v -> ratePct = v.filter { it.isDigit() || it == '.' } },
                label = { Text("月利率（%）") },
                supportingText = { Text("默认 10%，按月复利；本笔单独计算") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("备注（可选）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (valid) {
                Panel {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("预览", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text("借 ¥${money(amountV!!)}，30 天后欠 ¥${money(Interest.grow(amountV, rateV!!, Interest.SEC_PER_MONTH))}",
                            style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }

        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onSave(creditor.trim(), amountV!!, sec!!, rateV!!, note.trim()) },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().height(52.dp).navigationBarsPadding(),
        ) { Text("保存", fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPaymentSheet(
    data: LedgerData,
    onDismiss: () -> Unit,
    onSave: (amount: BigDecimal, paySec: Long, note: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(dateStr(System.currentTimeMillis() / 1000)) }
    var note by remember { mutableStateOf("") }

    val amountV = amount.toBigDecimalOrNull()
    val sec = parseDate(dateText)
    val valid = amountV != null && amountV.signum() > 0 && sec != null

    val preview = remember(amount, dateText, data) {
        if (!valid) emptyList() else {
            val temp = Payment(999_999L, amountV!!, sec!!)
            val snap = Engine.snapshot(data.debts, data.payments + temp, sec!!)
            snap.allocations.filter { it.paymentId == 999_999L }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f).padding(horizontal = 20.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("记一笔还款", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("按借款日期从老到新分摊，每笔先还本金再还利息", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))

            OutlinedTextField(
                value = amount,
                onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' } },
                label = { Text("还了多少（元）") },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("100", "500", "1000", "2000").forEach { v ->
                    AssistChip(onClick = { amount = v }, label = { Text("¥$v", style = MaterialTheme.typography.labelSmall) })
                }
            }

            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("还款日期") },
                singleLine = true,
                isError = sec == null,
                modifier = Modifier.fillMaxWidth(),
            )
            DateChips(dateText) { dateText = it }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("备注（可选）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (preview.isNotEmpty()) {
                Panel {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("这笔钱会这样分", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        preview.forEach { a ->
                            if (a.debtId == -1L) {
                                Text("多出来 ¥${money(a.spillOver)} → 挂账余额", style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                            } else {
                                val d = data.debts.firstOrNull { it.id == a.debtId }
                                Text("${dateStr(d?.startSec ?: 0)} 那笔：本 ¥${money(a.principalPaid)} + 息 ¥${money(a.interestPaid)}",
                                    style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }

        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onSave(amountV!!, sec!!, note.trim()) },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().height(52.dp).navigationBarsPadding(),
        ) { Text("保存", fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDetailSheet(
    st: DebtState,
    creditorName: String,
    allocs: List<Allocation>,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(creditorName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${dateStr(st.debt.startSec)} 借入 · ${rateStr(st.debt.monthlyRate)}", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                }
                if (st.settled) Text("已结清", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
            }

            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Metric("当前欠款", "¥" + money(st.outstanding), tone = MaterialTheme.colorScheme.primary)
                        Metric("未还本金", "¥" + money(st.principal))
                        Metric("未付利息", "¥" + money(st.interest))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Metric("原始本金", "¥" + money(st.debt.principal0), sub = "利率 " + rateStr(st.debt.monthlyRate))
                        Metric("已还本金", "¥" + money(st.paidPrincipal))
                        Metric("已付利息", "¥" + money(st.paidInterest))
                    }
                }
            }

            SectionTitle("这笔的还款记录")
            if (allocs.isEmpty()) {
                Text("还没有还款", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            } else {
                Panel {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        allocs.forEach { a ->
                            Row(Modifier.fillMaxWidth()) {
                                Text("#${a.paymentId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Spacer(Modifier.weight(1f))
                                Text("本 ¥${money(a.principalPaid)}  息 ¥${money(a.interestPaid)}",
                                    style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }

            if (st.debt.note.isNotBlank()) {
                Text(st.debt.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }

            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("删除这笔借款", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除这笔借款？") },
            text = { Text("删除后这笔的利息与还款分摊会重新计算，不可撤销。") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("删除") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
        )
    }
}
