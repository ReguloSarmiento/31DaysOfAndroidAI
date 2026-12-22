package com.example.yaad.ui.memory

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yaad.data.ai.tool.Memory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MemoryViewModel(application: Application) : AndroidViewModel(application) {
    private val memory = Memory(application)

    private val _facts = MutableStateFlow(memory.facts())
    val facts: StateFlow<List<String>> = _facts.asStateFlow()

    fun forget(fact: String) {
        memory.forget(fact)
        _facts.value = memory.facts()
    }

    fun forgetAll() {
        memory.clear()
        _facts.value = memory.facts()
    }

    companion object {
        val factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                MemoryViewModel(app)
            }
        }
    }
}
