package com.example.yaad.ui.yaad

import com.example.yaad.data.ai.NoteKind
import com.example.yaad.data.note.Note

/**
 * All user actions dispatched from the Yaad UI to [YaadViewModel].
 */
sealed interface YaadUiEvent {
    data class PhotoSelected(val uriString: String) : YaadUiEvent
    data object RetryReadPhoto : YaadUiEvent
    data class UpdateKind(val kind: NoteKind) : YaadUiEvent
    data class UpdateTitle(val title: String) : YaadUiEvent
    data class UpdateDate(val date: String) : YaadUiEvent
    data class UpdateAmount(val amount: String) : YaadUiEvent
    data class UpdateTodos(val todos: String) : YaadUiEvent
    data class UpdateText(val text: String) : YaadUiEvent
    data object SaveReview : YaadUiEvent
    data object DiscardReview : YaadUiEvent
    data object DismissTransientState : YaadUiEvent
    data class OpenNoteDetail(val note: Note) : YaadUiEvent
    data object CloseNoteDetail : YaadUiEvent
    data class DeleteNote(val note: Note) : YaadUiEvent
    data class SwitchTab(val tab: YaadTab) : YaadUiEvent
    data class SearchInstead(val query: String) : YaadUiEvent
}
