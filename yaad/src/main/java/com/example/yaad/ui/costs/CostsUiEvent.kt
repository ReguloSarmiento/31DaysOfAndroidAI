package com.example.yaad.ui.costs

sealed interface CostsUiEvent {
    data class UpdateInrRate(val rate: Double) : CostsUiEvent
    data class UpdateUsers(val users: Int) : CostsUiEvent
    data class UpdateQuestionsPerUser(val questions: Int) : CostsUiEvent
}
