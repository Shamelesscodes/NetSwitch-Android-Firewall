package org.netswitch.app.ui.home

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.netswitch.app.R
import org.netswitch.app.discovery.AppIcons
import org.netswitch.app.discovery.InstalledApp
import org.netswitch.app.rules.Access
import org.netswitch.app.rules.AppRule

internal fun Modifier.semanticsLabel(label: String) = semantics { contentDescription = label }

@Composable
internal fun AppRow(
    app: InstalledApp,
    icons: AppIcons,
    rule: AppRule,
    routed: Boolean,
    deniedByCurrentRule: Boolean,
    selected: Boolean,
    onSelect: () -> Unit,
    onWifi: (Boolean) -> Unit,
    onMobile: (Boolean) -> Unit,
    onTemporary: () -> Unit,
) {
    val icon by produceState<Bitmap?>(null, app, icons) { value = icons.load(app) }
    val status = when (rule.access) {
        Access.Allowed -> R.string.allowed
        Access.Partial -> R.string.partial
        Access.Blocked -> R.string.blocked
    }
    val effective = when {
        routed -> R.string.vpn_routed
        deniedByCurrentRule -> R.string.vpn_saved
        else -> R.string.vpn_bypass
    }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.clip(MaterialTheme.shapes.large)
        .background(if (selected) colors.secondaryContainer else colors.surfaceContainerLow)
        .padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                val bitmap = icon
                if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = null)
                else Text(app.label.take(1))
            }
            Text(app.label, Modifier.weight(1f).padding(horizontal = 10.dp),
                maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onTemporary) {
                Icon(painterResource(R.drawable.ic_timer), stringResource(R.string.temporary_title, app.label))
            }
            Checkbox(selected, { onSelect() }, Modifier.semanticsLabel(stringResource(R.string.select_app, app.label)))
        }
        Text(app.packageName, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val labels = listOfNotNull(
            stringResource(status),
            stringResource(effective),
            if (app.system) stringResource(R.string.system) else null,
            if (app.sharedUid) stringResource(R.string.shared_uid) else null,
        )
        Text(labels.joinToString(" · "), style = MaterialTheme.typography.labelMedium,
            color = if (routed) colors.error else colors.primary)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 300.dp * LocalDensity.current.fontScale
            val wifi = stringResource(R.string.wifi)
            val mobile = stringResource(R.string.mobile)
            if (stacked) {
                Column {
                    NetworkSwitch(wifi, app.label, rule.wifi, onWifi)
                    NetworkSwitch(mobile, app.label, rule.mobile, onMobile)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    NetworkSwitch(wifi, app.label, rule.wifi, onWifi, Modifier.weight(1f))
                    NetworkSwitch(mobile, app.label, rule.mobile, onMobile, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun NetworkSwitch(
    label: String, name: String, allowed: Boolean, change: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(allowed, role = Role.Switch, onValueChange = change)
            .semanticsLabel(stringResource(R.string.network_permission, label, name)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(allowed, onCheckedChange = null)
    }
}
