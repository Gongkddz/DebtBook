package io.github.gongkddz.debtbook.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.gongkddz.debtbook.data.Store
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSheet(store: Store, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val stamp = SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(Date())

    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(store.exportJson().toByteArray()) }
            }.onSuccess { Toast.makeText(ctx, "已导出", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(ctx, "导出失败：${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(store.exportCsv().toByteArray()) }
            }.onSuccess { Toast.makeText(ctx, "已导出 CSV", Toast.LENGTH_SHORT).show() }
        }
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull()
            val ok = text != null && store.importJson(text)
            Toast.makeText(ctx, if (ok) "导入成功" else "导入失败：文件格式不对", Toast.LENGTH_LONG).show()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("备份与导出", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("数据只存在这台手机里，建议偶尔导出一份 JSON 放到下载目录。",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))

            Button(
                onClick = { exportJson.launch("债簿-$stamp.json") },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("导出 JSON 备份") }

            OutlinedButton(
                onClick = { exportCsv.launch("债簿-$stamp.csv") },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("导出 CSV（给 Excel 看）") }

            OutlinedButton(
                onClick = { importJson.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("从 JSON 恢复（会覆盖现有数据）") }

            Spacer(Modifier.height(24.dp))
        }
    }
}
