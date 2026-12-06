@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.example.properbcn.ui.stations

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object UrbanFashion {
    private val weights = intArrayOf(750, 750, 250, 750, 250, 250, 750, 250, 750, 250)
    private val widths = floatArrayOf(65f, 55f, 45f, 65f, 45f, 45f, 65f, 45f, 65f, 45f)

    fun fontFor(index: Int): FontFamily = FontFamily(
        Font(
            resId = com.example.properbcn.R.font.robotoflex_variable,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weights[index]),
                FontVariation.width(widths[index]),
                FontVariation.Setting("slnt", -6f),
                FontVariation.Setting("opsz", 144f),
                FontVariation.Setting("YTUC", 760f),
                FontVariation.Setting("GRAD", 0f)
            )
        )
    )
}

@Composable
fun ExpressiveTitle(
    text: String = "ESTACIONES",
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        val fontSize = (maxWidth.value / 5.2f).coerceIn(64f, 92f).sp
        val styledText = buildAnnotatedString {
            text.forEachIndexed { index, character ->
                withStyle(
                    SpanStyle(
                        fontFamily = UrbanFashion.fontFor(index % 10),
                        fontSize = fontSize,
                        letterSpacing = (-0.4).sp
                    )
                ) {
                    append(character)
                }
            }
        }
        Text(
            text = styledText,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
