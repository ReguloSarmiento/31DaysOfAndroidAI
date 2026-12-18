package com.example.yaad.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.Embedder
import com.example.yaad.data.ai.NoteIndex
import com.example.yaad.data.ai.Probe
import com.example.yaad.data.ai.YaadIndexApp
import com.example.yaad.data.ai.recallAt5
import com.example.yaad.data.note.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.system.measureTimeMillis

/**
 * ViewModel managing debounced semantic/keyword search and Recall@5 evaluation testing.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(application: Application, initialQuery: String = "") : AndroidViewModel(application) {
    private val index = YaadIndexApp.index
    private val noteDao = YaadIndexApp.notes

    private val queryFlow = MutableStateFlow(initialQuery)
    private val filterFlow = MutableStateFlow(SearchFilter.BOTH)
    private val isSearchingFlow = MutableStateFlow(false)
    private val isIndexingFlow = MutableStateFlow(false)
    private val showTestScreenFlow = MutableStateFlow(false)
    private val probesFlow = MutableStateFlow<List<Probe>>(emptyList())
    private val newProbeQuestionFlow = MutableStateFlow("")
    private val selectedProbeNoteIdFlow = MutableStateFlow<Long?>(null)
    private val recallResultsFlow = MutableStateFlow<RecallResults?>(null)
    private val testRunMsFlow = MutableStateFlow(0L)
    private val notesMapFlow = MutableStateFlow<Map<Long, Note>>(emptyMap())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val notes = noteDao.list()
            notesMapFlow.value = notes.associateBy { it.id }
            val modelFile = Embedder.getModelFile(getApplication())
            if (modelFile.exists()) {
                try {
                    isIndexingFlow.value = true
                    index.catchUp()
                } catch (_: Exception) {
                } finally {
                    isIndexingFlow.value = false
                }
            }
        }
    }

    private val searchHitsFlow = combine(
        queryFlow.debounce(300).distinctUntilChanged(),
        filterFlow,
    ) { query, filter ->
        query to filter
    }.flatMapLatest { (query, filter) ->
        if (query.isBlank()) {
            isSearchingFlow.value = false
            flowOf(emptyList())
        } else {
            isSearchingFlow.value = true
            val results = withContext(Dispatchers.Default) {
                val modelFile = Embedder.getModelFile(getApplication())
                val hits = when (filter) {
                    SearchFilter.WORDS -> index.byWords(query, 20)
                    SearchFilter.MEANING -> if (modelFile.exists()) index.byMeaning(query, 20) else emptyList()
                    SearchFilter.BOTH -> if (modelFile.exists()) index.search(query, 20) else index.byWords(query, 20)
                }
                hits.distinctBy { it.noteId }
            }
            isSearchingFlow.value = false
            flowOf(results)
        }
    }

    val uiState: StateFlow<SearchUiState> = combine(
        queryFlow,
        filterFlow,
        searchHitsFlow,
        notesMapFlow,
        isSearchingFlow,
        isIndexingFlow,
        showTestScreenFlow,
        probesFlow,
        newProbeQuestionFlow,
        selectedProbeNoteIdFlow,
        recallResultsFlow,
        testRunMsFlow,
    ) { args ->
        SearchUiState(
            query = args[0] as String,
            filter = args[1] as SearchFilter,
            hits = args[2] as List<NoteIndex.Hit>,
            notesMap = args[3] as Map<Long, Note>,
            isSearching = args[4] as Boolean,
            isIndexing = args[5] as Boolean,
            showTestScreen = args[6] as Boolean,
            probes = args[7] as List<Probe>,
            newProbeQuestion = args[8] as String,
            selectedProbeNoteId = args[9] as Long?,
            recallResults = args[10] as RecallResults?,
            testRunMs = args[11] as Long,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    fun onEvent(event: SearchUiEvent) {
        when (event) {
            is SearchUiEvent.UpdateQuery -> queryFlow.value = event.query
            is SearchUiEvent.UpdateFilter -> filterFlow.value = event.filter
            is SearchUiEvent.OpenNote -> {}
            SearchUiEvent.ToggleTestScreen -> showTestScreenFlow.update { !it }
            is SearchUiEvent.UpdateNewProbeQuestion -> newProbeQuestionFlow.value = event.question
            is SearchUiEvent.SelectProbeNote -> selectedProbeNoteIdFlow.value = event.noteId
            SearchUiEvent.AddProbe -> addProbe()
            SearchUiEvent.RunTestProbes -> runTestProbes()
        }
    }

    private fun addProbe() {
        val q = newProbeQuestionFlow.value.trim()
        val noteId = selectedProbeNoteIdFlow.value ?: return
        if (q.isEmpty()) return
        probesFlow.update { it + Probe(question = q, noteId = noteId) }
        newProbeQuestionFlow.value = ""
    }

    private fun runTestProbes() {
        val probes = probesFlow.value
        if (probes.isEmpty()) return

        val modelFile = Embedder.getModelFile(getApplication())
        if (!modelFile.exists()) return

        viewModelScope.launch(Dispatchers.Default) {
            var words = 0f
            var meaning = 0f
            var hybrid = 0f

            val timeMs = measureTimeMillis {
                words = recallAt5(probes) { index.byWords(it) }
                meaning = recallAt5(probes) { index.byMeaning(it) }
                hybrid = recallAt5(probes) { index.search(it) }
            }

            val failed = probes.filter { p ->
                index.search(p.question).take(5).none { it.noteId == p.noteId }
            }

            recallResultsFlow.value = RecallResults(
                wordsRecall = words,
                meaningRecall = meaning,
                hybridRecall = hybrid,
                failedProbes = failed,
            )
            testRunMsFlow.value = timeMs
        }
    }

    companion object {
        var initialQueryOverride: String = ""

        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                SearchViewModel(app, initialQueryOverride).also { initialQueryOverride = "" }
            }
        }
    }
}
