package com.crossdrivemissions.crossdrive.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
fun CDTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    helperMessage: String? = null,
    errorMessage: String? = null,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
) {
    CDFieldScaffold(
        label = label,
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        helperMessage = helperMessage,
        errorMessage = errorMessage,
        enabled = enabled,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction,
                autoCorrectEnabled = false,
            ),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        visualTransformation = VisualTransformation.None,
        trailing = null,
        modifier = modifier,
    )
}

@Composable
fun CDPasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    passwordVisible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
) {
    val toggleLabel =
        stringResource(if (passwordVisible) R.string.cd_hide else R.string.cd_show)
    val sizes = CrossdriveTheme.sizes
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val radius = CrossdriveTheme.radius

    CDFieldScaffold(
        label = label,
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        helperMessage = null,
        errorMessage = errorMessage,
        enabled = enabled,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = imeAction,
                autoCorrectEnabled = false,
            ),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .defaultMinSize(
                            minWidth = sizes.minTouchTarget,
                            minHeight = sizes.minTouchTarget,
                        )
                        .clip(RoundedCornerShape(radius.field))
                        .clickable(
                            enabled = enabled,
                            role = Role.Button,
                            onClick = onToggleVisibility,
                        )
                        .padding(horizontal = spacing.sm)
                        .semantics { contentDescription = toggleLabel },
            ) {
                Text(
                    text = toggleLabel,
                    style = typography.footnoteEmphasized,
                    color = colors.accent,
                )
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun CDFieldScaffold(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    helperMessage: String?,
    errorMessage: String?,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    visualTransformation: VisualTransformation,
    trailing: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val hasError = errorMessage != null
    val borderWidth =
        if (hasError || isFocused) sizes.fieldBorderFocused else spacing.hairline
    val borderColor =
        when {
            hasError -> colors.destructive
            isFocused -> colors.accent
            else -> colors.border
        }
    val shape = RoundedCornerShape(radius.field)

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = typography.footnoteEmphasized,
            color = colors.labelPrimary,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = sizes.fieldHeight)
                    .clip(shape)
                    .background(colors.surface)
                    .border(width = borderWidth, color = borderColor, shape = shape)
                    .padding(
                        start = spacing.md,
                        end = if (trailing != null) spacing.xs else spacing.md,
                    ),
        ) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(vertical = spacing.sm),
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = typography.body,
                        color = colors.labelTertiary,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = typography.body.copy(color = colors.labelPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    visualTransformation = visualTransformation,
                    interactionSource = interactionSource,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = label
                                if (errorMessage != null) {
                                    error(errorMessage)
                                }
                            },
                )
            }
            if (trailing != null) {
                trailing()
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = typography.footnote,
                color = colors.destructive,
            )
        } else if (!helperMessage.isNullOrBlank()) {
            Text(
                text = helperMessage,
                style = typography.footnote,
                color = colors.labelSecondary,
            )
        }
    }
}
