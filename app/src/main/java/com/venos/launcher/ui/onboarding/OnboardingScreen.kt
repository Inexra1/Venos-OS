package com.venos.launcher.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.venos.launcher.R
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.TextSizeOption
import com.venos.launcher.domain.model.ThemeMode
import com.venos.launcher.ui.theme.LocalReducedMotion

@Composable
fun OnboardingScreen(
  preferences: LauncherPreferences,
  isDefaultLauncher: Boolean,
  onSelectTheme: (ThemeMode) -> Unit,
  onSelectTextSize: (TextSizeOption) -> Unit,
  onToggleIcons: (Boolean) -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onOpenHomeSettings: () -> Unit,
  onCompleteOnboarding: () -> Unit,
) {
  var step by rememberSaveable { mutableIntStateOf(0) }
  val reduceMotion = LocalReducedMotion.current

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 560.dp)
          .fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Top Bar: Step indicator + Skip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { idx ->
              Box(
                modifier = Modifier
                  .size(width = if (idx == step) 24.dp else 8.dp, height = 8.dp)
                  .clip(CircleShape)
                  .background(
                    if (idx == step) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                  )
              )
            }
          }
          TextButton(
            onClick = onCompleteOnboarding,
            modifier = Modifier.testTag("onboarding_skip_button"),
          ) {
            Text(stringResource(R.string.onboarding_skip))
          }
        }

        // Main step body
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          contentAlignment = Alignment.CenterStart,
        ) {
          if (reduceMotion) {
            OnboardingStepContent(
              step = step,
              preferences = preferences,
              isDefaultLauncher = isDefaultLauncher,
              onSelectTheme = onSelectTheme,
              onSelectTextSize = onSelectTextSize,
              onToggleIcons = onToggleIcons,
              onRequestDefaultLauncher = onRequestDefaultLauncher,
              onOpenHomeSettings = onOpenHomeSettings,
            )
          } else {
            AnimatedContent(
              targetState = step,
              transitionSpec = { fadeIn() togetherWith fadeOut() },
              label = "onboarding_step",
            ) { currentStep ->
              OnboardingStepContent(
                step = currentStep,
                preferences = preferences,
                isDefaultLauncher = isDefaultLauncher,
                onSelectTheme = onSelectTheme,
                onSelectTextSize = onSelectTextSize,
                onToggleIcons = onToggleIcons,
                onRequestDefaultLauncher = onRequestDefaultLauncher,
                onOpenHomeSettings = onOpenHomeSettings,
              )
            }
          }
        }

        // Bottom actions
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (step > 0) {
            OutlinedButton(
              onClick = { step -= 1 },
              modifier = Modifier
                .weight(1f)
                .testTag("onboarding_back_button"),
            ) {
              Text(stringResource(R.string.onboarding_back))
            }
          }
          Button(
            onClick = {
              if (step < 2) step += 1 else onCompleteOnboarding()
            },
            modifier = Modifier
              .weight(1f)
              .testTag(if (step < 2) "onboarding_next_button" else "onboarding_finish_button"),
          ) {
            Text(
              stringResource(
                if (step < 2) R.string.onboarding_next else R.string.onboarding_finish
              )
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingStepContent(
  step: Int,
  preferences: LauncherPreferences,
  isDefaultLauncher: Boolean,
  onSelectTheme: (ThemeMode) -> Unit,
  onSelectTextSize: (TextSizeOption) -> Unit,
  onToggleIcons: (Boolean) -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onOpenHomeSettings: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    when (step) {
      0 -> {
        Image(
          painter = painterResource(R.drawable.venos_launcher_mark),
          contentDescription = stringResource(R.string.app_name),
          modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(20.dp)),
        )
        Text(
          text = stringResource(R.string.onboarding_step_1_title),
          style = MaterialTheme.typography.displaySmall,
          modifier = Modifier.semantics { heading() },
        )
        Text(
          text = stringResource(R.string.onboarding_step_1_body),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.Shield,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Offline by design",
                style = MaterialTheme.typography.labelLarge,
              )
              Text(
                text = "Favorites, folders, labels, and recent launches are stored locally on your device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      1 -> {
        Text(
          text = stringResource(R.string.onboarding_step_2_title),
          style = MaterialTheme.typography.displaySmall,
          modifier = Modifier.semantics { heading() },
        )
        Text(
          text = stringResource(R.string.onboarding_step_2_body),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.settings_theme),
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = preferences.themeMode == mode,
                onClick = { onSelectTheme(mode) },
                label = { Text(mode.label) },
                modifier = Modifier.testTag("onboarding_theme_${mode.name.lowercase()}"),
              )
            }
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.settings_text_size),
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TextSizeOption.entries.forEach { size ->
              FilterChip(
                selected = preferences.textSize == size,
                onClick = { onSelectTextSize(size) },
                label = { Text(size.label) },
                modifier = Modifier.testTag("onboarding_text_${size.name.lowercase()}"),
              )
            }
          }
        }
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.settings_show_icons),
                style = MaterialTheme.typography.bodyLarge,
              )
              Text(
                text = "Show app icons beside names or go purely typographic.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = preferences.showAppIcons,
              onCheckedChange = onToggleIcons,
              modifier = Modifier.testTag("onboarding_icons_switch"),
            )
          }
        }
      }

      else -> {
        Text(
          text = stringResource(R.string.onboarding_step_3_title),
          style = MaterialTheme.typography.displaySmall,
          modifier = Modifier.semantics { heading() },
        )
        Text(
          text = stringResource(R.string.onboarding_step_3_body),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = if (isDefaultLauncher) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (isDefaultLauncher) Icons.Outlined.CheckCircle else Icons.Outlined.Home,
              contentDescription = null,
              tint = if (isDefaultLauncher) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.primary,
            )
            Text(
              text = stringResource(
                if (isDefaultLauncher) R.string.onboarding_default_confirmed
                else R.string.onboarding_default_pending
              ),
              style = MaterialTheme.typography.bodyLarge,
              color = if (isDefaultLauncher) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        if (!isDefaultLauncher) {
          Button(
            onClick = onRequestDefaultLauncher,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("onboarding_set_default_button"),
          ) {
            Text(stringResource(R.string.onboarding_set_default))
          }
          OutlinedButton(
            onClick = onOpenHomeSettings,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("onboarding_home_settings_button"),
          ) {
            Text(stringResource(R.string.onboarding_open_home_settings))
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}
