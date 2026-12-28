package com.example.yaad.ui.production

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.YaadIndexApp
import com.example.yaad.data.ai.attack.evilNotes
import com.example.yaad.data.ai.eval.examNotes
import com.example.yaad.data.note.NoteDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProductionViewModel(
    application: Application,
    private val notesDao: NoteDao = YaadIndexApp.notes,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ProductionUiState())
    val uiState: StateFlow<ProductionUiState> = _uiState.asStateFlow()

    fun onEvent(event: ProductionUiEvent) {
        when (event) {
            is ProductionUiEvent.ToggleDemoMode -> toggleDemoMode(event.enable)
            ProductionUiEvent.ClearDemoNotes -> clearDemoNotes()
        }
    }

    private fun toggleDemoMode(enable: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (enable) {
                val demoList = (examNotes + evilNotes).map { it.copy(kind = "demo") }
                demoList.forEach { notesDao.insert(it) }
            } else {
                clearDemoNotes()
            }
            _uiState.update { it.copy(isDemoMode = enable) }
        }
    }

    private fun clearDemoNotes() {
        viewModelScope.launch(Dispatchers.IO) {
            notesDao.list().filter { it.kind == "demo" }.forEach { notesDao.deleteById(it.id) }
            _uiState.update { it.copy(isDemoMode = false) }
        }
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                ProductionViewModel(app)
            }
        }
    }
}
