package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.Axis
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletGlow

@Composable
fun GameControlDeck(
    onMove: (screenRight: Int, screenForward: Int) -> Unit,
    onRotate: (Axis) -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        shape = RoundedCornerShape(26.dp),
        color = GlassPanel,
        border = BorderStroke(1.dp, GlassBorder),
        tonalElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Camera-relative D-Pad (large ergonomic 50.dp targets)
            CameraRelativeDPad(onMove = onMove)

            Spacer(modifier = Modifier.width(12.dp))

            // Right: 3-axis Rotation cluster + Soft/Hard Drop actions
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RotateAxisButton(
                        label = "↻X",
                        accent = Color(0xFFFF6B9D),
                        contentDesc = stringResource(R.string.cd_rotate_x),
                        tag = "btn_rotate_x",
                        onClick = { onRotate(Axis.X) },
                    )
                    RotateAxisButton(
                        label = "↻Y",
                        accent = ElectricCyan,
                        contentDesc = stringResource(R.string.cd_rotate_y),
                        tag = "btn_rotate_y",
                        onClick = { onRotate(Axis.Y) },
                    )
                    RotateAxisButton(
                        label = "↻Z",
                        accent = VioletGlow,
                        contentDesc = stringResource(R.string.cd_rotate_z),
                        tag = "btn_rotate_z",
                        onClick = { onRotate(Axis.Z) },
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActionPillButton(
                        icon = Icons.Rounded.VerticalAlignBottom,
                        label = stringResource(R.string.action_soft),
                        containerColor = GlassSurfaceStrong,
                        contentColor = TextPrimary,
                        borderColor = GlassBorder,
                        contentDesc = stringResource(R.string.cd_soft_drop),
                        tag = "btn_soft_drop",
                        onClick = onSoftDrop,
                        modifier = Modifier.weight(1f),
                    )
                    ActionPillButton(
                        icon = Icons.Rounded.Bolt,
                        label = stringResource(R.string.action_drop),
                        containerColor = AmberGold,
                        contentColor = Color(0xFF0A0F1E),
                        borderColor = Color(0xFFFFD980),
                        contentDesc = stringResource(R.string.cd_hard_drop),
                        tag = "btn_hard_drop",
                        onClick = onHardDrop,
                        modifier = Modifier.weight(1.15f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraRelativeDPad(
    onMove: (screenRight: Int, screenForward: Int) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DPadKey(
            icon = Icons.Rounded.KeyboardArrowUp,
            contentDesc = stringResource(R.string.cd_move_front),
            tag = "btn_move_front",
            onClick = { onMove(0, 1) },
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DPadKey(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDesc = stringResource(R.string.cd_move_left),
                tag = "btn_move_left",
                onClick = { onMove(-1, 0) },
            )
            // Subtle center anchor dot
            Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.size(8.dp),
                    shape = CircleShape,
                    color = ElectricCyan.copy(alpha = 0.45f),
                ) {}
            }
            DPadKey(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDesc = stringResource(R.string.cd_move_right),
                tag = "btn_move_right",
                onClick = { onMove(1, 0) },
            )
        }
        DPadKey(
            icon = Icons.Rounded.KeyboardArrowDown,
            contentDesc = stringResource(R.string.cd_move_back),
            tag = "btn_move_back",
            onClick = { onMove(0, -1) },
        )
    }
}

@Composable
private fun DPadKey(
    icon: ImageVector,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = GlassSurfaceStrong,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier
            .size(48.dp)
            .testTag(tag)
            .semantics { contentDescription = contentDesc },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun RotateAxisButton(
    label: String,
    accent: Color,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier
            .size(width = 52.dp, height = 50.dp)
            .testTag(tag)
            .semantics { contentDescription = contentDesc },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = accent,
            )
        }
    }
}

@Composable
private fun ActionPillButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(52.dp)
            .testTag(tag)
            .semantics { contentDescription = contentDesc },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}
