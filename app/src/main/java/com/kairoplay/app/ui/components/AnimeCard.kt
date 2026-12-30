package com.kairoplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.util.formatCompact

/** Kartu grid dibuat mendekati rasio poster pada referensi Wibuku lama. */
const val PosterAspect = 0.737f

@Composable
fun AnimeCard(
    anime: Anime,
    inWatchlist: Boolean,
    hasHistory: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gradientStart: Float = 0.80f,
    locked: Boolean = false,
    progress: Float? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PosterAspect)
                .clip(RoundedCornerShape(9.dp)),
        ) {
            PosterImage(
                url = anime.imageUrl,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        gradientStart.coerceIn(0f, 0.99f) to Color.Transparent,
                        0.88f to KairoColors.BgBottom.copy(alpha = 0.35f),
                        0.95f to KairoColors.BgBottom.copy(alpha = 0.75f),
                        1f to KairoColors.BgBottom,
                    ),
                ),
            )
            if (anime.isNew) {
                NewBadge(Modifier.align(Alignment.TopStart))
            }
            anime.scoreLabel?.let { score ->
                MiniScore(score, Modifier.align(Alignment.TopEnd))
            }
            anime.episodeBadge?.let { label ->
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 5.dp),
                )
            }
            if (locked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 5.dp, bottom = 5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x99000000))
                        .padding(4.dp),
                ) {
                    Icon(
                        imageVector = KairoIcons.Lock,
                        contentDescription = "Episode terkunci",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            if (progress != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                            .background(KairoColors.Progress),
                    )
                }
            }
        }

        anime.popularity?.let { count ->
            Row(
                modifier = Modifier.padding(top = 7.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Visibility,
                    contentDescription = null,
                    tint = Color(0xFF9A9A9A),
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = "${formatCompact(count)} views",
                    color = Color(0xFFBDBDBD),
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 1,
                )
            }
        }

        Text(
            text = buildAnnotatedString {
                val firstWordEnd = anime.title.indexOfFirst { it.isWhitespace() }
                    .let { if (it == -1) anime.title.length else it }
                withStyle(SpanStyle(fontWeight = FontWeight(500))) {
                    append(anime.title.substring(0, firstWordEnd))
                }
                append(anime.title.substring(firstWordEnd))
            },
            color = Color(0xFFF5F5F5),
            fontSize = 14.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun NewBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(bottomEnd = 10.dp))
            .background(Color(0xFF2196F3))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(
            text = "New",
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun MiniScore(score: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(bottomStart = 10.dp))
            .background(Color(0xB8000000))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = KairoIcons.Star,
            contentDescription = null,
            tint = Color(0xFFFFC107),
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = score,
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 15.sp,
        )
    }
}


/** Tag kecil khusus layar riwayat; tidak dipakai pada kartu katalog anime. */
@Composable
fun GlassTag(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x99000000))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}
