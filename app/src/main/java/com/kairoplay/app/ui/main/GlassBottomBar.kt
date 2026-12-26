package com.kairoplay.app.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kairoplay.app.R
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoClickable

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", KairoIcons.Home),
    SCHEDULE("Jadwal", KairoIcons.Calendar),
    HISTORY("Riwayat", KairoIcons.History),
    SUBSCRIBED("Subscribed", KairoIcons.Subscribed),
    TIMELINE("Profil", KairoIcons.Person),
}

/** Area navigasi datar yang menempel di bawah konten, di atas tombol navigasi sistem. */
val BottomBarHeight = 68.dp

@Composable
fun GlassBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    avatarName: String? = null,
    avatarUrl: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(KairoColors.BgTop)
            .navigationBarsPadding()
            .height(BottomBarHeight)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEach { tab ->
            val active = tab == selected
            val pill by animateColorAsState(
                if (active) Color(0xFF4B4558) else Color.Transparent,
                animationSpec = tween(180),
                label = "navPill",
            )
            val interactionSource = remember { MutableInteractionSource() }
            val pillHorizontalPadding by androidx.compose.animation.core.animateDpAsState(
                targetValue = if (active) 13.dp else 9.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "navPillWidth",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(tab) },
                    )
                    .padding(horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(pill)
                        .indication(interactionSource, rememberRipple(bounded = true))
                        .padding(horizontal = pillHorizontalPadding, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (tab == MainTab.TIMELINE) {
                        if (avatarName != null) {
                            UserAvatar(name = avatarName, avatarUrl = avatarUrl, size = 25.dp)
                        } else {
                            Image(
                                painter = painterResource(R.drawable.kairo_logo),
                                contentDescription = tab.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(25.dp).clip(RoundedCornerShape(50)),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = Color.White,
                            modifier = Modifier.size(25.dp),
                        )
                    }
                }
                if (active) {
                    Text(
                        text = tab.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}
