package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.*

@Composable
fun AvatarView(
    avatar: AvatarConfig,
    ageYears: Int,
    happiness: Int,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    borderColor: Color = MaterialTheme.colorScheme.outline
) {
    val isElder = ageYears >= 65
    val isChild = ageYears < 11
    val effectiveHairColor = if (isElder) Color(0xFFD1D5DB) else Color(avatar.hairColor.hex)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(avatar.backdropHex))
            .border(1.5.dp, borderColor, CircleShape)
            .semantics { contentDescription = "Character Avatar" }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val skin = Color(avatar.skinTone.hex)
            val skinShade = Color(avatar.skinTone.shadeHex)
            val outfitPrimary = Color(avatar.outfit.primaryHex)
            val outfitAccent = Color(avatar.outfit.accentHex)

            // 1. Shoulders & Outfit
            drawRoundRect(
                color = outfitPrimary,
                topLeft = Offset(w * 0.14f, h * 0.72f),
                size = Size(w * 0.72f, h * 0.35f),
                cornerRadius = CornerRadius(w * 0.25f, w * 0.25f)
            )
            // Collar / Accent V
            val collarPath = Path().apply {
                moveTo(cx - w * 0.13f, h * 0.73f)
                lineTo(cx, h * 0.87f)
                lineTo(cx + w * 0.13f, h * 0.73f)
                close()
            }
            drawPath(collarPath, color = outfitAccent)

            // Neck
            drawRoundRect(
                color = skinShade,
                topLeft = Offset(cx - w * 0.1f, h * 0.61f),
                size = Size(w * 0.2f, h * 0.17f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )

            // Gold chain accessory
            if (avatar.accessory == AccessoryStyle.GOLD_CHAIN) {
                drawArc(
                    color = Color(0xFFFBBF24),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.14f, h * 0.67f),
                    size = Size(w * 0.28f, h * 0.16f),
                    style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
                )
            } else if (avatar.accessory == AccessoryStyle.SCARF) {
                drawRoundRect(
                    color = Color(0xFFDC2626),
                    topLeft = Offset(cx - w * 0.18f, h * 0.69f),
                    size = Size(w * 0.36f, h * 0.10f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
            }

            // Back Hair (for long hair)
            if (avatar.hairStyle == HairStyle.LONG_WAVES || avatar.hairStyle == HairStyle.BOB_CUT) {
                val backHeight = if (avatar.hairStyle == HairStyle.LONG_WAVES) h * 0.56f else h * 0.42f
                drawRoundRect(
                    color = effectiveHairColor,
                    topLeft = Offset(cx - w * 0.29f, h * 0.22f),
                    size = Size(w * 0.58f, backHeight),
                    cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
                )
            }

            // Ears
            drawCircle(skinShade, radius = w * 0.06f, center = Offset(cx - w * 0.23f, h * 0.44f))
            drawCircle(skinShade, radius = w * 0.06f, center = Offset(cx + w * 0.23f, h * 0.44f))
            if (avatar.accessory == AccessoryStyle.EAR_STUDS) {
                drawCircle(Color(0xFFFBBF24), radius = w * 0.02f, center = Offset(cx - w * 0.24f, h * 0.48f))
                drawCircle(Color(0xFFFBBF24), radius = w * 0.02f, center = Offset(cx + w * 0.24f, h * 0.48f))
            }

            // 2. Head Shape
            val headW = when (avatar.faceShape) {
                FaceShape.ROUND -> w * 0.48f
                FaceShape.SQUARE -> w * 0.45f
                else -> w * 0.44f
            }
            val headH = if (isChild) h * 0.43f else h * 0.46f
            val headRadius = when (avatar.faceShape) {
                FaceShape.SQUARE -> CornerRadius(w * 0.12f, w * 0.12f)
                FaceShape.ROUND -> CornerRadius(w * 0.24f, w * 0.24f)
                else -> CornerRadius(w * 0.20f, w * 0.20f)
            }
            drawRoundRect(
                color = skin,
                topLeft = Offset(cx - headW / 2f, h * 0.20f),
                size = Size(headW, headH),
                cornerRadius = headRadius
            )

            // 3. Facial Hair (adults)
            if (!isChild && avatar.facialHair != FacialHair.NONE) {
                when (avatar.facialHair) {
                    FacialHair.FULL_BEARD -> {
                        drawArc(
                            color = effectiveHairColor.copy(alpha = 0.9f),
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(cx - headW * 0.48f, h * 0.43f),
                            size = Size(headW * 0.96f, h * 0.26f)
                        )
                    }
                    FacialHair.GOATEE -> {
                        drawRoundRect(
                            color = effectiveHairColor,
                            topLeft = Offset(cx - w * 0.07f, h * 0.56f),
                            size = Size(w * 0.14f, h * 0.10f),
                            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                        )
                    }
                    FacialHair.MUSTACHE -> {
                        drawRoundRect(
                            color = effectiveHairColor,
                            topLeft = Offset(cx - w * 0.09f, h * 0.50f),
                            size = Size(w * 0.18f, h * 0.035f),
                            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                        )
                    }
                    FacialHair.STUBBLE -> {
                        drawArc(
                            color = effectiveHairColor.copy(alpha = 0.25f),
                            startAngle = 10f,
                            sweepAngle = 160f,
                            useCenter = true,
                            topLeft = Offset(cx - headW * 0.45f, h * 0.45f),
                            size = Size(headW * 0.90f, h * 0.22f)
                        )
                    }
                    FacialHair.NONE -> {}
                }
            }

            // 4. Eyes & Brows
            val eyeY = h * 0.41f
            val eyeOffset = w * 0.095f
            val eyeRadius = when (avatar.eyeStyle) {
                EyeStyle.WIDE -> w * 0.036f
                EyeStyle.SHARP -> w * 0.027f
                else -> w * 0.031f
            }
            val eyeColor = Color(avatar.eyeColor.hex)
            drawCircle(Color.White, radius = eyeRadius * 1.2f, center = Offset(cx - eyeOffset, eyeY))
            drawCircle(Color.White, radius = eyeRadius * 1.2f, center = Offset(cx + eyeOffset, eyeY))
            drawCircle(eyeColor, radius = eyeRadius * 0.85f, center = Offset(cx - eyeOffset, eyeY))
            drawCircle(eyeColor, radius = eyeRadius * 0.85f, center = Offset(cx + eyeOffset, eyeY))
            drawCircle(Color(0xFF111111), radius = eyeRadius * 0.45f, center = Offset(cx - eyeOffset, eyeY))
            drawCircle(Color(0xFF111111), radius = eyeRadius * 0.45f, center = Offset(cx + eyeOffset, eyeY))

            // Eyebrows
            val browY = h * 0.35f
            drawLine(
                color = effectiveHairColor,
                start = Offset(cx - eyeOffset - w * 0.045f, browY),
                end = Offset(cx - eyeOffset + w * 0.045f, browY - (if (avatar.eyeStyle == EyeStyle.SHARP) w * 0.01f else 0f)),
                strokeWidth = w * 0.022f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = effectiveHairColor,
                start = Offset(cx + eyeOffset - w * 0.045f, browY - (if (avatar.eyeStyle == EyeStyle.SHARP) w * 0.01f else 0f)),
                end = Offset(cx + eyeOffset + w * 0.045f, browY),
                strokeWidth = w * 0.022f,
                cap = StrokeCap.Round
            )

            // 5. Expression (mouth reacts to happiness)
            val mouthY = h * 0.54f
            when {
                happiness >= 65 -> {
                    drawArc(
                        color = Color(0xFF4A2525),
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(cx - w * 0.08f, mouthY - h * 0.03f),
                        size = Size(w * 0.16f, h * 0.07f),
                        style = Stroke(width = w * 0.024f, cap = StrokeCap.Round)
                    )
                }
                happiness >= 35 -> {
                    drawLine(
                        color = Color(0xFF4A2525),
                        start = Offset(cx - w * 0.06f, mouthY),
                        end = Offset(cx + w * 0.06f, mouthY),
                        strokeWidth = w * 0.022f,
                        cap = StrokeCap.Round
                    )
                }
                else -> {
                    drawArc(
                        color = Color(0xFF4A2525),
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(cx - w * 0.08f, mouthY),
                        size = Size(w * 0.16f, h * 0.06f),
                        style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
                    )
                }
            }

            // Elder wrinkle accents
            if (isElder) {
                drawLine(
                    color = skinShade,
                    start = Offset(cx - w * 0.08f, h * 0.28f),
                    end = Offset(cx + w * 0.08f, h * 0.28f),
                    strokeWidth = w * 0.012f,
                    cap = StrokeCap.Round
                )
            }

            // 6. Eyewear
            when (avatar.eyewear) {
                Eyewear.ROUND_GLASSES -> {
                    val frameColor = Color(0xFFD1D5DB)
                    drawCircle(frameColor, radius = w * 0.07f, center = Offset(cx - eyeOffset, eyeY), style = Stroke(w * 0.018f))
                    drawCircle(frameColor, radius = w * 0.07f, center = Offset(cx + eyeOffset, eyeY), style = Stroke(w * 0.018f))
                    drawLine(frameColor, Offset(cx - w * 0.025f, eyeY), Offset(cx + w * 0.025f, eyeY), strokeWidth = w * 0.018f)
                }
                Eyewear.RECT_GLASSES -> {
                    val frameColor = Color(0xFF111827)
                    drawRoundRect(frameColor, Offset(cx - eyeOffset - w * 0.07f, eyeY - h * 0.045f), Size(w * 0.14f, h * 0.09f), CornerRadius(w * 0.02f), style = Stroke(w * 0.02f))
                    drawRoundRect(frameColor, Offset(cx + eyeOffset - w * 0.07f, eyeY - h * 0.045f), Size(w * 0.14f, h * 0.09f), CornerRadius(w * 0.02f), style = Stroke(w * 0.02f))
                    drawLine(frameColor, Offset(cx - w * 0.025f, eyeY), Offset(cx + w * 0.025f, eyeY), strokeWidth = w * 0.02f)
                }
                Eyewear.SUNGLASSES -> {
                    val lensColor = Color(0xFF0B0E14)
                    drawRoundRect(lensColor, Offset(cx - eyeOffset - w * 0.075f, eyeY - h * 0.045f), Size(w * 0.15f, h * 0.09f), CornerRadius(w * 0.025f))
                    drawRoundRect(lensColor, Offset(cx + eyeOffset - w * 0.075f, eyeY - h * 0.045f), Size(w * 0.15f, h * 0.09f), CornerRadius(w * 0.025f))
                    drawLine(lensColor, Offset(cx - w * 0.03f, eyeY - h * 0.01f), Offset(cx + w * 0.03f, eyeY - h * 0.01f), strokeWidth = w * 0.024f)
                }
                Eyewear.CYBER_VISOR -> {
                    drawRoundRect(
                        color = Color(0xFF38BDF8).copy(alpha = 0.85f),
                        topLeft = Offset(cx - w * 0.21f, eyeY - h * 0.045f),
                        size = Size(w * 0.42f, h * 0.09f),
                        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                    )
                }
                Eyewear.NONE -> {}
            }

            // 7. Top Hair
            when (avatar.hairStyle) {
                HairStyle.NONE -> {}
                HairStyle.SHORT_CROP -> {
                    drawArc(
                        color = effectiveHairColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - headW * 0.52f, h * 0.15f),
                        size = Size(headW * 1.04f, h * 0.24f)
                    )
                }
                HairStyle.SIDE_PART, HairStyle.SLICK_BACK -> {
                    drawArc(
                        color = effectiveHairColor,
                        startAngle = 175f,
                        sweepAngle = 190f,
                        useCenter = true,
                        topLeft = Offset(cx - headW * 0.55f, h * 0.13f),
                        size = Size(headW * 1.10f, h * 0.27f)
                    )
                }
                HairStyle.CURLY_TOP -> {
                    for (i in -2..2) {
                        drawCircle(
                            color = effectiveHairColor,
                            radius = w * 0.08f,
                            center = Offset(cx + i * w * 0.075f, h * 0.20f + kotlin.math.abs(i) * h * 0.018f)
                        )
                    }
                }
                HairStyle.MOHAWK -> {
                    drawRoundRect(
                        color = effectiveHairColor,
                        topLeft = Offset(cx - w * 0.06f, h * 0.08f),
                        size = Size(w * 0.12f, h * 0.19f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                }
                HairStyle.BUN -> {
                    drawCircle(effectiveHairColor, radius = w * 0.11f, center = Offset(cx, h * 0.13f))
                    drawArc(
                        color = effectiveHairColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - headW * 0.52f, h * 0.16f),
                        size = Size(headW * 1.04f, h * 0.22f)
                    )
                }
                HairStyle.LONG_WAVES, HairStyle.BOB_CUT -> {
                    drawArc(
                        color = effectiveHairColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - headW * 0.57f, h * 0.13f),
                        size = Size(headW * 1.14f, h * 0.28f)
                    )
                }
            }

            // Headband accessory
            if (avatar.accessory == AccessoryStyle.HEADBAND) {
                drawRoundRect(
                    color = Color(0xFF34D399),
                    topLeft = Offset(cx - headW * 0.50f, h * 0.25f),
                    size = Size(headW, h * 0.045f),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
            }
        }
    }
}
