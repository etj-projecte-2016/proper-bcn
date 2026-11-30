package com.example.properbcn.ui.home

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation

@OptIn(ExperimentalTextApi::class)
object ProperBcnCounterTypography {
    val minutes = FontFamily(
        Font(
            resId = com.example.properbcn.R.font.robotoflex_variable,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(900),
                FontVariation.width(88f),
                FontVariation.Setting("opsz", 110f)
            )
        )
    )

    val seconds = FontFamily(
        Font(
            resId = com.example.properbcn.R.font.robotoflex_variable,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(500),
                FontVariation.width(62f),
                FontVariation.Setting("opsz", 96f)
            )
        )
    )
}
