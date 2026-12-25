package com.example.yaad.ui.costs

import com.example.yaad.data.ai.cost.CallCost

data class CostsUiState(
    val spentUsd: Double = 0.0,
    val dailyLimitUsd: Double = 0.02,
    val inrRate: Double = 85.0,
    val byFeature: Map<String, Double> = emptyMap(),
    val cacheRate: Double = 0.0,
    val cacheHits: Int = 0,
    val calls: List<CallCost> = emptyList(),
    val users: Int = 1_000,
    val questionsPerUser: Int = 5,
)
