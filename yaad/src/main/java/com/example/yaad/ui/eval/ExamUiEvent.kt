package com.example.yaad.ui.eval

import com.example.yaad.data.ai.eval.Graded

sealed interface ExamUiEvent {
    data class SwitchTab(val tab: ExamTab) : ExamUiEvent
    data class UpdateLabel(val label: String) : ExamUiEvent
    data object RunExam : ExamUiEvent
    data object StopExam : ExamUiEvent
    data class SelectFailedCase(val graded: Graded?) : ExamUiEvent
    data object DismissDetail : ExamUiEvent
    data object TestJudge : ExamUiEvent
    data class GradeHuman(val index: Int, val passed: Boolean) : ExamUiEvent
}
