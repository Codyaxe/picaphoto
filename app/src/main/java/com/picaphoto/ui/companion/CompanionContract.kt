package com.picaphoto.ui.companion

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

enum class CompanionExpression {
    IDLE,
    LISTENING,
    THINKING,
    HAPPY,
    NOT_FOUND,
    ERROR,
}

interface CompanionSkin {
    @Composable
    fun Render(
        expression: CompanionExpression,
        mouthOpen: Float,
        modifier: Modifier,
    )
}
