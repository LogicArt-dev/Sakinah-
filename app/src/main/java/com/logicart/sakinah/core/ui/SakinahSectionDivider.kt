package com.logicart.sakinah.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.LocalSakinahColors2

/**
 * Tinted arabesque divider line drawn from pattern_arabesque_line.xml.
 */
@Composable
fun SakinahSectionDivider(
    modifier: Modifier = Modifier,
    color: Color? = null,
    height: Dp = 12.dp,
    alpha: Float = 0.55f
) {
    val tokens = LocalSakinahColors2.current
    val resolvedColor = (color ?: tokens.accentPrimary).copy(alpha = alpha)
    Image(
        painter = painterResource(id = R.drawable.pattern_arabesque_line),
        contentDescription = null,
        colorFilter = ColorFilter.tint(resolvedColor),
        contentScale = ContentScale.FillBounds,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    )
}
