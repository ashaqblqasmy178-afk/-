package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.ControlMode
import com.example.game.model.GameHudState
import com.example.game.model.GamePhase
import com.example.game.model.ShipStyle
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.SpaceSurface

@Composable
fun MainMenuOverlay(
    visible: Boolean,
    state: GameHudState,
    onStartGame: () -> Unit,
    onSelectShip: (ShipStyle) -> Unit,
    onSelectControlMode: (ControlMode) -> Unit,
    onToggleSound: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.96f),
        exit = fadeOut() + scaleOut(targetScale = 0.96f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepSpaceBg.copy(alpha = 0.72f),
                            DeepSpaceBg.copy(alpha = 0.48f),
                            DeepSpaceBg.copy(alpha = 0.88f)
                        )
                    )
                )
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Row: Sound Toggle + Session Best
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.sessionBest > 0) {
                        Surface(
                            color = SpaceSurface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = CyberGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${stringResource(R.string.best_score_label)}: ${state.sessionBest}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyberGold
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Surface(
                        color = SpaceSurface.copy(alpha = 0.85f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sound_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (state.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = stringResource(R.string.sound_toggle_desc),
                                tint = if (state.soundEnabled) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Hero Banner Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = SpaceSurface.copy(alpha = 0.85f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_neon_drift_banner),
                            contentDescription = stringResource(R.string.banner_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            DeepSpaceBg.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.game_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = NeonCyan,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Ship Style Selector
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SpaceSurface.copy(alpha = 0.82f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RocketLaunch,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.ship_select_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ShipStyleChip(
                                label = stringResource(R.string.ship_cyan),
                                accent = NeonCyan,
                                selected = state.shipStyle == ShipStyle.CYAN_FALCON,
                                testTag = "ship_style_cyan",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectShip(ShipStyle.CYAN_FALCON) }
                            )
                            ShipStyleChip(
                                label = stringResource(R.string.ship_crimson),
                                accent = NeonMagenta,
                                selected = state.shipStyle == ShipStyle.CRIMSON_ARROW,
                                testTag = "ship_style_crimson",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectShip(ShipStyle.CRIMSON_ARROW) }
                            )
                            ShipStyleChip(
                                label = stringResource(R.string.ship_gold),
                                accent = CyberGold,
                                selected = state.shipStyle == ShipStyle.GOLD_STAR,
                                testTag = "ship_style_gold",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectShip(ShipStyle.GOLD_STAR) }
                            )
                        }

                        // Control Mode Selector
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gamepad,
                                contentDescription = null,
                                tint = NeonMagenta,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.controls_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ControlModeChip(
                                label = stringResource(R.string.control_drag),
                                icon = Icons.Filled.Swipe,
                                selected = state.controlMode == ControlMode.DRAG,
                                testTag = "control_mode_drag",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectControlMode(ControlMode.DRAG) }
                            )
                            ControlModeChip(
                                label = stringResource(R.string.control_buttons),
                                icon = Icons.Filled.TouchApp,
                                selected = state.controlMode == ControlMode.BUTTONS,
                                testTag = "control_mode_buttons",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectControlMode(ControlMode.BUTTONS) }
                            )
                        }
                    }
                }

                // Launch Play CTA
                Button(
                    onClick = onStartGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("play_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = DeepSpaceBg
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.play_now),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ShipStyleChip(
    label: String,
    accent: Color,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else DeepSpaceBg.copy(alpha = 0.65f),
        border = BorderStroke(1.5.dp, if (selected) accent else Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ControlModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) NeonMagenta.copy(alpha = 0.2f) else DeepSpaceBg.copy(alpha = 0.65f),
        border = BorderStroke(1.5.dp, if (selected) NeonMagenta else Color.White.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) NeonMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) NeonMagenta else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PauseAndGameOverOverlay(
    state: GameHudState,
    onResume: () -> Unit,
    onPlayAgain: () -> Unit,
    onReturnToMenu: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectControlMode: (ControlMode) -> Unit
) {
    val showDialog = state.phase == GamePhase.PAUSED || state.phase == GamePhase.GAME_OVER
    AnimatedVisibility(
        visible = showDialog,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepSpaceBg.copy(alpha = 0.78f))
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = SpaceSurface),
                border = BorderStroke(
                    1.5.dp,
                    if (state.phase == GamePhase.GAME_OVER) DangerCoral else NeonCyan
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (state.phase == GamePhase.GAME_OVER) {
                            stringResource(R.string.game_over_title)
                        } else {
                            stringResource(R.string.paused_title)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (state.phase == GamePhase.GAME_OVER) DangerCoral else NeonCyan,
                        textAlign = TextAlign.Center
                    )

                    // Stats Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBadge(
                            title = stringResource(R.string.score_label),
                            value = state.score.toString(),
                            accent = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadge(
                            title = stringResource(R.string.crystals_label),
                            value = state.crystals.toString(),
                            accent = CyberGold,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadge(
                            title = stringResource(R.string.wave_label),
                            value = state.wave.toString(),
                            accent = ShieldEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (state.phase == GamePhase.GAME_OVER && state.sessionBest > 0) {
                        Text(
                            text = "${stringResource(R.string.best_score_label)}: ${state.sessionBest}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CyberGold
                        )
                    }

                    if (state.phase == GamePhase.PAUSED) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ControlModeChip(
                                label = stringResource(R.string.control_drag),
                                icon = Icons.Filled.Swipe,
                                selected = state.controlMode == ControlMode.DRAG,
                                testTag = "pause_control_drag",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectControlMode(ControlMode.DRAG) }
                            )
                            ControlModeChip(
                                label = stringResource(R.string.control_buttons),
                                icon = Icons.Filled.TouchApp,
                                selected = state.controlMode == ControlMode.BUTTONS,
                                testTag = "pause_control_buttons",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectControlMode(ControlMode.BUTTONS) }
                            )
                        }

                        OutlinedButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_sound_toggle"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (state.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${stringResource(R.string.sound_title)}: " +
                                    if (state.soundEnabled) stringResource(R.string.sound_on)
                                    else stringResource(R.string.sound_off)
                            )
                        }

                        Button(
                            onClick = onResume,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("resume_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = DeepSpaceBg
                            )
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.resume_game),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    } else {
                        Button(
                            onClick = onPlayAgain,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("play_again_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = DeepSpaceBg
                            )
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.play_again),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onReturnToMenu,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("menu_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.main_menu),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = DeepSpaceBg.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = accent
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
