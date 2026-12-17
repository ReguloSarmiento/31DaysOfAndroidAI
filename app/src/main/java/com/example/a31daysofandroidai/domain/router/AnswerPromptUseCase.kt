package com.example.a31daysofandroidai.domain.router

import com.example.a31daysofandroidai.data.harness.InferenceEngine
import com.example.a31daysofandroidai.data.router.AiRequest
import com.example.a31daysofandroidai.data.router.Conditions
import com.example.a31daysofandroidai.data.router.Decision
import com.example.a31daysofandroidai.data.router.Event
import com.example.a31daysofandroidai.data.router.RoutingRules
import com.example.a31daysofandroidai.data.router.answer
import kotlinx.coroutines.flow.Flow

/**
 * Use case responsible for executing hybrid routing execution and streaming generation events.
 */
class AnswerPromptUseCase(
    private val rules: RoutingRules = RoutingRules(),
) {
    /**
     * Executes the hybrid routing request.
     *
     * @param req The AI request.
     * @param c Device telemetry conditions.
     * @param device Local inference engine.
     * @param cloud Cloud inference engine.
     * @param onDecision Telemetry callback.
     * @return Flow of [Event].
     */
    operator fun invoke(
        req: AiRequest,
        c: Conditions,
        device: InferenceEngine,
        cloud: InferenceEngine,
        onDecision: (Decision) -> Unit,
    ): Flow<Event> = answer(req, c, rules, device, cloud, onDecision)
}
