package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameMode
import com.example.game.TetrisUiState
import com.example.render.HeroShowcase3DCanvas
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.ObsidianBgBottom
import com.example.ui.theme.ObsidianBgTop
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow

@Composable
fun MenuScreen(
    state: TetrisUiState,
    onStartMode: (GameMode) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBgTop, Color(0xFF0A1229), ObsidianBgBottom),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top utility bar with audio & haptics toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToggleIconChip(
                    icon = if (state.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    active = state.soundEnabled,
                    contentDesc = stringResource(if (state.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off),
                    tag = "menu_sound_toggle",
                    onClick = onToggleSound,
                )
                Spacer(modifier = Modifier.width(8.dp))
                ToggleIconChip(
                    icon = Icons.Rounded.Vibration,
                    active = state.hapticsEnabled,
                    contentDesc = stringResource(R.string.label_haptics),
                    tag = "menu_haptics_toggle",
                    onClick = onToggleHaptics,
                )
            }

            // Hero live 3D rotating polycube sculpture
            HeroShowcase3DCanvas(
                yaw = state.camera.yaw,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp),
            )

            // Title & tagline
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 38.sp,
                    letterSpacing = 0.2.sp,
                ),
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = ElectricCyan.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Mode Selection Cards
            ModeCard(
                title = stringResource(R.string.mode_easy_title),
                description = stringResource(R.string.mode_easy_desc),
                bestScore = state.bestScoreEasy,
                icon = Icons.Rounded.GridOn,
                accent = ElectricCyan,
                tag = "btn_mode_easy",
                onClick = { onStartMode(GameMode.EASY_FLAT) },
            )

            Spacer(modifier = Modifier.height(14.dp))

            ModeCard(
                title = stringResource(R.string.mode_3d_title),
                description = stringResource(R.string.mode_3d_desc),
                bestScore = state.bestScore3D,
                icon = Icons.Rounded.ViewInAr,
                accent = VioletGlow,
                featured = true,
                tag = "btn_mode_3d",
                onClick = { onStartMode(GameMode.CLASSIC_3D) },
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Subtle offline spatial gameplay tip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = GlassSurfaceStrong.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.hint_drag_rotate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    description: String,
    bestScore: Int,
    icon: ImageVector,
    accent: Color,
    featured: Boolean = false,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (featured) Color(0xFF151E3C) else GlassPanel,
        border = BorderStroke(
            width = if (featured) 1.5.dp else 1.dp,
            color = if (featured) accent.copy(alpha = 0.72f) else GlassBorder,
        ),
        tonalElevation = if (featured) 10.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = accent.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.size(54.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${stringResource(R.string.label_best)}: ",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                    Text(
                        text = bestScore.toString(),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = AmberGold,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Surface(
                shape = CircleShape,
                color = accent,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF070A14),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleIconChip(
    icon: ImageVector,
    active: Boolean,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) ElectricCyan.copy(alpha = 0.16f) else GlassSurfaceStrong.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (active) ElectricCyan.copy(alpha = 0.55f) else GlassBorder),
        modifier = Modifier
            .size(48.dp)
            .testTag(tag)
            .semantics { contentDescription = contentDesc },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) ElectricCyan else TextMuted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
