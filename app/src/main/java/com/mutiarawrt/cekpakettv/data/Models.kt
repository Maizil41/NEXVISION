package com.mutiarawrt.cekpakettv.data

enum class CheckMode(val label: String) {
    AUTO("Otomatis"),
    NEX("Nex Parabola"),
    KVISION("K-Vision")
}

data class PaketItem(
    val name: String,
    val detail: String? = null
)

data class TvPackageResult(
    val provider: String,
    val id: String,
    val nama: String? = null,
    val saldo: String? = null,
    val activation: String = "-",
    val pakets: List<PaketItem> = emptyList(),
    val checkedAt: Long = System.currentTimeMillis()
)

data class HistoryItem(
    val id: String,
    val provider: String,
    val nama: String? = null,
    val checkedAt: Long = System.currentTimeMillis()
)
