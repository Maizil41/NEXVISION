package com.mutiarawrt.cekpakettv.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mutiarawrt.cekpakettv.data.CheckMode
import com.mutiarawrt.cekpakettv.data.HistoryItem
import com.mutiarawrt.cekpakettv.data.TvCheckerClient
import com.mutiarawrt.cekpakettv.data.TvPackageResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class UiState(
    val inputId: String = "",
    val mode: CheckMode = CheckMode.AUTO,
    val isLoading: Boolean = false,
    val loadingMessage: String = "",
    val result: TvPackageResult? = null,
    val error: String? = null,
    val history: List<HistoryItem> = emptyList()
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("cek_paket_tv_prefs", Context.MODE_PRIVATE)
    private val client = TvCheckerClient()

    private val _state = MutableStateFlow(UiState(history = loadHistory()))
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun onInputChange(value: String) {
        _state.update { it.copy(inputId = value.replace("\n", "").trim(), error = null) }
    }

    fun onModeChange(mode: CheckMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun clearInput() {
        _state.update { it.copy(inputId = "", error = null) }
    }

    fun checkPackage(overrideId: String? = null) {
        val targetId = (overrideId ?: _state.value.inputId).trim()
        if (targetId.isEmpty()) {
            _state.update { it.copy(error = "Masukkan ID Pelanggan, SMCID, atau Serial Number terlebih dahulu.") }
            return
        }

        val currentMode = _state.value.mode
        viewModelScope.launch {
            _state.update {
                it.copy(
                    inputId = targetId,
                    isLoading = true,
                    loadingMessage = "Memulai pengecekan...",
                    error = null,
                    result = null
                )
            }

            client.check(targetId, currentMode) { status ->
                _state.update { it.copy(loadingMessage = status) }
            }.onSuccess { res ->
                val updatedHistory = saveToHistory(
                    HistoryItem(
                        id = res.id,
                        provider = res.provider,
                        nama = res.nama,
                        checkedAt = res.checkedAt
                    )
                )
                _state.update {
                    it.copy(
                        isLoading = false,
                        loadingMessage = "",
                        result = res,
                        error = null,
                        history = updatedHistory
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        loadingMessage = "",
                        error = err.message ?: "Gagal mengecek paket"
                    )
                }
            }
        }
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
        _state.update { it.copy(history = emptyList()) }
    }

    private fun loadHistory(): List<HistoryItem> {
        val raw = prefs.getString("history", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<HistoryItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    HistoryItem(
                        id = obj.optString("id"),
                        provider = obj.optString("provider"),
                        nama = obj.optString("nama").ifBlank { null },
                        checkedAt = obj.optLong("checkedAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveToHistory(item: HistoryItem): List<HistoryItem> {
        val current = _state.value.history.filterNot { it.id == item.id && it.provider == item.provider }
        val updated = (listOf(item) + current).take(15)
        val arr = JSONArray()
        updated.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("provider", it.provider)
                    .put("nama", it.nama.orEmpty())
                    .put("checkedAt", it.checkedAt)
            )
        }
        prefs.edit().putString("history", arr.toString()).apply()
        return updated
    }
}
