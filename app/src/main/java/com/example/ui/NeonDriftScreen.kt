package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.GameViewModel
import com.example.game.gl.GLTextureView
import com.example.game.model.ControlMode
import com.example.game.model.GameHudState
import com.example.game.model.GamePhase
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.SpaceSurface

@Composable
fun NeonDriftScreen(viewModel: GameViewModel) {
    val hudState by viewModel.hudState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var textureViewRef by remember { mutableStateOf<GLTextureView?>(null) }
    val currentPhase by rememberUpdatedState(hudState.phase)
    var viewportWidthPx by remember { mutableFloatStateOf(1080f) }

    BackHandler(enabled = hudState.phase != GamePhase.MENU) {
        when (hudState.phase) {
            GamePhase.PLAYING -> viewModel.pauseGame()
            GamePhase.PAUSED -> viewModel.resumeGame()
            GamePhase.GAME_OVER -> viewModel.returnToMenu()
            GamePhase.MENU -> Unit
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> textureViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    if (currentPhase == GamePhase.PLAYING) {
                        viewModel.pauseGame()
                    }
                    textureViewRef?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBg)
            .onSizeChanged { size ->
                if (size.width > 0) viewportWidthPx = size.width.toFloat()
            }
    ) {
        // Real-Time 3D OpenGL ES 2.0 TextureView (integrates cleanly with Compose without SurfaceSyncGroup stall)
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                GLTextureView(context).apply {
                    setRenderer(viewModel.renderer)
                    textureViewRef = this
                }
            }
        )

        // Full-Screen Drag Steering Layer when in DRAG mode during PLAYING
        if (hudState.phase == GamePhase.PLAYING && hudState.controlMode == ControlMode.DRAG) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(viewportWidthPx) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            viewModel.steerByDragDelta(dragAmount / viewportWidthPx.coerceAtLeast(1f))
                        }
                    }
            )
        }

        // Active Gameplay HUD
        AnimatedVisibility(
            visible = hudState.phase == GamePhase.PLAYING,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            GameplayHud(
                state = hudState,
                onPause = viewModel::pauseGame,
                onToggleSound = viewModel::toggleSound,
                onJump = viewModel::triggerJump,
                onSteerHold = viewModel::setButtonSteer
            )
        }

        // Main Menu Overlay
        MainMenuOverlay(
            visible = hudState.phase == GamePhase.MENU,
            state = hudState,
            onStartGame = viewModel::startGame,
            onSelectShip = viewModel::selectShipStyle,
            onSelectControlMode = viewModel::setControlMode,
            onToggleSound = viewModel::toggleSound
        )

        // Pause & Game Over Overlays
        PauseAndGameOverOverlay(
            state = hudState,
            onResume = viewModel::resumeGame,
            onPlayAgain = viewModel::startGame,
            onReturnToMenu = viewModel::returnToMenu,
            onToggleSound = viewModel::toggleSound,
            onSelectControlMode = viewModel::setControlMode
        )
    }
}

@Composable
private fun GameplayHud(
    state: GameHudState,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    onJump: () -> Unit,
    onSteerHold: (Int) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Score & Wave Pill
            Surface(
                color = SpaceSurface.copy(alpha = 0.80f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = state.score.toString(),
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = NeonCyan
                        )
                        if (state.combo > 1) {
                            Surface(
                                color = CyberGold.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${stringResource(R.string.combo_prefix)}${state.combo}",
                                    fontFamily = OrbitronFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = CyberGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Diamond,
                                contentDescription = null,
                                tint = CyberGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = state.crystals.toString(),
                                fontFamily = OrbitronFontFamily,
                                fontSize = 12.sp,
                                color = CyberGold
                            )
                        }
                        Text(
                            text = "${stringResource(R.string.wave_label)} ${state.wave}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${state.speedKmh} km/h",
                            fontFamily = OrbitronFontFamily,
                            fontSize = 12.sp,
                            color = NeonMagenta
                        )
                    }
                }
            }

            // Right Side: Status Badges & Action Buttons
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = SpaceSurface.copy(alpha = 0.80f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hud_sound_button")
                        ) {
                            Icon(
                                imageVector = if (state.soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = stringResource(R.string.sound_toggle_desc),
                                tint = if (state.soundEnabled) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        color = SpaceSurface.copy(alpha = 0.80f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                    ) {
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = stringResource(R.string.pause_desc),
                                tint = NeonCyan
                            )
                        }
                    }
                }

                if (state.hasShield) {
                    StatusChip(
                        icon = Icons.Filled.Shield,
                        label = stringResource(R.string.shield_active),
                        color = ShieldEmerald
                    )
                }
                if (state.boostRemainingSec > 0f) {
                    StatusChip(
                        icon = Icons.Filled.Bolt,
                        label = stringResource(R.string.boost_active),
                        color = NeonMagenta
                    )
                }
            }
        }

        // Bottom Controls Bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.controlMode == ControlMode.BUTTONS) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    HoldSteerButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDesc = stringResource(R.string.steer_left_desc),
                        testTag = "steer_left_button",
                        onHoldChange = { held -> onSteerHold(if (held) -1 else 0) }
                    )
                    HoldSteerButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDesc = stringResource(R.string.steer_right_desc),
                        testTag = "steer_right_button",
                        onHoldChange = { held -> onSteerHold(if (held) 1 else 0) }
                    )
                }
            } else {
                Surface(
                    color = SpaceSurface.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hint_drag),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Dedicated Jump Button (always reachable >= 64dp)
            FilledTonalIconButton(
                onClick = onJump,
                modifier = Modifier
                    .size(68.dp)
                    .testTag("jump_button"),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = NeonMagenta.copy(alpha = 0.88f),
                    contentColor = DeepSpaceBg
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = stringResource(R.string.jump_action),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.jump_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun HoldSteerButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    testTag: String,
    onHoldChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .size(68.dp)
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onHoldChange(true)
                    waitForUpOrCancellation()
                    onHoldChange(false)
                }
            },
        shape = CircleShape,
        color = SpaceSurface.copy(alpha = 0.84f),
        border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.65f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = NeonCyan,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun StatusChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color
) {
    Surface(
        color = SpaceSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
