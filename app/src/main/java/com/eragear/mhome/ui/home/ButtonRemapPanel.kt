package com.eragear.mhome.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.eragear.mhome.data.apps.LaunchableApp
import com.eragear.mhome.data.buttons.ButtonMapping
import com.eragear.mhome.data.buttons.ButtonRemapRules
import com.eragear.mhome.data.buttons.RemoteButtonService
import com.eragear.mhome.ui.theme.HomeColors

private sealed interface RemapStep {
    data object List : RemapStep
    data object Capturing : RemapStep
    data class PickApp(val keyCode: Int, val label: String) : RemapStep
}

/**
 * Full-screen panel for remapping physical remote buttons (Netflix, Prime Video, or any button
 * captured directly from the remote) to any installed TV app. Matches [CustomizeRowsPanel].
 */
@Composable
fun ButtonRemapPanel(
    serviceEnabled: Boolean,
    mappings: List<ButtonMapping>,
    apps: List<LaunchableApp>,
    onAssign: (keyCode: Int, label: String, targetPackage: String) -> Unit,
    onRemove: (keyCode: Int) -> Unit,
    onOpenAccessibility: () -> Unit,
    onDismiss: () -> Unit,
) {
    var step by remember { mutableStateOf<RemapStep>(RemapStep.List) }
    val appLabels = remember(apps) { apps.associate { it.packageName to it.label } }
    val byKey = remember(mappings) { mappings.associateBy { it.keyCode } }

    DisposableEffect(Unit) {
        onDispose { RemoteButtonService.cancelCapture() }
    }

    Dialog(
        onDismissRequest = {
            when (step) {
                RemapStep.List -> onDismiss()
                RemapStep.Capturing -> {
                    RemoteButtonService.cancelCapture()
                    step = RemapStep.List
                }
                is RemapStep.PickApp -> step = RemapStep.List
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val first = remember { FocusRequester() }
        Box(Modifier.fillMaxSize().background(HomeColors.Background)) {
            when (val current = step) {
                RemapStep.List -> {
                    Column(Modifier.padding(start = 126.dp, top = 124.dp).width(350.dp)) {
                        Text("Remap remote buttons", fontSize = 26.sp, lineHeight = 32.sp, color = HomeColors.TextPrimary)
                        Text(
                            if (serviceEnabled) {
                                "Accessibility service is enabled.\n\nSelect \"Capture button from remote\" and press Netflix / Prime Video on your remote to detect the key code, or choose a preset on the right."
                            } else {
                                "Home's Accessibility service must be enabled to intercept Netflix / Prime Video before the system opens the default app.\n\nOpen Accessibility Settings on the right or enable via ADB."
                            },
                            modifier = Modifier.padding(top = 14.dp),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = HomeColors.TextSecondary,
                        )
                    }

                    // Show Xiaomi/Google TV presets + any custom captured keycodes.
                    val presetCodes = ButtonRemapRules.Presets.map { it.first }.toSet()
                    val slots = buildList {
                        ButtonRemapRules.Presets.forEach { (code, name) ->
                            val existing = byKey[code]
                            add(Triple(code, existing?.label ?: name, existing?.targetPackage))
                        }
                        mappings.filter { it.keyCode !in presetCodes }.forEach { m ->
                            add(Triple(m.keyCode, m.label, m.targetPackage))
                        }
                    }

                    LazyColumn(
                        Modifier.padding(start = 540.dp).width(360.dp).fillMaxHeight(),
                        contentPadding = PaddingValues(top = 123.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        var focusIndex = 0
                        if (!serviceEnabled) {
                            item(key = "enable_a11y") {
                                val req = if (focusIndex++ == 0) Modifier.focusRequester(first) else Modifier
                                RemapRow(
                                    title = "Open Accessibility Settings",
                                    subtitle = "Enable Home to remap remote buttons",
                                    onClick = onOpenAccessibility,
                                    modifier = req,
                                )
                            }
                        }
                        if (serviceEnabled) {
                            item(key = "capture") {
                                val req = if (focusIndex++ == 0) Modifier.focusRequester(first) else Modifier
                                RemapRow(
                                    title = "+ Capture button from remote",
                                    subtitle = "Press Netflix, Prime Video, or any remote button...",
                                    onClick = {
                                        step = RemapStep.Capturing
                                        RemoteButtonService.startCapture { code ->
                                            step = RemapStep.PickApp(code, ButtonRemapRules.defaultLabel(code))
                                        }
                                    },
                                    modifier = req,
                                )
                            }
                        }
                        itemsIndexed(slots, key = { _, slot -> "slot:${slot.first}" }) { _, (code, label, targetPkg) ->
                            val req = if (focusIndex++ == 0) Modifier.focusRequester(first) else Modifier
                            val sub = if (targetPkg != null) {
                                "Open: ${appLabels[targetPkg] ?: targetPkg}  ·  #$code"
                            } else {
                                "Default  ·  #$code"
                            }
                            RemapRow(
                                title = label,
                                subtitle = sub,
                                onClick = { step = RemapStep.PickApp(code, label) },
                                modifier = req,
                            )
                        }
                    }
                }

                RemapStep.Capturing -> {
                    Column(Modifier.padding(start = 126.dp, top = 124.dp).width(360.dp)) {
                        Text("Waiting for button press...", fontSize = 26.sp, lineHeight = 32.sp, color = HomeColors.TextPrimary)
                        Text(
                            "Press Netflix, Prime Video, or any button you want to remap on your remote.\n\nPress Back to cancel.",
                            modifier = Modifier.padding(top = 14.dp),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = HomeColors.TextSecondary,
                        )
                    }
                    Column(
                        Modifier.padding(start = 540.dp, top = 123.dp).width(320.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PillButton(
                            text = "Cancel capture",
                            onClick = {
                                RemoteButtonService.cancelCapture()
                                step = RemapStep.List
                            },
                            modifier = Modifier.fillMaxWidth().focusRequester(first),
                            height = 52.dp,
                            fontSize = 16f,
                            idle = HomeColors.MenuItem,
                            focusedScale = 1.05f,
                            startPadding = 24.dp,
                        )
                    }
                }

                is RemapStep.PickApp -> {
                    Column(Modifier.padding(start = 126.dp, top = 124.dp).width(350.dp)) {
                        Text("Choose app to open", fontSize = 26.sp, lineHeight = 32.sp, color = HomeColors.TextPrimary)
                        Text(
                            RemoteButtonService.keyDisplayName(current.keyCode),
                            modifier = Modifier.padding(top = 12.dp),
                            fontSize = 15.sp,
                            color = HomeColors.TextPrimary,
                        )
                        Text(
                            "Choose the app that will open when you press this button from anywhere on your TV.",
                            modifier = Modifier.padding(top = 8.dp),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = HomeColors.TextSecondary,
                        )
                    }
                    val currentTarget = byKey[current.keyCode]?.targetPackage
                    LazyColumn(
                        Modifier.padding(start = 540.dp).width(360.dp).fillMaxHeight(),
                        contentPadding = PaddingValues(top = 123.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        var focusIndex = 0
                        if (currentTarget != null) {
                            item(key = "clear") {
                                val req = if (focusIndex++ == 0) Modifier.focusRequester(first) else Modifier
                                RemapRow(
                                    title = "Restore default",
                                    subtitle = "Clear this button mapping",
                                    onClick = {
                                        onRemove(current.keyCode)
                                        step = RemapStep.List
                                    },
                                    modifier = req,
                                )
                            }
                        }
                        itemsIndexed(apps, key = { _, app -> app.packageName }) { _, app ->
                            val req = if (focusIndex++ == 0) Modifier.focusRequester(first) else Modifier
                            RemapRow(
                                title = app.label,
                                subtitle = if (app.packageName == currentTarget) "Selected" else app.packageName,
                                onClick = {
                                    onAssign(current.keyCode, current.label, app.packageName)
                                    step = RemapStep.List
                                },
                                modifier = req,
                            )
                        }
                    }
                }
            }
        }
        LaunchedEffect(step) { runCatching { first.requestFocus() } }
    }
}

@Composable
private fun RemapRow(title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(60.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(30.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = HomeColors.MenuItem,
            contentColor = HomeColors.TextPrimary,
            focusedContainerColor = HomeColors.FocusFill,
            focusedContentColor = HomeColors.OnFocus,
            pressedContainerColor = HomeColors.FocusFill,
            pressedContentColor = HomeColors.OnFocus,
        ),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    subtitle,
                    fontSize = 12.sp,
                    color = LocalContentColor.current.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}