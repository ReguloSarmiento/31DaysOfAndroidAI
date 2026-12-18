package com.example.yaad.data.ai

import com.example.yaad.data.note.Note

/**
 * Domain data classes and interfaces for Retrieval-Augmented Generation (RAG) and citations.
 */
data class Source(val number: Int, val note: Note, val text: String)

data class Citation(val source: Source, val quote: String)

sealed interface NotesAnswer {
    data class Grounded(val text: String, val citations: List<Citation>, val sourcesCount: Int) : NotesAnswer
    data class NotInNotes(val why: String, val sourcesCount: Int) : NotesAnswer
}
