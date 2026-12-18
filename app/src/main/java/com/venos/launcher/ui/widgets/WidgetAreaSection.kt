package com.venos.launcher.ui.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.venos.launcher.R
import com.venos.launcher.domain.model.LauncherWidgetItem
import com.venos.launcher.platform.widgets.VenosAppWidgetHost

@Composable
fun WidgetAreaSection(
  widgets: List<LauncherWidgetItem>,
  widgetHost: VenosAppWidgetHost,
  onManageWidgets: () -> Unit,
  onRemoveWidget: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (widgets.isEmpty()) return

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("widget_area_section"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.section_widgets),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      IconButton(onClick = onManageWidgets) {
        Icon(
          imageVector = Icons.Outlined.Tune,
          contentDescription = stringResource(R.string.widgets_manage),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    widgets.forEach { widget ->
      WidgetHostCard(
        widget = widget,
        widgetHost = widgetHost,
        onRemove = { onRemoveWidget(widget.appWidgetId) },
      )
    }
  }
}

@Composable
private fun WidgetHostCard(
  widget: LauncherWidgetItem,
  widgetHost: VenosAppWidgetHost,
  onRemove: () -> Unit,
) {
  val context = LocalContext.current
  val providerInfo = remember(widget.appWidgetId, widget.providerPackage, widget.providerClass) {
    widgetHost.getBoundProviderInfo(widget.appWidgetId)
      ?: widgetHost.findProviderInfo(widget.providerPackage, widget.providerClass)
  }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    if (providerInfo != null) {
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .height(widget.heightDp.dp)
          .clip(MaterialTheme.shapes.medium)
          .padding(4.dp),
      ) {
        val widthDp = maxWidth.value.toInt().coerceAtLeast(180)
        AndroidView(
          factory = { ctx ->
            widgetHost.createHostView(
              context = ctx,
              appWidgetId = widget.appWidgetId,
              providerInfo = providerInfo,
              widthDp = widthDp,
              heightDp = widget.heightDp,
            )
          },
          modifier = Modifier.fillMaxWidth().height(widget.heightDp.dp),
        )
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = widget.label,
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.widgets_unavailable),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        TextButton(onClick = onRemove) {
          Text(stringResource(R.string.widgets_remove))
        }
      }
    }
  }
}
