package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Ultra-slim Branding Banner (~40dp total height, under half an inch):
 * [Round Img 1]  [ ★DVELOPERD:MENTAL SHAHED★CREAT:MENTAL JOKER★ (1 slim line) ]  [Round Img 2]
 * [ (circle)  ]  [ Slim long box w/ thin 1.5dp animated RGB 4-side border    ]  [ (circle)  ]
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RgbMarqueeBrandingBanner(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rgb_border")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rgb_sweep_angle"
    )

    val rgbColors = listOf(
        Color(0xFFFF1744), // Red
        Color(0xFFFFD54F), // Yellow/Gold
        Color(0xFF00E676), // Green
        Color(0xFF00E5FF), // Cyan
        Color(0xFF448AFF), // Blue
        Color(0xFFE040FB), // Magenta
        Color(0xFFFF1744)  // Red wrap
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .height(40.dp)
            .testTag("branding_rgb_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Left Image 1 — circular, spanning exact height of both line + slim box
        Image(
            painter = painterResource(id = R.drawable.img_logo_1),
            contentDescription = "Left circular brand emblem",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .border(1.2.dp, Color(0xFFFFD54F), CircleShape)
        )

        // Center ultra-compact stack
        Column(
            modifier = Modifier
                .weight(1f)
                .height(38.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Single compact developer credit line
            Text(
                text = stringResource(R.string.dev_credit_line),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                ),
                color = Color(0xFFFFD54F),
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        velocity = 36.dp
                    )
            )

            // Slim rectangular box with thin 1.5dp animated multi-color RGB 4-sided border
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(21.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xE60B0203))
                    .drawWithContent {
                        drawContent()
                        rotate(angle) {
                            drawRoundRect(
                                brush = Brush.sweepGradient(rgbColors),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.banner_marquee_text),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            velocity = 48.dp
                        )
                )
            }
        }

        // Right Image 2 — circular, spanning exact height of both line + slim box
        Image(
            painter = painterResource(id = R.drawable.img_logo_2),
            contentDescription = "Right circular brand emblem",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .border(1.2.dp, Color(0xFF00E676), CircleShape)
        )
    }
}
