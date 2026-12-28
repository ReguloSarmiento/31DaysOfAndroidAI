# AGENTS.md

## Build and test
- Build: `./gradlew assembleDebug`
- Unit tests: `./gradlew testDebugUnitTest` (no network, no model needed)

## Rules
- Every AI call goes through AiToolkit or observed(). Never call generateContent directly.
- Never log prompts, answers, notes or exception messages. Log counts and labels only.
- Every change to the user's data goes through ApprovalGate.
- Facts on screen (amounts, dates) come from Room, never from model output.
- Debug screens (Exam, Attack lab, Costs, AI health, Production) are for debug builds only.
