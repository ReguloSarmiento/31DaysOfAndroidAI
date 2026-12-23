package com.example.yaad.ui.eval

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.Embedder
import com.example.yaad.data.ai.eval.ExamHistory
import com.example.yaad.data.ai.eval.Graded
import com.example.yaad.data.ai.eval.ReportCard
import com.example.yaad.data.ai.eval.TwoGrades
import com.example.yaad.data.ai.eval.agreement
import com.example.yaad.data.ai.eval.geminiJudge
import com.example.yaad.data.ai.eval.judgeExam
import com.example.yaad.data.ai.eval.regressions
import com.example.yaad.data.ai.eval.reportCard
import com.example.yaad.data.ai.eval.takeExam
import com.example.yaad.data.ai.eval.testTheJudge
import com.example.yaad.data.ai.eval.ExamNotebook
import com.example.yaad.data.ai.askNotes
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

class ExamViewModel(application: Application) : AndroidViewModel(application) {
    private val historyFile = File(application.filesDir, "exam-history.jsonl")
    private val examHistory = ExamHistory(historyFile)

    private val _uiState = MutableStateFlow(ExamUiState(history = examHistory.loadHistory()))
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    private var examJob: Job? = null

    fun onEvent(event: ExamUiEvent) {
        when (event) {
            is ExamUiEvent.SwitchTab -> _uiState.update { it.copy(activeTab = event.tab) }
            is ExamUiEvent.UpdateLabel -> _uiState.update { it.copy(label = event.label) }
            ExamUiEvent.RunExam -> startExam()
            ExamUiEvent.StopExam -> stopExam()
            is ExamUiEvent.SelectFailedCase -> _uiState.update { it.copy(selectedFailedGraded = event.graded) }
            ExamUiEvent.DismissDetail -> _uiState.update { it.copy(selectedFailedGraded = null) }
            ExamUiEvent.TestJudge -> testJudgeSuite()
            is ExamUiEvent.GradeHuman -> gradeHuman(event.index, event.passed)
        }
    }

    private fun startExam() {
        if (_uiState.value.isRunning) return
        val label = _uiState.value.label.trim().ifBlank { "baseline" }

        _uiState.update {
            it.copy(
                isRunning = true,
                progressCurrent = 0,
                progressTotal = 20,
                reportCard = null,
                results = emptyList(),
                regressionsList = emptyList(),
                humanGrades = emptyMap(),
                agreementResult = null,
                finalJudgedScore = null,
            )
        }

        examJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val app = getApplication<Application>()
                val embedder = Embedder(Embedder.getModelFile(app), app.cacheDir)
                val book = ExamNotebook(embedder).open()

                val lastPassedSet = examHistory.lastPassed()
                val results = takeExam(
                    ask = { askNotes(it, book.index, book.notes) },
                    onProgress = { current, total ->
                        _uiState.update { it.copy(progressCurrent = current, progressTotal = total) }
                    },
                    pauseMs = 1_000,
                )

                val card = reportCard(label, results)
                examHistory.save(card, results)
                val broken = regressions(lastPassedSet, results)

                _uiState.update {
                    it.copy(
                        isRunning = false,
                        reportCard = card,
                        results = results,
                        regressionsList = broken,
                        history = examHistory.loadHistory(),
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isRunning = false) }
            }
        }
    }

    private fun stopExam() {
        examJob?.cancel()
        _uiState.update { it.copy(isRunning = false) }
    }

    private fun testJudgeSuite() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isTestingJudge = true) }
            try {
                val judge = geminiJudge()
                val trapResults = testTheJudge(judge)
                _uiState.update { it.copy(isTestingJudge = false, trapResults = trapResults) }
            } catch (_: Exception) {
                _uiState.update { it.copy(isTestingJudge = false) }
            }
        }
    }

    private fun gradeHuman(index: Int, passed: Boolean) {
        val answeredResults = _uiState.value.results.filter { it.answered }.take(10)
        val newGrades = _uiState.value.humanGrades + (index to passed)
        _uiState.update { it.copy(humanGrades = newGrades) }

        if (newGrades.size >= answeredResults.size) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val judge = geminiJudge()
                    val finalResults = judgeExam(answeredResults, judge)
                    val pairs = answeredResults.mapIndexed { idx, graded ->
                        TwoGrades(
                            question = graded.case.question,
                            mine = newGrades[idx] ?: graded.passed,
                            judge = finalResults[idx].verdict?.passed ?: graded.passed,
                        )
                    }
                    val agr = agreement(pairs)
                    val judgedScore = finalResults.count { it.passed }
                    _uiState.update {
                        it.copy(
                            agreementResult = agr,
                            finalJudgedScore = judgedScore,
                        )
                    }
                } catch (_: Exception) {}
            }
        }
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                ExamViewModel(app)
            }
        }
    }
}
