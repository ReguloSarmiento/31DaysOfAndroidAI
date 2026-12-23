package com.example.yaad.ui.eval

import com.example.yaad.data.ai.eval.Graded
import com.example.yaad.data.ai.eval.ReportCard
import org.json.JSONObject

data class ExamUiState(
    val label: String = "baseline",
    val isRunning: Boolean = false,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 20,
    val reportCard: ReportCard? = null,
    val results: List<Graded> = emptyList(),
    val regressionsList: List<Graded> = emptyList(),
    val history: List<JSONObject> = emptyList(),
    val selectedFailedGraded: Graded? = null,
)
