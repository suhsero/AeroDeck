package com.aerodeck.platform

import com.aerodeck.domain.DeckAction
import com.aerodeck.domain.summaryLabel
import com.aerodeck.network.ActionExecutionResult

actual class ActionExecutor {
    actual suspend fun execute(
        action: DeckAction,
        allowSystemCommands: Boolean,
    ): ActionExecutionResult =
        ActionExecutionResult(
            success = true,
            message = "Client preview: ${action.summaryLabel()}",
        )

    actual fun close() = Unit
}
