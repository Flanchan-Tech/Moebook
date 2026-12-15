package com.moebook.app.ui

import com.moebook.app.i18n.AppLanguage
import com.moebook.app.i18n.Loc
import com.moebook.app.i18n.tr

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moebook.app.data.Book
import java.io.File

@Composable
fun UserAvatar(
    path: String?,
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(path) {
        path?.takeIf { File(it).exists() }?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.trim().take(1).ifEmpty { tr("读") },
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontSize = (size.value * 0.4f).sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Serif,
            )
        }
    }
}

@Composable
fun TopBar(
    nickname: String,
    avatarPath: String?,
    onOpenDrawer: () -> Unit,
    action: (@Composable () -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Spacer(Modifier.statusBarsPadding())
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenDrawer),
                    contentAlignment = Alignment.Center,
                ) {
                    UserAvatar(path = avatarPath, name = nickname, size = 34.dp)
                }
                Spacer(Modifier.width(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    val englishBrand = Loc.language == AppLanguage.ENGLISH
                    if (!englishBrand) {
                        Text(
                            text = tr("萌书"),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        )
                        Text(
                            text = "-",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(horizontal = 1.dp),
                        )
                    }
                    Text(
                        text = "Moebook",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = if (englishBrand) 16.sp else 14.sp,
                        fontWeight = if (englishBrand) FontWeight.Bold else FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                        modifier = Modifier.padding(bottom = 1.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                action?.invoke()
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = { Text(placeholder, fontSize = 13.sp) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = tr("清空搜索"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
    )
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MoebookColors.glassStrong,
        border = BorderStroke(1.dp, MoebookColors.glassBorder),
        shadowElevation = 10.dp,
    ) {
        Box(Modifier.padding(contentPadding), content = content)
    }
}

private data class CoverPalette(
    val bgTop: Color,
    val bgBottom: Color,
    val ink: Color,
    val accent: Color,
    val style: Int,
)

private val coverPalettes = listOf(
    CoverPalette(Color(0xFF1A2B49), Color(0xFF132039), Color(0xFFF5E8C9), Color(0xFFEED9AE), 0),
    CoverPalette(Color(0xFFEFE2CF), Color(0xFFE4D2B9), Color(0xFF2A251D), Color(0xFFBD4538), 1),
    CoverPalette(Color(0xFF0F1514), Color(0xFF13201C), Color(0xFFEDA768), Color(0xFF2D6C5D), 2),
    CoverPalette(Color(0xFF2E5C4C), Color(0xFF244B3E), Color(0xFFF4E7CC), Color(0xFFC95442), 3),
    CoverPalette(Color(0xFFF1EFE6), Color(0xFFE5E2D6), Color(0xFF1F3D78), Color(0xFF2C4F93), 4),
    CoverPalette(Color(0xFF3F4A3D), Color(0xFF313C31), Color(0xFFEEE3C7), Color(0xFFC7B88D), 5),
    CoverPalette(Color(0xFFF4ECDC), Color(0xFFEADFCB), Color(0xFF2E5E44), Color(0xFFD6B69A), 6),
    CoverPalette(Color(0xFFEEC74B), Color(0xFFE3B93D), Color(0xFF23221D), Color(0xFFC84A38), 7),
    CoverPalette(Color(0xFF25365C), Color(0xFF1B2A49), Color(0xFFF7E8C8), Color(0xFFF3E1BA), 8),
    CoverPalette(Color(0xFFF0D4CD), Color(0xFFE7C4BB), Color(0xFF5C2A29), Color(0xFFFBF3E9), 9),
    CoverPalette(Color(0xFFBD6845), Color(0xFFA95939), Color(0xFFF8ECD8), Color(0xFFF0D4B0), 10),
    CoverPalette(Color(0xFF70583F), Color(0xFF5E4934), Color(0xFFF2E8D4), Color(0xFFE2BD86), 11),
)

@Composable
fun BookCover(book: Book, modifier: Modifier = Modifier) {
    val p = coverPalettes[book.coverSeed.let { if (it < 0) -it else it } % coverPalettes.size]
    val glyph = remember(book.title) { book.title.trim().take(1).ifEmpty { tr("书") } }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp, bottomStart = 4.dp))
            .background(Brush.linearGradient(listOf(p.bgTop, p.bgBottom))),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(Color.Black.copy(alpha = 0.07f), topLeft = Offset(0f, 0f), size = Size(w * 0.055f, h))
            when (p.style) {
                0 -> {
                    drawCircle(p.accent, radius = w * 0.17f, center = Offset(w * 0.72f, h * 0.24f))
                    drawCircle(p.bgBottom, radius = w * 0.13f, center = Offset(w * 0.80f, h * 0.19f))
                    drawCircle(p.ink.copy(alpha = 0.7f), radius = 1.2f, center = Offset(w * 0.24f, h * 0.35f))
                }
                1 -> drawCircle(p.accent.copy(alpha = 0.92f), radius = w * 0.24f, center = Offset(w * 0.74f, h * 0.27f))
                2 -> {
                    drawArc(p.accent.copy(alpha = 0.65f), -160f, 170f, false, topLeft = Offset(-w * 0.28f, h * 0.2f), size = Size(w * 1.5f, h * 0.45f), style = Stroke(width = 1.2f))
                    drawCircle(p.ink.copy(alpha = 0.75f), radius = 2f, center = Offset(w * 0.8f, h * 0.48f))
                }
                3 -> {
                    drawCircle(p.accent, radius = w * 0.19f, center = Offset(w * 0.74f, h * 0.27f))
                    drawArc(p.ink.copy(alpha = 0.35f), -25f, 150f, false, topLeft = Offset(w * 0.2f, h * 0.58f), size = Size(w * 0.95f, h * 0.48f), style = Stroke(width = 1.1f))
                }
                4 -> drawRect(p.accent, topLeft = Offset(w * 0.58f, h * 0.14f), size = Size(w * 0.32f, h * 0.4f))
                5 -> {
                    drawArc(p.ink.copy(alpha = 0.2f), 0f, 180f, false, topLeft = Offset(w * 0.3f, h * 0.55f), size = Size(w * 0.95f, h * 0.85f), style = Stroke(width = 1.3f))
                    drawArc(p.ink.copy(alpha = 0.12f), 0f, 180f, false, topLeft = Offset(w * 0.42f, h * 0.68f), size = Size(w * 0.7f, h * 0.6f), style = Stroke(width = 1.2f))
                }
                6 -> {
                    drawLine(p.accent, Offset(w * 0.76f, h * 0.16f), Offset(w * 0.64f, h * 0.48f), strokeWidth = 1.3f, cap = StrokeCap.Round)
                    drawCircle(p.accent.copy(alpha = 0.85f), radius = w * 0.11f, center = Offset(w * 0.61f, h * 0.4f))
                }
                7 -> {
                    drawLine(p.ink, Offset(w * 0.78f, 0f), Offset(w * 0.58f, h * 0.55f), strokeWidth = w * 0.23f, cap = StrokeCap.Butt)
                    drawCircle(p.accent, radius = w * 0.09f, center = Offset(w * 0.28f, h * 0.25f))
                }
                8 -> {
                    drawCircle(p.accent, radius = w * 0.26f, center = Offset(w * 0.74f, h * 0.25f))
                    drawCircle(Color(0xFFD7A656), radius = w * 0.05f, center = Offset(w * 0.51f, h * 0.52f))
                }
                9 -> {
                    drawCircle(p.accent, radius = w * 0.2f, center = Offset(w * 0.74f, h * 0.25f), style = Stroke(width = 1.4f))
                    drawLine(Color(0xFF4E7354), Offset(w * 0.65f, h * 0.45f), Offset(w * 0.87f, h * 0.65f), strokeWidth = 4f, cap = StrokeCap.Round)
                }
                10 -> {
                    drawCircle(p.ink.copy(alpha = 0.22f), radius = w * 0.42f, center = Offset(w * 0.78f, h * 0.15f))
                    drawCircle(p.accent.copy(alpha = 0.5f), radius = w * 0.29f, center = Offset(w * 0.8f, h * 0.14f))
                }
                else -> {
                    drawLine(p.accent, Offset(w * 0.3f, h * 0.75f), Offset(w * 0.72f, h * 0.35f), strokeWidth = 1f, alpha = 0.4f)
                    drawCircle(p.accent, radius = w * 0.11f, center = Offset(w * 0.27f, h * 0.24f))
                }
            }
        }
        Text(
            text = glyph,
            color = p.ink,
            fontFamily = FontFamily.Serif,
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 30.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 8.dp),
        )
    }
}

@Composable
fun SubPageTopBar(
    title: String,
    onBack: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Spacer(Modifier.statusBarsPadding())
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("返回"))
                }
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) {
                        Text(actionLabel, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.3.sp,
        modifier = modifier.padding(horizontal = 2.dp, vertical = 6.dp),
    )
}

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier, maxLines: Int = 1) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun AppBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(
                Brush.verticalGradient(
                    0f to MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
                    0.42f to MaterialTheme.colorScheme.background,
                    1f to MaterialTheme.colorScheme.background,
                )
            ),
        content = content,
    )
}
