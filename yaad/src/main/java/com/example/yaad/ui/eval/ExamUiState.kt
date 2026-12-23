package com.example.yaad.ui.eval

import com.example.yaad.data.ai.eval.Agreement
import com.example.yaad.data.ai.eval.Graded
import com.example.yaad.data.ai.eval.ReportCard
import com.example.yaad.data.ai.eval.TrapResult
import org.json.JSONObject

enum class ExamTab { RUNNER, JUDGE }

data class ExamUiState(
    val activeTab: ExamTab = ExamTab.RUNNER,
    val label: String = "baseline",
    val isRunning: Boolean = false,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 20,
    val reportCard: ReportCard? = null,
    val results: List<Graded> = emptyList(),
    val regressionsList: List<Graded> = emptyList(),
    val history: List<JSONObject> = emptyList(),
    val selectedFailedGraded: Graded? = null,
    val isTestingJudge: Boolean = false,
    val trapResults: List<TrapResult> = emptyList(),
    val humanGrades: Map<Int, Boolean> = emptyMap(),
    val agreementResult: Agreement? = null,
    val finalJudgedScore: Int? = null,
)
