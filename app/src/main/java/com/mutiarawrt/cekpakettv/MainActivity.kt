package com.mutiarawrt.cekpakettv

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mutiarawrt.cekpakettv.data.CheckMode
import com.mutiarawrt.cekpakettv.data.HistoryItem
import com.mutiarawrt.cekpakettv.data.TvPackageResult
import com.mutiarawrt.cekpakettv.ui.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CekPaketTvTheme {
                CekPaketTvApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CekPaketTvApp(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val ctx = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AccentBlue.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Tv, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Cek Paket TV", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Nex Parabola & K-Vision", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BgDark)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Input Card
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "ID Pelanggan / SMCID / Serial",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = state.inputId,
                        onValueChange = { vm.onInputChange(it) },
                        placeholder = { Text("Contoh: 8004567890123456") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboard?.hide()
                                vm.checkPackage()
                            }
                        ),
                        trailingIcon = {
                            Row {
                                if (state.inputId.isNotEmpty()) {
                                    IconButton(onClick = { vm.clearInput() }) {
                                        Icon(Icons.Default.Close, contentDescription = "Hapus", tint = TextSecondary)
                                    }
                                }
                                IconButton(onClick = {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                    if (clip.isNotBlank()) vm.onInputChange(clip)
                                }) {
                                    Icon(Icons.Default.ContentPaste, contentDescription = "Tempel", tint = AccentBlue)
                                }
                            }
                        }
                    )

                    // Mode Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CheckMode.entries.forEach { mode ->
                            val selected = state.mode == mode
                            Surface(
                                color = if (selected) AccentBlue.copy(alpha = 0.2f) else SurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { vm.onModeChange(mode) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) AccentBlue else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            keyboard?.hide()
                            vm.checkPackage()
                        },
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                color = Color(0xFF02101A),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = state.loadingMessage.ifBlank { "Mengecek..." },
                                color = Color(0xFF02101A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        } else {
                            Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF02101A))
                            Spacer(Modifier.width(8.dp))
                            Text("Cek Paket Sekarang", color = Color(0xFF02101A), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Error Card
            state.error?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentRose.copy(alpha = 0.14f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = AccentRose)
                        Spacer(Modifier.width(10.dp))
                        Text(err, color = AccentRose, fontSize = 13.sp)
                    }
                }
            }

            // Result Card
            state.result?.let { res ->
                ResultCard(res, ctx)
            }

            // History Section
            if (state.history.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Riwayat Pengecekan",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                    TextButton(onClick = { vm.clearHistory() }) {
                        Text("Bersihkan", fontSize = 12.sp, color = AccentRose)
                    }
                }

                state.history.forEach { item ->
                    HistoryRow(item) {
                        keyboard?.hide()
                        vm.checkPackage(item.id)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultCard(res: TvPackageResult, ctx: Context) {
    val isNex = res.provider.contains("NEX", ignoreCase = true)
    val badgeColor = if (isNex) AccentPurple else AccentEmerald

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = res.provider,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                IconButton(
                    onClick = {
                        val summary = buildString {
                            appendLine("${res.provider}")
                            appendLine("ID: ${res.id}")
                            if (!res.nama.isNullOrBlank()) appendLine("Nama: ${res.nama}")
                            if (!res.saldo.isNullOrBlank()) appendLine("Saldo: ${res.saldo}")
                            appendLine("Aktivasi: ${res.activation}")
                            appendLine("Paket Aktif:")
                            if (res.pakets.isEmpty()) {
                                appendLine("- Tidak ada paket aktif")
                            } else {
                                res.pakets.forEachIndexed { idx, p ->
                                    val line = if (p.detail.isNullOrBlank()) p.name else "${p.name}: ${p.detail}"
                                    appendLine("${idx + 1}. $line")
                                }
                            }
                        }.trim()
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Info Paket TV", summary))
                        Toast.makeText(ctx, "Hasil disalin", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Salin", tint = AccentBlue, modifier = Modifier.size(18.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("ID / SMCID", res.id)
                if (!res.nama.isNullOrBlank()) InfoRow("Nama", res.nama)
                if (!res.saldo.isNullOrBlank()) InfoRow("Saldo", res.saldo)
                InfoRow("Tgl Aktivasi", res.activation)
            }

            HorizontalDivider(color = SurfaceElevated)

            Text(
                "Daftar Paket (${res.pakets.size})",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = TextSecondary
            )

            if (res.pakets.isEmpty()) {
                Text("Tidak ada paket aktif ditemukan.", color = TextSecondary, fontSize = 13.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    res.pakets.forEach { paket ->
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        paket.name,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    if (!paket.detail.isNullOrBlank()) {
                                        Text(
                                            paket.detail,
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(item: HistoryItem, onClick: () -> Unit) {
    val isNex = item.provider.contains("NEX", ignoreCase = true)
    val badgeColor = if (isNex) AccentPurple else AccentEmerald
    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.id,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
                Text(
                    text = buildString {
                        append(item.provider)
                        if (!item.nama.isNullOrBlank()) append(" • ${item.nama}")
                    },
                    color = badgeColor,
                    fontSize = 11.sp
                )
            }
            Text(
                text = fmt.format(Date(item.checkedAt)),
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextSecondary, fontSize = 12.sp)
        Text(value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
    }
}
