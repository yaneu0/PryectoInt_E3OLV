package com.example.agenda

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(
    state: SetupState,
    onNameChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val cityFocus = remember { FocusRequester() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(32.dp))
            PinMark()
            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            SetupField(
                label = R.string.field_name,
                value = state.name,
                onValueChange = onNameChange,
                error = state.nameError,
                emptyError = R.string.error_name_empty,
                maxLength = ProfileRules.MAX_NAME,
                imeAction = ImeAction.Next,
                onImeAction = { cityFocus.requestFocus() },
            )
            SetupField(
                label = R.string.field_city,
                value = state.city,
                onValueChange = onCityChange,
                error = state.cityError,
                emptyError = R.string.error_city_empty,
                maxLength = ProfileRules.MAX_CITY,
                imeAction = ImeAction.Done,
                onImeAction = {
                    focusManager.clearFocus()
                    onSubmit()
                },
                modifier = Modifier.focusRequester(cityFocus),
            )
        }

        Button(
            onClick = {
                focusManager.clearFocus()
                onSubmit()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(
                text = stringResource(R.string.action_get_started),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun SetupField(
    @StringRes label: Int,
    value: String,
    onValueChange: (String) -> Unit,
    error: FieldError?,
    @StringRes emptyError: Int,
    maxLength: Int,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = MaterialTheme.colorScheme.surfaceVariant
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        isError = error != null,
        supportingText = if (error != null) {
            { Text(errorMessage(error, emptyError, maxLength)) }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(
            onNext = { onImeAction() },
            onDone = { onImeAction() },
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            errorContainerColor = container,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun errorMessage(error: FieldError, @StringRes emptyError: Int, maxLength: Int): String =
    when (error) {
        FieldError.Empty -> stringResource(emptyError)
        FieldError.TooLong -> stringResource(R.string.error_too_long, maxLength)
    }


@Composable
private fun PinMark(modifier: Modifier = Modifier) {
    val red = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.size(width = 40.dp, height = 64.dp)) {
        val r = size.width / 2f
        drawLine(
            color = red,
            start = Offset(r, r),
            end = Offset(r, size.height),
            strokeWidth = size.width * 0.1f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = red, radius = r, center = Offset(r, r))
        drawCircle(color = Color.White, radius = r * 0.42f, center = Offset(r, r))
    }
}
