package io.github.gongkddz.debtbook.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gongkddz.debtbook.core.Creditor
import io.github.gongkddz.debtbook.core.Debt
import io.github.gongkddz.debtbook.core.Engine
import io.github.gongkddz.debtbook.core.Payment
import io.github.gongkddz.debtbook.data.Store
import java.math.BigDecimal

private data class Tab(val label: String, val on: ImageVector, val off: ImageVector)

private val tabs = listOf(
    Tab("概览", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    Tab("借款", Icons.Filled.Savings, Icons.Outlined.Savings),
    Tab("还款", Icons.Filled.Payments, Icons.Outlined.Payments),
    Tab("统计", Icons.Filled.BarChart, Icons.Outlined.BarChart),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtBookApp(store: Store) {
    val data by store.data.collectAsStateWithLifecycle()
    val now = rememberNowSec()
    val snap = remember(data, now) { Engine.snapshot(data.debts, data.payments, now) }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showAddDebt by remember { mutableStateOf(false) }
    var showAddPay by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var detailId by remember { mutableStateOf<Long?>(null) }
    var pendingDeletePay by remember { mutableStateOf<Long?>(null) }
    var showBackup by remember { mutableStateOf(false) }

    fun addDebt(creditor: String, amount: BigDecimal, sec: Long, rate: BigDecimal, note: String) {
        store.update { d ->
            val existing = d.creditors.firstOrNull { it.name == creditor }
            val cid = existing?.id ?: d.nextCreditorId()
            val creds = if (existing == null) d.creditors + Creditor(cid, creditor) else d.creditors
            d.copy(
                creditors = creds,
                debts = d.debts + Debt(d.nextDebtId(), cid, amount, rate, sec, note),
            )
        }
    }

    fun addPayment(amount: BigDecimal, sec: Long, note: String) {
        store.update { d -> d.copy(payments = d.payments + Payment(d.nextPaymentId(), amount, sec, note)) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 4.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("债簿", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.width(8.dp))
                    Text(if (snap.total.signum() > 0) "在还" else "无欠款", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 4.dp))
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { showBackup = true }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.Backup, contentDescription = "备份", tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                    }
                }
                Text(dateStr(now) + " · 本地记账，不联网", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f))
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(if (tab == i) t.on else t.off, contentDescription = t.label, modifier = Modifier.size(22.dp)) },
                        label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        ),
                    )
                }
            }
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = { menuOpen = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) { Icon(Icons.Filled.Add, contentDescription = "记一笔") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("记一笔借款") },
                        onClick = { menuOpen = false; showAddDebt = true },
                    )
                    DropdownMenuItem(
                        text = { Text("记一笔还款") },
                        onClick = { menuOpen = false; showAddPay = true },
                    )

                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                0 -> HomeScreen(data, snap, now)
                1 -> DebtsScreen(data, snap) { id -> detailId = id }
                2 -> PaymentsScreen(data, snap) { id -> pendingDeletePay = id }
                else -> StatsScreen(data, snap, now)
            }
        }
    }

    if (showAddDebt) {
        AddDebtSheet(data, onDismiss = { showAddDebt = false }) { c, a, s, r, n ->
            addDebt(c, a, s, r, n); showAddDebt = false
        }
    }
    if (showAddPay) {
        AddPaymentSheet(data, onDismiss = { showAddPay = false }) { a, s, n ->
            addPayment(a, s, n); showAddPay = false
        }
    }

    if (showBackup) {
        BackupSheet(store, onDismiss = { showBackup = false })
    }

    detailId?.let { id ->
        val st = snap.states.firstOrNull { it.debt.id == id }
        if (st != null) {
            DebtDetailSheet(
                st = st,
                creditorName = data.creditors.firstOrNull { it.id == st.debt.creditorId }?.name ?: "债主",
                allocs = snap.allocations.filter { it.debtId == id },
                onDismiss = { detailId = null },
                onDelete = {
                    store.update { d -> d.copy(debts = d.debts.filterNot { it.id == id }) }
                    detailId = null
                },
            )
        }
    }

    pendingDeletePay?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeletePay = null },
            title = { Text("删除这笔还款？") },
            text = { Text("删除后这笔钱会重新按从老到新分摊到各笔借款。") },
            confirmButton = {
                TextButton(onClick = {
                    store.update { d -> d.copy(payments = d.payments.filterNot { it.id == id }) }
                    pendingDeletePay = null
                }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { pendingDeletePay = null }) { Text("取消") } },
        )
    }
}
