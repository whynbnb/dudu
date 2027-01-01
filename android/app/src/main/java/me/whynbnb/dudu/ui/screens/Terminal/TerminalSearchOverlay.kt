package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.terminal.TerminalSelection
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

data class TerminalSearchMatch(
    val startCell: Int,
    val endCell: Int,
    val row: Int,
)

@Composable
internal fun TerminalSearchOverlay(
    vm: TerminalViewModel,
    ui: TerminalScreenUiState,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val scope = rememberCoroutineScope()
    val sessionState by vm.sessionState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var matches by remember { mutableStateOf<List<TerminalSearchMatch>>(emptyList()) }
    var currentIndex by remember { mutableStateOf(-1) }
    var searching by remember { mutableStateOf(false) }

    fun jumpTo(index: Int) {
        val match = matches.getOrNull(index) ?: return
        currentIndex = index
        scope.launch {
            val snap = sessionState.snapshot ?: vm.sessionState.value.snapshot ?: return@launch
            val rows = snap.rows
            val cols = snap.cols
            if (rows <= 0 || cols <= 0) return@launch
            val targetTop = (match.row - rows / 3).coerceAtLeast(0)
            val top = vm.scrollToSearchRow(targetTop)
            if (top < 0) return@launch
            val startVp = match.startCell - top * cols
            val endVp = match.endCell - top * cols
            if (startVp >= 0 && endVp >= 0 && startVp < rows * cols && endVp < rows * cols) {
                ui.selection = TerminalSelection(startVp, endVp)
            }
        }
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.isEmpty()) {
            matches = emptyList()
            currentIndex = -1
            searching = false
            return@LaunchedEffect
        }
        delay(160)
        searching = true
        val result = vm.searchScrollback(q)
        matches = result
        searching = false
        if (result.isEmpty()) {
            currentIndex = -1
        } else {
            jumpTo(result.lastIndex)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .clip(DuduShapes.medium)
            .background(colors.surface.copy(alpha = 0.97f))
            .border(1.dp, colors.border.copy(alpha = 0.7f), DuduShapes.medium)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DuduTextField(
            value = query,
            onValueChange = { query = it },
            label = "",
            placeholder = stringResource(R.string.terminal_search_placeholder),
            singleLine = true,
            showLabel = false,
            autoFocus = true,
            modifier = Modifier.weight(1f),
        )
        if (query.isNotBlank()) {
            val resultLabel =
                when {
                    searching -> "…"
                    matches.isEmpty() -> stringResource(R.string.terminal_search_no_matches)
                    currentIndex >= 0 -> "${currentIndex + 1}/${matches.size}"
                    else -> "0/${matches.size}"
                }
            DuduText(
                text = resultLabel,
                style = typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
            )
        }
        DuduButton(
            onClick = {
                if (matches.isNotEmpty()) {
                    val next = if (currentIndex <= 0) matches.lastIndex else currentIndex - 1
                    jumpTo(next)
                }
            },
            enabled = matches.isNotEmpty(),
            variant = DuduButtonVariant.Ghost,
            bracketed = true,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            DuduText(
                "‹",
                style = typography.body,
                color = if (matches.isNotEmpty()) colors.textSecondary else colors.disabledText,
            )
        }
        DuduButton(
            onClick = {
                if (matches.isNotEmpty()) {
                    val next = if (currentIndex >= matches.lastIndex) 0 else currentIndex + 1
                    jumpTo(next)
                }
            },
            enabled = matches.isNotEmpty(),
            variant = DuduButtonVariant.Ghost,
            bracketed = true,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            DuduText(
                "›",
                style = typography.body,
                color = if (matches.isNotEmpty()) colors.textSecondary else colors.disabledText,
            )
        }
        DuduButton(
            onClick = onDismiss,
            variant = DuduButtonVariant.Ghost,
            bracketed = true,
            contentDescription = stringResource(R.string.terminal_search_close),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            DuduText("×", style = typography.body, color = colors.textMuted)
        }
    }
}
