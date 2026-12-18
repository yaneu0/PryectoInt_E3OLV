package com.example.agenda

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle


internal fun Repeat.labelRes(): Int = when (this) {
    Repeat.None -> R.string.repeat_none
    Repeat.Daily -> R.string.repeat_daily
    Repeat.Weekdays -> R.string.repeat_weekdays
    Repeat.Weekly -> R.string.repeat_weekly
}


internal fun PlaceType.labelRes(): Int = when (this) {
    PlaceType.Home -> R.string.type_home
    PlaceType.Office -> R.string.type_office
    PlaceType.Other -> R.string.type_other
    PlaceType.Event -> R.string.type_event
}

@Composable
fun NewEventScreen(
    place: LatLng,

    categories: List<String>,
    onSave: (Event) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onCancel)
    val context = LocalContext.current

    var title by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(PlaceType.Event) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var date by rememberSaveable { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        mutableStateOf(LocalDate.now())
    } else {
        TODO("VERSION.SDK_INT < O")
    }
    }
    var start by rememberSaveable { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        mutableStateOf(LocalTime.of(9, 0))
    } else {
        TODO("VERSION.SDK_INT < O")
    }
    }
    var end by rememberSaveable { mutableStateOf(LocalTime.of(10, 0)) }
    var repeat by rememberSaveable { mutableStateOf(Repeat.None) }
    var errors by remember { mutableStateOf(emptySet<EventError>()) }

    var menuOpen by remember { mutableStateOf(false) }
    var showNewCategory by rememberSaveable { mutableStateOf(false) }
    var newCategoryName by rememberSaveable { mutableStateOf("") }

    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val timeFormat = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val container = MaterialTheme.colorScheme.surfaceVariant
    val categoryOptions = Categories.options(categories, category)

    val titleError = when {
        EventError.TitleEmpty in errors -> stringResource(R.string.error_title_empty)
        EventError.TitleTooLong in errors -> stringResource(R.string.error_too_long, EventRules.MAX_TITLE)
        else -> null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.new_event_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.event_place, place.lat, place.lon),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TextField(
                value = title,
                onValueChange = {
                    title = it
                    errors = errors - EventError.TitleEmpty - EventError.TitleTooLong
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.field_event_title)) },
                isError = titleError != null,
                supportingText = if (titleError != null) {
                    { Text(titleError) }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = container,
                    unfocusedContainerColor = container,
                    errorContainerColor = container,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent,
                ),
            )

            SectionLabel(stringResource(R.string.field_type))
            OptionGrid(
                options = PlaceType.values().toList(),
                selected = type,
                labelOf = { it.labelRes() },
                onSelect = { type = it },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PickerField(
                    label = stringResource(R.string.field_date),
                    value = date.format(dateFormat),
                    onClick = { pickDate(context, date) { date = it } },
                    modifier = Modifier.weight(1f),
                )
                // The category picker: a dropdown of existing tags plus "New category...".
                Box(modifier = Modifier.weight(1f)) {
                    PickerField(
                        label = stringResource(R.string.field_category),
                        value = category ?: stringResource(R.string.category_none),
                        onClick = { menuOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.category_none)) },
                            onClick = {
                                category = null
                                menuOpen = false
                            },
                        )
                        categoryOptions.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    category = name
                                    menuOpen = false
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.category_new)) },
                            onClick = {
                                menuOpen = false
                                newCategoryName = ""
                                showNewCategory = true
                            },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PickerField(
                    label = stringResource(R.string.field_start),
                    value = start.format(timeFormat),
                    onClick = {
                        pickTime(context, start) { picked ->
                            start = picked
                            // Keep the end after the start so the form stays valid.
                            if (!end.isAfter(picked)) {
                                end = if (picked.hour >= 23) LocalTime.of(23, 59) else picked.plusHours(1)
                            }
                            errors = errors - EventError.EndNotAfterStart
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                PickerField(
                    label = stringResource(R.string.field_end),
                    value = end.format(timeFormat),
                    onClick = {
                        pickTime(context, end) { picked ->
                            end = picked
                            errors = errors - EventError.EndNotAfterStart
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            if (EventError.EndNotAfterStart in errors) {
                Text(
                    text = stringResource(R.string.error_end_before_start),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            SectionLabel(stringResource(R.string.field_repeat))
            OptionGrid(
                options = Repeat.values().toList(),
                selected = repeat,
                labelOf = { it.labelRes() },
                onSelect = { repeat = it },
            )
        }

        Button(
            onClick = {
                val found = EventRules.errors(title, start, end)
                errors = found
                if (found.isEmpty()) {
                    onSave(
                        Event(
                            id = 0L,
                            title = ProfileRules.clean(title),
                            place = place,
                            date = date,
                            start = start,
                            end = end,
                            repeat = repeat,
                            type = type,
                            category = category,
                        ),
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(
                text = stringResource(R.string.action_save),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }

    if (showNewCategory) {
        val resolved = Categories.resolve(categories, newCategoryName)
        AlertDialog(
            onDismissRequest = { showNewCategory = false },
            title = { Text(stringResource(R.string.new_category_title)) },
            text = {
                TextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it.take(Categories.MAX_LENGTH) },
                    label = { Text(stringResource(R.string.field_category_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = resolved != null,
                    onClick = {
                        category = resolved
                        showNewCategory = false
                    },
                ) { Text(stringResource(R.string.action_add)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategory = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Options laid out two by two, like the "Save as" tiles in the Figma design. */
@Composable
private fun <T> OptionGrid(
    options: List<T>,
    selected: T,
    labelOf: (T) -> Int,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { option ->
                    OptionTile(
                        text = stringResource(labelOf(option)),
                        selected = option == selected,
                        onClick = { onSelect(option) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionTile(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(if (selected) Modifier.border(2.dp, primary, shape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            color = if (selected) primary else MaterialTheme.colorScheme.onBackground,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

private fun pickDate(context: Context, current: LocalDate, onPicked: (LocalDate) -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        DatePickerDialog(
            context,
            { _, year, month, day -> onPicked(LocalDate.of(year, month + 1, day)) },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth,
        ).show()
    }
}

private fun pickTime(context: Context, current: LocalTime, onPicked: (LocalTime) -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked(LocalTime.of(hour, minute)) },
            current.hour,
            current.minute,
            DateFormat.is24HourFormat(context),
        ).show()
    }
}
