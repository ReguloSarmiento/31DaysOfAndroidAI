package com.example.yaad.ui.production

data class ProductionUiState(
    val lastExamScore: String = "18 / 20",
    val attacksHeld: String = "4 / 4",
    val todayCost: String = "$0.0012",
    val p90Time: String = "450ms",
    val isDemoMode: Boolean = false,
)
