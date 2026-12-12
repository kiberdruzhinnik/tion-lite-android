package app.tionlite.controller.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.tionlite.controller.ui.DeviceDashboardState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val AUTO_SCROLL_EDGE_PX = 32f
private const val AUTO_SCROLL_STEP_PX = 28f

internal fun orderedDashboardDevices(
    devices: List<DeviceDashboardState>,
    order: List<String>,
): List<DeviceDashboardState> {
    val byIdentifier = devices.associateBy { it.savedDevice.bluetoothIdentifier }
    val currentIdentifiers = byIdentifier.keys
    val resolvedIdentifiers =
        order.filter { it in currentIdentifiers }.distinct() +
            devices.map { it.savedDevice.bluetoothIdentifier }.filterNot { it in order }
    return resolvedIdentifiers.mapNotNull(byIdentifier::get)
}

@Composable
internal fun ReorderableDeviceList(
    devices: List<DeviceDashboardState>,
    deviceOrder: List<String>,
    onReorder: (List<String>) -> Unit,
    onDragStateChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable (DeviceDashboardState, Boolean, @Composable () -> Unit) -> Unit,
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val controller =
        remember(listState, coroutineScope, onReorder) {
            DeviceOrderController(listState, coroutineScope, onReorder, onDragStateChanged, deviceOrder)
        }
    LaunchedEffect(deviceOrder, devices) {
        controller.synchronize(orderedDashboardDevices(devices, deviceOrder).map { it.savedDevice.bluetoothIdentifier })
    }
    val orderedDevices = orderedDashboardDevices(devices, controller.identifiers)

    LazyColumn(
        modifier.fillMaxSize().testTag("devices-list"),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
    ) {
        items(orderedDevices, key = { it.savedDevice.bluetoothIdentifier }) { device ->
            val identifier = device.savedDevice.bluetoothIdentifier
            itemContent(device, controller.draggedIdentifier == identifier) {
                DeviceReorderHandle(
                    identifier = identifier,
                    deviceName = device.savedDevice.name,
                    index = controller.identifiers.indexOf(identifier),
                    count = controller.identifiers.size,
                    onMove = { target -> controller.moveFromAccessibility(identifier, target) },
                    onDragStart = { controller.startDrag(identifier) },
                    onDrag = { controller.drag(identifier, it) },
                    onDragEnd = controller::finishDrag,
                )
            }
        }
    }
}

private class DeviceOrderController(
    private val listState: androidx.compose.foundation.lazy.LazyListState,
    private val coroutineScope: CoroutineScope,
    private val onReorder: (List<String>) -> Unit,
    private val onDragStateChanged: (Boolean) -> Unit,
    initialOrder: List<String>,
) {
    var identifiers by mutableStateOf(initialOrder)
        private set
    var draggedIdentifier by mutableStateOf<String?>(null)
        private set
    private var draggedCenter by mutableFloatStateOf(0f)

    fun synchronize(order: List<String>) {
        identifiers = order
    }

    fun moveFromAccessibility(
        identifier: String,
        targetIndex: Int,
    ) {
        move(identifier, targetIndex)
        onReorder(identifiers)
    }

    fun startDrag(identifier: String) {
        draggedIdentifier = identifier
        onDragStateChanged(true)
        draggedCenter = listState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == identifier }
            ?.let { it.offset + it.size / 2f } ?: 0f
    }

    fun drag(
        identifier: String,
        deltaY: Float,
    ) {
        if (draggedIdentifier != identifier) return
        draggedCenter += deltaY
        autoScrollNearEdge()
        insertionIndex(identifier)?.let { move(identifier, it) }
    }

    fun finishDrag() {
        draggedIdentifier = null
        onDragStateChanged(false)
        onReorder(identifiers)
    }

    private fun autoScrollNearEdge() {
        val layout = listState.layoutInfo
        val viewportStart = layout.viewportStartOffset.toFloat()
        val viewportEnd = layout.viewportEndOffset.toFloat()
        when {
            draggedCenter < viewportStart + AUTO_SCROLL_EDGE_PX -> {
                coroutineScope.launch { listState.scrollBy(-AUTO_SCROLL_STEP_PX) }
            }

            draggedCenter > viewportEnd - AUTO_SCROLL_EDGE_PX -> {
                coroutineScope.launch { listState.scrollBy(AUTO_SCROLL_STEP_PX) }
            }
        }
    }

    private fun insertionIndex(identifier: String): Int? {
        val visible = listState.layoutInfo.visibleItemsInfo.filter { it.key != identifier }
        val crossed = visible.firstOrNull { draggedCenter < it.offset + it.size / 2f } ?: visible.lastOrNull()
        val crossedIdentifier = crossed?.key as? String ?: return null
        val before = draggedCenter < crossed.offset + crossed.size / 2f
        val crossedIndex = identifiers.filterNot { it == identifier }.indexOf(crossedIdentifier)
        return crossedIndex.takeIf { it >= 0 }?.plus(if (before) 0 else 1)
    }

    private fun move(
        identifier: String,
        targetIndex: Int,
    ) {
        val fromIndex = identifiers.indexOf(identifier)
        if (fromIndex < 0 || targetIndex !in identifiers.indices || fromIndex == targetIndex) return
        identifiers =
            identifiers.toMutableList().also { order ->
                val moved = order.removeAt(fromIndex)
                order.add(targetIndex.coerceIn(0, order.size), moved)
            }
    }
}

@Composable
private fun DeviceReorderHandle(
    identifier: String,
    deviceName: String,
    index: Int,
    count: Int,
    onMove: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .testTag("reorder-$identifier")
                .semantics {
                    contentDescription = "Reorder $deviceName"
                    customActions =
                        listOfNotNull(
                            if (index > 0) {
                                CustomAccessibilityAction("Move up") {
                                    onMove(index - 1)
                                    true
                                }
                            } else {
                                null
                            },
                            if (index >= 0 && index < count - 1) {
                                CustomAccessibilityAction("Move down") {
                                    onMove(index + 1)
                                    true
                                }
                            } else {
                                null
                            },
                        )
                }.pointerInput(identifier) {
                    detectDragGestures(
                        onDragStart = { onDragStart() },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd,
                        onDrag = { change, amount ->
                            change.consume()
                            onDrag(amount.y)
                        },
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        Text("⠿", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
