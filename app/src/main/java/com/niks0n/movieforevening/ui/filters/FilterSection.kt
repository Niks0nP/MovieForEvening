package com.niks0n.movieforevening.ui.filters

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.Settle
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import kotlinx.coroutines.launch

@Composable
internal fun FilterSection(
    icon: ImageVector,
    title: String,
    summary: String,
    hint: String? = null,
    initiallyExpanded: Boolean = false,
    isError: Boolean = false,
    content: @Composable () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val requester = remember { BringIntoViewRequester() }
    val rotation by animateFloatAsState(if (expanded) -90f else 90f, tween(200), label = "Filter arrow")

    fun toggle(): Boolean {
        focus.clearFocus()
        expanded = !expanded
        return true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .clip(RoundedCornerShape(18.dp))
            .background(appColors.surfaceContainerHigh)
            .animateContentSize(tween(240, easing = Settle)) { before, after ->
                if (expanded && after.height > before.height) {
                    scope.launch { requester.bringIntoView() }
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 74.dp)
                .clickable(role = Role.Button) { toggle() }
                .semantics {
                    heading()
                    if (expanded) collapse(action = ::toggle) else expand(action = ::toggle)
                }
                .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(36.dp), tint = appColors.secondary)
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp)) {
                Text(text = title, style = filterControl)
                Text(
                    text = summary,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        isError -> appColors.error
                        expanded -> appColors.secondary
                        else -> appColors.onSurfaceVariant
                    },
                )
            }
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(22.dp).rotate(rotation),
            )
        }
        if (expanded) {
            Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                if (hint != null) {
                    Text(
                        text = hint,
                        style = caption,
                        color = appColors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                content()
            }
        }
    }
}
