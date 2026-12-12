package app.tionlite.controller.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.tionlite.controller.R
import kotlin.math.roundToInt

private const val MIN_TEMPERATURE_C = 0
private const val MAX_TEMPERATURE_C = 25
private const val DEFAULT_TEMPERATURE_C = 20
private const val FAN_SPEEDS_PER_ROW = 3
private const val FIRST_FAN_SPEED_ROW = 0
private const val LAST_FAN_SPEED_ROW = 1
private const val FIRST_CONTROL_SPEED_OFFSET = 1
private const val LAST_CONTROL_SPEED_OFFSET = 3

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
internal fun TemperatureControl(
    value: Int?,
    enabled: Boolean,
    onChange: (Int) -> Unit,
) {
    val sliderValue = value?.coerceIn(MIN_TEMPERATURE_C, MAX_TEMPERATURE_C) ?: DEFAULT_TEMPERATURE_C
    var draft by remember(value) { mutableFloatStateOf(sliderValue.toFloat()) }
    val sliderState =
        remember(value) {
            SliderState(
                value = sliderValue.toFloat(),
                steps = 0,
                trackRange =
                    MIN_TEMPERATURE_C.toFloat()..MAX_TEMPERATURE_C.toFloat(),
            )
        }
    Column {
        TemperatureHeading(value, draft)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                enabled = enabled && draft.roundToInt() > MIN_TEMPERATURE_C,
                onClick = {
                    draft = (draft.roundToInt() - 1).toFloat()
                    onChange(draft.toInt())
                },
                shape = DashboardButtonShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(width = 48.dp, height = 48.dp).testTag("temperature-decrement"),
            ) { Text("−") }
            Slider(
                state = sliderState,
                onValueChange = {
                    sliderState.value = it
                    draft = it
                },
                onValueChangeFinished = {
                    val selectedTemperature = draft.roundToInt()
                    draft = selectedTemperature.toFloat()
                    onChange(selectedTemperature)
                },
                enabled = enabled,
                thumb = {
                    Box(Modifier.size(20.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                },
                modifier = Modifier.weight(1f).semantics { contentDescription = "Target supply-air temperature" }.testTag("temperature-slider"),
            )
            OutlinedButton(
                enabled = enabled && draft.roundToInt() < MAX_TEMPERATURE_C,
                onClick = {
                    draft = (draft.roundToInt() + 1).toFloat()
                    onChange(draft.toInt())
                },
                shape = DashboardButtonShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(width = 48.dp, height = 48.dp).testTag("temperature-increment"),
            ) { Text("+") }
        }
    }
}

@Composable
private fun TemperatureHeading(
    value: Int?,
    draft: Float,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Temperature", style = MaterialTheme.typography.titleMedium)
        Text(
            value?.let { "${draft.roundToInt()}°" } ?: "–",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag("temperature-value"),
        )
    }
}

@Composable
internal fun FanSpeedControl(
    value: Int?,
    enabled: Boolean,
    onChange: (Int) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Fan speed", style = MaterialTheme.typography.titleMedium)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in FIRST_FAN_SPEED_ROW..LAST_FAN_SPEED_ROW) {
                Row(
                    Modifier.fillMaxWidth().testTag("fan-speed-row-$row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (
                    speed in
                    (row * FAN_SPEEDS_PER_ROW + FIRST_CONTROL_SPEED_OFFSET)..(row * FAN_SPEEDS_PER_ROW + LAST_CONTROL_SPEED_OFFSET)
                    ) {
                        val selected = speed == value
                        val buttonModifier =
                            Modifier
                                .weight(1f)
                                .height(48.dp)
                                .semantics { this.selected = selected }
                                .testTag("fan-speed-$speed")
                        if (selected) {
                            Button(
                                onClick = { onChange(speed) },
                                enabled = enabled,
                                shape = DashboardButtonShape,
                                modifier = buttonModifier,
                            ) { Text(speed.toString()) }
                        } else {
                            OutlinedButton(
                                onClick = { onChange(speed) },
                                enabled = enabled,
                                shape = DashboardButtonShape,
                                modifier = buttonModifier,
                            ) { Text(speed.toString()) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RoomTitle(
    title: String,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(44.dp).background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else {
                Icon(
                    painter = painterResource(app.tionlite.controller.R.drawable.ic_airflow),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag("room-title-text"),
        )
    }
}

@Composable
internal fun ControlSwitches(
    heater: Boolean?,
    power: Boolean?,
    enabled: Boolean,
    onHeaterChange: (Boolean) -> Unit,
    onPowerChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            ControlSwitch("Heater", R.drawable.ic_heater, heater, enabled, onHeaterChange)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            ControlSwitch("Power", R.drawable.ic_power, power, enabled, onPowerChange)
        }
    }
}

@Composable
internal fun ControlSwitch(
    label: String,
    iconRes: Int,
    checked: Boolean?,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp).testTag("control-icon-$label"),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked == true,
            onCheckedChange = onChange,
            enabled = enabled,
            modifier =
                Modifier.width(48.dp).semantics {
                    contentDescription = label
                    this.selected = checked == true
                    stateDescription =
                        when (checked) {
                            null -> "Mixed"
                            true -> "On"
                            false -> "Off"
                        }
                },
        )
    }
}

@Composable
internal fun HorizontalRule(modifier: Modifier = Modifier) {
    androidx.compose.material3.HorizontalDivider(modifier.padding(vertical = 8.dp))
}
