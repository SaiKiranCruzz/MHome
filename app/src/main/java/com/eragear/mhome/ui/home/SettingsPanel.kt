package com.eragear.mhome.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.eragear.mhome.ui.theme.HomeColors

private enum class SettingsPage { Main, About }

/**
 * In-app Home Settings dialog opened from the Settings button in [TopNav]: quick toggles for
 * home sections, Customize rows, remote button remapping, Android TV device settings, and About.
 */
@Composable
fun SettingsPanel(
    content: HomeContent,
    appVersion: String,
    onOpenCustomize: () -> Unit,
    onToggleRow: (String, Boolean) -> Unit,
    onToggleAllChannels: (Boolean) -> Unit,
    onToggleYouTubeContinue: (Boolean) -> Unit,
    onToggleYouTubeShortcuts: (Boolean) -> Unit,
    onOpenButtonRemap: () -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var page by remember { mutableStateOf(SettingsPage.Main) }

    MenuDialog(
        onDismiss = {
            if (page == SettingsPage.About) page = SettingsPage.Main else onDismiss()
        },
        focusKey = page,
    ) { first ->
        when (page) {
            SettingsPage.Main -> {
                val visibleChannels = content.channelKeys.count { it !in content.hiddenRows }
                val totalChannels = content.channelKeys.size
                val appsHidden = HomeContent.AppsKey in content.hiddenRows
                val continueHidden = HomeContent.ContinueKey in content.hiddenRows

                Column(Modifier.padding(start = 126.dp, top = 124.dp).width(310.dp)) {
                    Text("Settings", fontSize = 26.sp, lineHeight = 32.sp, color = HomeColors.TextPrimary)
                    Text(
                        "Manage home sections, recommendations, remote buttons, and device settings.",
                        modifier = Modifier.padding(top = 14.dp),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = HomeColors.TextSecondary,
                    )
                }

                LazyColumn(
                    Modifier.padding(start = 490.dp).width(422.dp).fillMaxHeight(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 123.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "customize_rows") {
                        val sub = if (totalChannels == 0) {
                            "Toggle and reorder Home rows"
                        } else {
                            "$visibleChannels of $totalChannels app channels shown"
                        }
                        TogglePill(
                            title = "Customize home rows",
                            subtitle = sub,
                            checked = null,
                            onClick = onOpenCustomize,
                            modifier = Modifier.focusRequester(first).fillMaxWidth().height(60.dp),
                        )
                    }
                    item(key = "toggle_apps") {
                        TogglePill(
                            title = "Your apps row",
                            subtitle = if (appsHidden) "Hidden  ·  OK to show" else "Shown  ·  OK to hide",
                            checked = !appsHidden,
                            dimWhenUnchecked = true,
                            onClick = { onToggleRow(HomeContent.AppsKey, !appsHidden) },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                        )
                    }
                    item(key = "toggle_continue") {
                        TogglePill(
                            title = "Continue watching",
                            subtitle = if (continueHidden) "Hidden  ·  OK to show" else "Shown  ·  OK to hide",
                            checked = !continueHidden,
                            dimWhenUnchecked = true,
                            onClick = { onToggleRow(HomeContent.ContinueKey, !continueHidden) },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                        )
                    }
                    item(key = "toggle_yt_continue") {
                        val on = content.showYouTubeContinue
                        TogglePill(
                            title = "YouTube Continue watching",
                            subtitle = if (on) "Enabled  ·  Local YouTube resume cards" else "Disabled  ·  OK to enable",
                            checked = on,
                            dimWhenUnchecked = true,
                            onClick = { onToggleYouTubeContinue(!on) },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                        )
                    }
                    item(key = "toggle_yt_shortcuts") {
                        val on = content.showYouTubeShortcuts
                        TogglePill(
                            title = "YouTube shortcuts",
                            subtitle = if (on) "Enabled  ·  History & Subscriptions" else "Disabled  ·  OK to enable",
                            checked = on,
                            dimWhenUnchecked = true,
                            onClick = { onToggleYouTubeShortcuts(!on) },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                        )
                    }
                    if (totalChannels > 0) {
                        item(key = "toggle_all_recs") {
                            val allHidden = content.allChannelsHidden
                            TogglePill(
                                title = if (allHidden) "Turn on all recommendations" else "Turn off all recommendations",
                                subtitle = if (allHidden) "All app channels hidden  ·  OK to restore" else "Hide all $visibleChannels visible app channel(s)",
                                checked = null,
                                onClick = { onToggleAllChannels(!allHidden) },
                                modifier = Modifier.fillMaxWidth().height(60.dp),
                            )
                        }
                    }
                    item(key = "remap_buttons") {
                        val count = content.buttonMappings.size
                        TogglePill(
                            title = "Remap remote buttons",
                            subtitle = if (count == 0) "No custom buttons mapped" else "$count button(s) mapped",
                            checked = null,
                            onClick = onOpenButtonRemap,
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                        )
                    }
                    item(key = "device_settings") {
                        TogglePill(
                            title = "Device Settings",
                            subtitle = "Open Android TV system settings",
                            checked = null,
                            onClick = onOpenDeviceSettings,
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                        )
                    }
                    item(key = "about") {
                        TogglePill(
                            title = "About Home",
                            subtitle = "Version $appVersion  ·  ${content.apps.size} TV apps",
                            checked = null,
                            onClick = { page = SettingsPage.About },
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                        )
                    }
                }
            }

            SettingsPage.About -> {
                Column(Modifier.padding(start = 126.dp, top = 124.dp).width(340.dp)) {
                    Text("Home", fontSize = 32.sp, color = HomeColors.TextPrimary)
                    Text(
                        "Version $appVersion",
                        modifier = Modifier.padding(top = 8.dp),
                        fontSize = 15.sp,
                        color = HomeColors.TextSecondary,
                    )
                    Text(
                        "Ad-free English TV home launcher built on standard TvProvider channels, Watch Next, and local YouTube MediaSession history.",
                        modifier = Modifier.padding(top = 16.dp),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = HomeColors.TextSecondary,
                    )
                }
                Column(
                    Modifier.padding(start = 540.dp, top = 123.dp).width(280.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PillButton(
                        text = "Back to Settings",
                        onClick = { page = SettingsPage.Main },
                        modifier = Modifier.fillMaxWidth().focusRequester(first),
                        height = 52.dp,
                        fontSize = 16f,
                        idle = HomeColors.MenuItem,
                        focusedScale = 1.05f,
                        startPadding = 24.dp,
                    )
                }
            }
        }
    }
}
