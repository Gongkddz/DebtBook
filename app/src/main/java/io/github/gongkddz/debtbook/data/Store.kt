package io.github.gongkddz.debtbook.data

import android.content.Context
import io.github.gongkddz.debtbook.core.Creditor
import io.github.gongkddz.debtbook.core.Debt
import io.github.gongkddz.debtbook.core.Payment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.math.BigDecimal

data class LedgerData(
    val creditors: List<Creditor> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val payments: List<Payment> = emptyList(),
) {
    fun nextDebtId(): Long = (debts.maxOfOrNull { it.id } ?: 0L) + 1
    fun nextPaymentId(): Long = (payments.maxOfOrNull { it.id } ?: 0L) + 1
    fun nextCreditorId(): Long = (creditors.maxOfOrNull { it.id } ?: 0L) + 1
}

/** 极简本地存储：一份 JSON，读写都在 filesDir 内，不联网。 */
class Store(ctx: Context) {

    private val file = File(ctx.filesDir, "ledger.json")

    private val _data = MutableStateFlow(load())
    val data: StateFlow<LedgerData> = _data.asStateFlow()

    fun update(f: (LedgerData) -> LedgerData) {
        val next = f(_data.value)
        _data.value = next
        runCatching { save(next) }
    }

    fun exportCsv(): String {
        val d = _data.value
        val sb = StringBuilder()
        sb.append("类型,日期,金额,月利率,债主/备注\n")
        d.debts.sortedBy { it.startSec }.forEach { x ->
            val name = d.creditors.firstOrNull { it.id == x.creditorId }?.name ?: ""
            sb.append("借款,").append(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA).format(java.util.Date(x.startSec * 1000)))
                .append(",").append(x.principal0.toPlainString())
                .append(",").append(x.monthlyRate.multiply(java.math.BigDecimal(100)).toPlainString()).append("%")
                .append(",").append(name).append(" ").append(x.note).append("\n")
        }
        d.payments.sortedBy { it.paySec }.forEach { x ->
            sb.append("还款,").append(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA).format(java.util.Date(x.paySec * 1000)))
                .append(",").append(x.amount.toPlainString()).append(",,").append(x.note).append("\n")
        }
        return sb.toString()
    }

    fun exportJson(): String = toJson(_data.value).toString(2)

    fun importJson(raw: String): Boolean = runCatching {
        val d = fromJson(JSONObject(raw))
        _data.value = d
        save(d)
        true
    }.getOrDefault(false)

    private fun load(): LedgerData = runCatching {
        if (!file.exists()) LedgerData() else fromJson(JSONObject(file.readText()))
    }.getOrElse { LedgerData() }

    private fun save(d: LedgerData) {
        val tmp = File(file.parentFile, "ledger.json.tmp")
        tmp.writeText(toJson(d).toString())
        tmp.renameTo(file)
    }

    private fun toJson(d: LedgerData): JSONObject {
        val creds = JSONArray()
        d.creditors.forEach { c ->
            creds.put(JSONObject().put("id", c.id).put("name", c.name))
        }
        val debts = JSONArray()
        d.debts.forEach { x ->
            debts.put(
                JSONObject()
                    .put("id", x.id)
                    .put("creditorId", x.creditorId)
                    .put("principal0", x.principal0.toPlainString())
                    .put("monthlyRate", x.monthlyRate.toPlainString())
                    .put("startSec", x.startSec)
                    .put("note", x.note)
            )
        }
        val pays = JSONArray()
        d.payments.forEach { x ->
            pays.put(
                JSONObject()
                    .put("id", x.id)
                    .put("amount", x.amount.toPlainString())
                    .put("paySec", x.paySec)
                    .put("note", x.note)
            )
        }
        return JSONObject()
            .put("version", 1)
            .put("creditors", creds)
            .put("debts", debts)
            .put("payments", pays)
    }

    private fun fromJson(o: JSONObject): LedgerData {
        val creds = ArrayList<Creditor>()
        o.optJSONArray("creditors")?.let { arr ->
            for (k in 0 until arr.length()) {
                val c = arr.getJSONObject(k)
                creds += Creditor(c.getLong("id"), c.getString("name"))
            }
        }
        val debts = ArrayList<Debt>()
        o.optJSONArray("debts")?.let { arr ->
            for (k in 0 until arr.length()) {
                val x = arr.getJSONObject(k)
                debts += Debt(
                    id = x.getLong("id"),
                    creditorId = x.optLong("creditorId", 1L),
                    principal0 = BigDecimal(x.getString("principal0")),
                    monthlyRate = BigDecimal(x.optString("monthlyRate", "0.10")),
                    startSec = x.getLong("startSec"),
                    note = x.optString("note", ""),
                )
            }
        }
        val pays = ArrayList<Payment>()
        o.optJSONArray("payments")?.let { arr ->
            for (k in 0 until arr.length()) {
                val x = arr.getJSONObject(k)
                pays += Payment(
                    id = x.getLong("id"),
                    amount = BigDecimal(x.getString("amount")),
                    paySec = x.getLong("paySec"),
                    note = x.optString("note", ""),
                )
            }
        }
        return LedgerData(creds, debts, pays)
    }
}
