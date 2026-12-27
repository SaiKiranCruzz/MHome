package com.eragear.mhome.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.eragear.mhome.ui.theme.HomeColors
import com.eragear.mhome.ui.theme.HomeMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What holding OK on a card offers for its row. */
enum class RowMenuAction(val label: String) {
    Move("Move row"),
    Hide("Hide this row"),
    Customize("Customize rows"),
}

/**
 * Full-screen menu opened by holding OK on a card: the row's name on the left, actions on the
 * right, laid out like [AppMenu] (docs/design/design-language.md, "Row menu"). Back closes it.
 */
@Composable
fun RowMenu(row: HomeRow, onAction: (RowMenuAction) -> Unit, onDismiss: () -> Unit) {
    MenuDialog(onDismiss) { first ->
        Column(Modifier.padding(start = 126.dp, top = 124.dp).width(330.dp)) {
            Text("Row", fontSize = 13.sp, color = HomeColors.TextTertiary)
            Text(
                row.title,
                modifier = Modifier.padding(top = 8.dp),
                fontSize = 26.sp,
                lineHeight = 32.sp,
                color = HomeColors.TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (row.items.size == 1) "1 item" else "${row.items.size} items",
                modifier = Modifier.padding(top = 10.dp),
                fontSize = 13.sp,
                color = HomeColors.TextSecondary,
            )
        }
        Column(
            Modifier.padding(start = 556.dp, top = 123.dp).width(268.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RowMenuAction.entries.forEachIndexed { i, action ->
                PillButton(
                    text = action.label,
                    onClick = { onAction(action) },
                    modifier = Modifier.fillMaxWidth().then(if (i == 0) Modifier.focusRequester(first) else Modifier),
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

/**
 * Every section and row the user can show, hide or move, in screen order, hidden ones included:
 * OK toggles a row, the arrows beside it swap it with its visible neighbour.
 */
@Composable
fun CustomizeRowsPanel(
    content: HomeContent,
    onToggleRow: (String, Boolean) -> Unit,
    onToggleAllChannels: (Boolean) -> Unit,
    onToggleYouTubeContinue: (Boolean) -> Unit,
    onToggleYouTubeShortcuts: (Boolean) -> Unit,
    onMove: (HomeRow, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val rows = content.contentRows
    val hidden = content.hiddenRows
    val hasChannels = content.channelKeys.isNotEmpty()
    val appsHidden = HomeContent.AppsKey in hidden
    val headerCount = (if (hasChannels) 1 else 0) + 1
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var focusedRow by remember { mutableStateOf<String?>(null) }
    // A moved row keeps focus, so follow it when it leaves the screen.
    LaunchedEffect(rows, focusedRow) {
        val key = focusedRow ?: return@LaunchedEffect
        val index = rows.indexOfFirst { it.key == key }
        if (index < 0) return@LaunchedEffect
        val listIndex = headerCount + index
        withFrameNanos { }
        val info = list.layoutInfo
        val seen = info.visibleItemsInfo.firstOrNull { it.index == listIndex }
        if (seen == null || seen.offset < 0 || seen.offset + seen.size > info.viewportEndOffset) {
            list.animateScrollToItem(listIndex)
        }
    }
    MenuDialog(onDismiss) { first ->
        Column(Modifier.padding(start = 126.dp, top = 124.dp).width(310.dp)) {
            Text("Customize rows", fontSize = 26.sp, lineHeight = 32.sp, color = HomeColors.TextPrimary)
            Text(
                "Toggle sections on or off and reorder rows on the home screen. Changes are saved immediately.",
                modifier = Modifier.padding(top = 14.dp),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = HomeColors.TextSecondary,
            )
            Column(Modifier.padding(top = 26.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                KeyHint("OK", text = "Show or hide row")
                KeyHint("", arrows = true, text = "Reorder row")
                KeyHint("Back", text = "Return")
            }
        }
        LazyColumn(
            state = list,
            modifier = Modifier.padding(start = 490.dp).width(422.dp).fillMaxHeight(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 123.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hasChannels) {
                item(key = "all_channels") {
                    val allHidden = content.allChannelsHidden
                    val visibleCount = content.channelKeys.count { it !in hidden }
                    TogglePill(
                        title = if (allHidden) "Turn on all recommendations" else "Turn off all recommendations",
                        subtitle = if (allHidden) "All app channels hidden  ·  OK to restore" else "Hide all $visibleCount visible app channel(s)",
                        checked = null,
                        onClick = { onToggleAllChannels(!allHidden) },
                        modifier = Modifier.focusRequester(first).width(PillWidth + ArrowSize * 2 + 24.dp).height(60.dp),
                    )
                }
            }
            item(key = "row:${HomeContent.AppsKey}") {
                val req = if (!hasChannels) Modifier.focusRequester(first) else Modifier
                TogglePill(
                    title = "Your apps",
                    subtitle = if (appsHidden) "Hidden  ·  OK to show" else "Shown  ·  OK to hide",
                    checked = !appsHidden,
                    dimWhenUnchecked = true,
                    onClick = { onToggleRow(HomeContent.AppsKey, !appsHidden) },
                    modifier = req.width(PillWidth + ArrowSize * 2 + 24.dp).height(60.dp),
                )
            }
            itemsIndexed(rows, key = { _, row -> row.key }) { _, row ->
                val pillFocus = remember { FocusRequester() }
                val visible = rows.filter { it.key !in hidden }
                val at = visible.indexOfFirst { it.key == row.key }
                RowEntry(
                    row = row,
                    hidden = row.key in hidden,
                    up = content.canMoveRow(row.key, -1),
                    down = content.canMoveRow(row.key, 1),
                    onToggle = { onToggleRow(row.key, row.key !in hidden) },
                    onMove = { delta ->
                        onMove(row, delta)
                        // The last move in a direction disables the arrow under the user's thumb;
                        // hand focus back to the pill instead of letting the system pick any row.
                        val lastMove = if (delta < 0) at == 1 else at == visible.size - 2
                        if (lastMove) requestFocusSoon(scope, pillFocus)
                    },
                    modifier = Modifier
                        .animateItem()
                        .onFocusChanged { if (it.hasFocus) focusedRow = row.key },
                    pill = Modifier.focusRequester(pillFocus),
                )
            }
            item(key = "yt_continue") {
                val on = content.showYouTubeContinue
                TogglePill(
                    title = "YouTube Continue watching",
                    subtitle = if (on) "Shown  ·  OK to turn off" else "Hidden  ·  OK to turn on",
                    checked = on,
                    dimWhenUnchecked = true,
                    onClick = { onToggleYouTubeContinue(!on) },
                    modifier = Modifier.width(PillWidth + ArrowSize * 2 + 24.dp).height(60.dp),
                )
            }
            item(key = "yt_shortcuts") {
                val on = content.showYouTubeShortcuts
                TogglePill(
                    title = "YouTube shortcuts",
                    subtitle = if (on) "Shown  ·  History & Subscriptions" else "Hidden  ·  OK to turn on",
                    checked = on,
                    dimWhenUnchecked = true,
                    onClick = { onToggleYouTubeShortcuts(!on) },
                    modifier = Modifier.width(PillWidth + ArrowSize * 2 + 24.dp).height(60.dp),
                )
            }
        }
    }
}

/** A remote key on a chip, then what it does here. */
@Composable
private fun KeyHint(label: String, text: String, arrows: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(64.dp)
                .height(26.dp)
                .background(HomeColors.Pill, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (arrows) {
                Row {
                    Icon(HomeIcons.ChevronUp, contentDescription = null, modifier = Modifier.size(14.dp), tint = HomeColors.TextPrimary)
                    Icon(HomeIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(14.dp), tint = HomeColors.TextPrimary)
                }
            } else {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = HomeColors.TextPrimary)
            }
        }
        Text(text, modifier = Modifier.padding(start = 14.dp), fontSize = 14.sp, lineHeight = 20.sp, color = HomeColors.TextSecondary)
    }
}

/** One row of the customize panel: its name (OK toggles it), then "up" and "down". */
@Composable
private fun RowEntry(
    row: HomeRow,
    hidden: Boolean,
    up: Boolean,
    down: Boolean,
    onToggle: () -> Unit,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pill: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        TogglePill(
            title = row.title,
            subtitle = "",
            checked = !hidden,
            dimWhenUnchecked = true,
            dynamicToggleSubtitle = true,
            onClick = onToggle,
            modifier = pill.width(PillWidth).height(60.dp),
        )
        Arrow(HomeIcons.ChevronUp, up) { onMove(-1) }
        Arrow(HomeIcons.ChevronDown, down) { onMove(1) }
    }
}

@Composable
internal fun TogglePill(
    title: String,
    subtitle: String,
    checked: Boolean?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dimWhenUnchecked: Boolean = false,
    dynamicToggleSubtitle: Boolean = false,
) {
    PanelButton(
        onClick = onClick,
        cornerRadius = 30.dp,
        modifier = modifier,
    ) { focused, ink ->
        Row(
            Modifier.fillMaxSize().padding(start = 24.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                val shown = if (dimWhenUnchecked && checked == false && !focused) HiddenAlpha else 1f
                BasicText(
                    title,
                    style = LocalTextStyle.current.merge(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium)),
                    color = { ink().copy(alpha = shown) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = if (dynamicToggleSubtitle && checked != null) {
                    when {
                        !checked && focused -> "Hidden  ·  OK to show"
                        !checked -> "Hidden"
                        focused -> "Shown  ·  OK to hide"
                        else -> "Shown"
                    }
                } else {
                    subtitle
                }
                BasicText(
                    sub,
                    style = LocalTextStyle.current.merge(TextStyle(fontSize = 12.sp)),
                    color = { ink().copy(alpha = 0.7f) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (checked != null) {
                Box(
                    Modifier
                        .padding(start = 12.dp)
                        .size(22.dp)
                        .drawBehind {
                            val c = ink()
                            if (checked) drawCircle(c) else drawCircle(c.copy(alpha = 0.6f), style = Stroke(2.dp.toPx()))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (checked) {
                        Icon(
                            HomeIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (focused) HomeColors.FocusFill else HomeColors.Background,
                        )
                    }
                }
            }
        }
    }
}

/** Asks for focus on the next frame, when the node is attached and placed. */
private fun requestFocusSoon(scope: CoroutineScope, requester: FocusRequester) {
    scope.launch {
        withFrameNanos { }
        runCatching { requester.requestFocus() }
    }
}

/** A round arrow. When it has nothing to do (ends of the list, hidden rows) it shows, but takes no focus. */
@Composable
private fun Arrow(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    if (!enabled) {
        Box(
            Modifier
                .size(ArrowSize)
                .drawBehind { drawCircle(HomeColors.MenuItem.copy(alpha = HomeColors.MenuItem.alpha * 0.45f)) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = HomeColors.TextTertiary.copy(alpha = 0.5f))
        }
        return
    }
    PanelButton(
        onClick = onClick,
        cornerRadius = ArrowSize / 2,
        modifier = Modifier.size(ArrowSize),
        focusedScale = 1.08f,
    ) { _, ink ->
        Icon(icon, contentDescription = null, modifier = Modifier.align(Alignment.Center).size(20.dp), tint = ink())
    }
}

/**
 * A button of the full-screen panels that reacts to focus only, like [FocusCard]: no pressed
 * look, so a held key never leaves it lit, and OK clicks only when this same button saw the key go
 * down (tv-material's Surface clicks on the key-up alone, so moving focus while OK is held
 * would click the row you land on). [ink] is read at draw time; [focused] changes only on focus.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PanelButton(
    onClick: () -> Unit,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    focusedScale: Float = 1.04f,
    content: @Composable BoxScope.(focused: Boolean, ink: () -> Color) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val progress = animateFloatAsState(
        if (focused) 1f else 0f,
        tween(HomeMotion.FocusMs, easing = HomeMotion.Ease),
        label = "focus",
    )
    val fill = animateColorAsState(
        if (focused) HomeColors.FocusFill else HomeColors.MenuItem,
        tween(HomeMotion.FocusMs, easing = HomeMotion.Ease),
        label = "fill",
    )
    val ink = animateColorAsState(
        if (focused) HomeColors.OnFocus else HomeColors.TextPrimary,
        tween(HomeMotion.FocusMs, easing = HomeMotion.Ease),
        label = "ink",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .onFocusChanged {
                if (it.isFocused != focused) focused = it.isFocused
            }
            .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick)
            .graphicsLayer {
                val s = 1f + (focusedScale - 1f) * progress.value
                scaleX = s
                scaleY = s
            }
            .drawBehind { drawRoundRect(fill.value, cornerRadius = CornerRadius(cornerRadius.toPx())) },
    ) {
        content(focused) { ink.value }
    }
}

private val PillWidth = 290.dp
private val ArrowSize = 44.dp
/** Title color of a hidden row while it is not focused. */
private const val HiddenAlpha = 0.55f

/** A full-screen, opaque dialog that puts focus on [content]'s first requester when it opens. */
@Composable
internal fun MenuDialog(
    onDismiss: () -> Unit,
    focusKey: Any = Unit,
    content: @Composable (first: FocusRequester) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        Box(Modifier.fillMaxSize().background(HomeColors.Background)) { content(first) }
        LaunchedEffect(focusKey) { runCatching { first.requestFocus() } }
    }
}
