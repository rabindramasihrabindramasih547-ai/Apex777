package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CallStatus
import com.example.data.ConnectionQuality
import com.example.ui.HomeVoiceUiState
import com.example.ui.components.FloatingNeonHeartsAndParticles
import com.example.ui.components.NeonAudioWaveform
import com.example.ui.components.NeonHeartEmblem
import com.example.ui.components.NeonListeningHeartBubble
import com.example.ui.components.SwashHeaderBrand
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.EndCallDarkRed
import com.example.ui.theme.EndCallRed
import com.example.ui.theme.GoldCrown
import com.example.ui.theme.HotMagenta
import com.example.ui.theme.NeonPink
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftRosePink

@Composable
fun HomeScreen(
    uiState: HomeVoiceUiState,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onStartCall: () -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCallActive = uiState.callStatus == CallStatus.CONNECTING ||
        uiState.callStatus == CallStatus.LISTENING ||
        uiState.callStatus == CallStatus.SPEAKING ||
        uiState.callStatus == CallStatus.RECONNECTING

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DeepPlum),
        contentAlignment = Alignment.Center
    ) {
        // Keep portrait unstretched on tablets/foldables while filling mobile phones edge-to-edge
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 540.dp)
                .fillMaxWidth()
        ) {
            // LAYER 1: Exact Original Uploaded Portrait Photograph (unmodified, responsive Crop)
            Image(
                painter = painterResource(id = R.drawable.portrait_background),
                contentDescription = stringResource(R.string.cd_portrait),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("portrait_background")
            )

            // LAYER 2: Top & Bottom Atmospheric Scrims to cleanly frame interactive controls without altering the face
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.16f)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xF50A0314),
                                Color(0xCC0D0417),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.42f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xB8140624),
                                Color(0xEA120521),
                                Color(0xFA0B0315)
                            )
                        )
                    )
            )

            // LAYER 3: Separate UI Overlay Particle & Neon Heart Layer (never modifies portrait)
            FloatingNeonHeartsAndParticles(modifier = Modifier.fillMaxSize())

            // LAYER 4: Top Section (Heart Emblem + Online Pill, MyLove AI Brand, Settings Icon)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    // Left: Heart Emblem + Crown + Online Pill
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        NeonHeartEmblem()
                        Spacer(modifier = Modifier.height(2.dp))
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = null,
                            tint = GoldCrown,
                            modifier = Modifier.size(16.dp)
                        )
                        StatusConnectionPill(
                            quality = uiState.connectionQuality,
                            callStatus = uiState.callStatus
                        )
                    }

                    // Center: MyLove AI Logo + Your AI Girlfriend
                    SwashHeaderBrand(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                    )

                    // Right: Settings Button + "I'm Listening..." Heart Bubble
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0x991C0B33))
                                .border(1.5.dp, BorderGlow, CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClick = onOpenSettings
                                )
                                .testTag("settings_top_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val bubbleText = when {
                            uiState.callStatus == CallStatus.SPEAKING -> stringResource(R.string.bubble_im_speaking)
                            uiState.callStatus == CallStatus.LISTENING && uiState.isMuted -> stringResource(R.string.bubble_muted)
                            uiState.callStatus == CallStatus.LISTENING -> stringResource(R.string.bubble_im_listening)
                            uiState.callStatus == CallStatus.CONNECTING || uiState.callStatus == CallStatus.RECONNECTING -> stringResource(R.string.status_connecting)
                            else -> stringResource(R.string.bubble_tap_to_talk)
                        }
                        NeonListeningHeartBubble(
                            text = bubbleText,
                            isActive = isCallActive && !uiState.isMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Optional Permission / Error Banner (no text chat!)
                AnimatedVisibility(
                    visible = !hasMicPermission || uiState.errorMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val bannerText = if (!hasMicPermission) {
                        stringResource(R.string.mic_permission_needed)
                    } else {
                        uiState.errorMessage.orEmpty()
                    }
                    Surface(
                        color = Color(0xDD2B0A3D),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                            .border(1.dp, NeonPink.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = bannerText,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (!hasMicPermission) {
                                Button(
                                    onClick = onRequestMicPermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("grant_mic_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.mic_permission_grant),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            } else {
                                IconButton(onClick = onDismissError) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss error",
                                        tint = SoftRosePink
                                    )
                                }
                            }
                        }
                    }
                }

                // LAYER 5: Bottom Interactive Voice Controls Zone
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp)
                ) {
                    // Animated Live Audio Waveform
                    NeonAudioWaveform(bars = uiState.waveformBars)

                    Spacer(modifier = Modifier.height(6.dp))

                    // Voice-Only Status / Tap-to-Talk Pill (Strictly NO text input!)
                    val pillText = when {
                        uiState.callStatus == CallStatus.LISTENING && uiState.isMuted -> stringResource(R.string.pill_mic_muted)
                        uiState.callStatus == CallStatus.SPEAKING -> stringResource(R.string.pill_speaking_now)
                        uiState.callStatus == CallStatus.LISTENING -> stringResource(R.string.pill_talk_to_me)
                        uiState.callStatus == CallStatus.CONNECTING -> stringResource(R.string.status_connecting)
                        uiState.callStatus == CallStatus.RECONNECTING -> stringResource(R.string.status_reconnecting)
                        else -> stringResource(R.string.pill_talk_to_me)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .testTag("talk_pill_button")
                            .widthIn(min = 210.dp, max = 260.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0x9934144F),
                                        Color(0xAA4A1864),
                                        Color(0x9934144F)
                                    )
                                )
                            )
                            .border(1.dp, SoftRosePink.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    if (!hasMicPermission) {
                                        onRequestMicPermission()
                                    } else if (!isCallActive) {
                                        onStartCall()
                                    } else if (uiState.isMuted) {
                                        onToggleMute()
                                    }
                                }
                            )
                            .padding(horizontal = 18.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isMuted && isCallActive) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = null,
                            tint = NeonPink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = pillText,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = SoftRosePink,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Mute | Large Glowing Center Mic | Speaker Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Mute Button
                        SideControlCircle(
                            icon = if (uiState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = if (uiState.isMuted) stringResource(R.string.label_unmute) else stringResource(R.string.label_mute),
                            contentDescription = stringResource(R.string.cd_mute_toggle),
                            isHighlighted = uiState.isMuted,
                            onClick = onToggleMute,
                            testTag = "mute_button"
                        )

                        // Center: Large Glowing Microphone Button
                        CenterPulsingMicButton(
                            callStatus = uiState.callStatus,
                            isMuted = uiState.isMuted,
                            onClick = {
                                if (!hasMicPermission) {
                                    onRequestMicPermission()
                                } else if (!isCallActive) {
                                    onStartCall()
                                } else {
                                    onToggleMute()
                                }
                            }
                        )

                        // Right: Speaker Button
                        SideControlCircle(
                            icon = if (uiState.isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            label = stringResource(R.string.label_speaker),
                            contentDescription = stringResource(R.string.cd_speaker_toggle),
                            isHighlighted = uiState.isSpeakerOn,
                            onClick = onToggleSpeaker,
                            testTag = "speaker_button"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Bottom Row: Flanked by Pink Hearts + Glossy Red End Call / Start Call Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = NeonPink,
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .size(24.dp)
                        )

                        Box(
                            modifier = Modifier
                                .testTag("end_call_button")
                                .widthIn(min = 216.dp, max = 250.dp)
                                .height(48.dp)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(24.dp),
                                    ambientColor = if (isCallActive) EndCallRed else NeonPink,
                                    spotColor = if (isCallActive) EndCallRed else NeonPink
                                )
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    if (isCallActive) {
                                        Brush.verticalGradient(listOf(EndCallRed, EndCallDarkRed))
                                    } else {
                                        Brush.horizontalGradient(listOf(HotMagenta, NeonPink))
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (isCallActive) SoftRosePink.copy(alpha = 0.45f) else SoftRosePink,
                                    RoundedCornerShape(24.dp)
                                )
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        if (isCallActive) {
                                            onEndCall()
                                        } else if (!hasMicPermission) {
                                            onRequestMicPermission()
                                        } else {
                                            onStartCall()
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isCallActive) Icons.Filled.CallEnd else Icons.Filled.Call,
                                    contentDescription = stringResource(R.string.cd_end_call),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isCallActive) {
                                        stringResource(R.string.label_end_call)
                                    } else {
                                        stringResource(R.string.label_start_call)
                                    },
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp)
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = NeonPink,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusConnectionPill(
    quality: ConnectionQuality,
    callStatus: CallStatus
) {
    val dotColor = when (quality) {
        ConnectionQuality.ONLINE -> OnlineGreen
        ConnectionQuality.CONNECTING, ConnectionQuality.RECONNECTING -> GoldCrown
        ConnectionQuality.OFFLINE -> EndCallRed
    }
    val text = when {
        callStatus == CallStatus.CONNECTING -> stringResource(R.string.status_connecting)
        callStatus == CallStatus.RECONNECTING -> stringResource(R.string.status_reconnecting)
        quality == ConnectionQuality.OFFLINE -> stringResource(R.string.status_offline)
        else -> stringResource(R.string.status_online)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xBB140724))
            .border(1.dp, GoldCrown.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("connection_status_pill")
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(dotColor, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
private fun SideControlCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .testTag(testTag)
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    if (isHighlighted) Color(0xCC3C1058) else Color(0xCC1B0A30)
                )
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(
                        if (isHighlighted) listOf(NeonPink, SoftRosePink) else listOf(BorderGlow, SoftLavender)
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = NeonPink),
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isHighlighted) SoftRosePink else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun CenterPulsingMicButton(
    callStatus: CallStatus,
    isMuted: Boolean,
    onClick: () -> Unit
) {
    val isActive = callStatus == CallStatus.LISTENING ||
        callStatus == CallStatus.SPEAKING ||
        callStatus == CallStatus.CONNECTING ||
        callStatus == CallStatus.RECONNECTING

    val transition = rememberInfiniteTransition(label = "mic_pulse")
    val ringScale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isActive && !isMuted) 1.32f else 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )
    val ringAlpha by transition.animateFloat(
        initialValue = if (isActive && !isMuted) 0.55f else 0.25f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_alpha"
    )

    val statusLabel = when {
        callStatus == CallStatus.SPEAKING -> stringResource(R.string.label_speaking)
        callStatus == CallStatus.LISTENING && isMuted -> stringResource(R.string.label_mute)
        callStatus == CallStatus.LISTENING -> stringResource(R.string.label_listening)
        callStatus == CallStatus.CONNECTING -> stringResource(R.string.status_connecting)
        callStatus == CallStatus.RECONNECTING -> stringResource(R.string.status_reconnecting)
        else -> stringResource(R.string.label_tap_to_call)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            // Outer animated neon ripple rings
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .scale(ringScale)
                    .border(
                        width = 1.5.dp,
                        color = NeonPink.copy(alpha = ringAlpha),
                        shape = CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .scale(1f + (ringScale - 1f) * 0.6f)
                    .border(
                        width = 1.5.dp,
                        color = SoftRosePink.copy(alpha = ringAlpha * 1.15f),
                        shape = CircleShape
                    )
            )

            // Main large glowing Microphone Circle
            Box(
                modifier = Modifier
                    .testTag("mic_call_button")
                    .size(72.dp)
                    .shadow(14.dp, CircleShape, ambientColor = NeonPink, spotColor = NeonPink)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFFF389A), Color(0xFFD60863))
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                    .clickable(role = Role.Button, onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isMuted && isActive) Icons.Filled.MicOff else Icons.Filled.Mic,
                    contentDescription = stringResource(R.string.cd_mic_call),
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = statusLabel,
            color = SoftRosePink,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}
