package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.OrderWithItems
import com.example.data.local.ProductEntity
import com.example.ui.StoreUiState
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    uiState: StoreUiState,
    onSetupAdminPin: (String, (Boolean) -> Unit) -> Unit,
    onUnlockAdminWithPin: (String, (Boolean) -> Unit) -> Unit,
    onLockAdmin: () -> Unit,
    onSaveCategory: (existingId: String?, name: String, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveProduct: (
        existingId: String?,
        name: String,
        description: String,
        categoryId: String,
        categoryName: String,
        priceInr: Double,
        mrpInr: Double?,
        unit: String,
        imageUrl: String?,
        inStock: Boolean,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onToggleProductStock: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (String, String) -> Unit,
    onAddDeliveryArea: (String?, String) -> Unit,
    onToggleDeliveryArea: (String, Boolean) -> Unit,
    onDeleteDeliveryArea: (String) -> Unit,
    onSetReviewApproved: (String, Boolean) -> Unit,
    onDeleteReview: (String) -> Unit,
    onUpdateStoreWhatsapp: (String) -> Unit,
    onSetOrderNotifications: (Boolean) -> Unit,
    onProcessPickedImage: (Uri, String, (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!uiState.isAdminUnlocked) {
        AdminPinGateCard(
            hasAdminPin = uiState.preferences.hasAdminPin,
            onSetupPin = onSetupAdminPin,
            onUnlockWithPin = onUnlockAdminWithPin,
            modifier = modifier
        )
        return
    }

    var adminSection by rememberSaveable { mutableIntStateOf(0) }
    val sections = listOf("Orders", "Catalog", "Areas", "Settings")

    Column(modifier = modifier.fillMaxSize()) {
        // Unlocked Header & Daily/Weekly Sales Summary
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Owner Admin Dashboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onLockAdmin,
                        modifier = Modifier.testTag("admin_lock_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lock")
                    }
                }

                val summary = uiState.salesSummary
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SalesMetricPill(
                        label = "Today (24h)",
                        value = "${summary.dailyOrderCount} • ${formatInr(summary.dailyRevenueInr)}",
                        modifier = Modifier.weight(1f)
                    )
                    SalesMetricPill(
                        label = "Last 7 Days",
                        value = "${summary.weeklyOrderCount} • ${formatInr(summary.weeklyRevenueInr)}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        SecondaryTabRow(selectedTabIndex = adminSection) {
            sections.forEachIndexed { idx, title ->
                Tab(
                    selected = adminSection == idx,
                    onClick = { adminSection = idx },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("admin_subtab_${title.lowercase()}")
                )
            }
        }

        when (adminSection) {
            0 -> AdminOrdersSection(
                uiState = uiState,
                onUpdateOrderStatus = onUpdateOrderStatus
            )
            1 -> AdminCatalogSection(
                uiState = uiState,
                onSaveCategory = onSaveCategory,
                onDeleteCategory = onDeleteCategory,
                onSaveProduct = onSaveProduct,
                onToggleProductStock = onToggleProductStock,
                onDeleteProduct = onDeleteProduct,
                onProcessPickedImage = onProcessPickedImage
            )
            2 -> AdminDeliveryAreasSection(
                uiState = uiState,
                onAddDeliveryArea = onAddDeliveryArea,
                onToggleDeliveryArea = onToggleDeliveryArea,
                onDeleteDeliveryArea = onDeleteDeliveryArea
            )
            else -> AdminReviewsAndSettingsSection(
                uiState = uiState,
                onSetReviewApproved = onSetReviewApproved,
                onDeleteReview = onDeleteReview,
                onUpdateStoreWhatsapp = onUpdateStoreWhatsapp,
                onSetOrderNotifications = onSetOrderNotifications
            )
        }
    }
}

@Composable
private fun AdminPinGateCard(
    hasAdminPin: Boolean,
    onSetupPin: (String, (Boolean) -> Unit) -> Unit,
    onUnlockWithPin: (String, (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var pinInput by rememberSaveable { mutableStateOf("") }
    var confirmPinInput by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_pin_gate_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (hasAdminPin) "Unlock Owner Dashboard" else "Create Owner Admin PIN",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = if (hasAdminPin) {
                            "Enter your 4–8 digit owner PIN to manage products, categories, delivery areas, order statuses, and store settings."
                        } else {
                            "Set a 4–8 digit owner PIN (stored salted & SHA-256 hashed on device) to restrict admin controls to the store owner."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter(Char::isDigit).take(8) },
                        label = { Text("Owner PIN (4–8 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pin_input")
                    )

                    if (!hasAdminPin) {
                        OutlinedTextField(
                            value = confirmPinInput,
                            onValueChange = { confirmPinInput = it.filter(Char::isDigit).take(8) },
                            label = { Text("Confirm Owner PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            isError = confirmPinInput.isNotEmpty() && confirmPinInput != pinInput,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_pin_confirm_input")
                        )
                    }

                    val canSubmit = if (hasAdminPin) {
                        pinInput.length in 4..8
                    } else {
                        pinInput.length in 4..8 && pinInput == confirmPinInput
                    }

                    Button(
                        onClick = {
                            if (hasAdminPin) {
                                onUnlockWithPin(pinInput) { ok -> if (ok) pinInput = "" }
                            } else {
                                onSetupPin(pinInput) { ok ->
                                    if (ok) {
                                        pinInput = ""
                                        confirmPinInput = ""
                                    }
                                }
                            }
                        },
                        enabled = canSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_unlock_button")
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hasAdminPin) "Unlock Owner Dashboard" else "Save PIN & Open Dashboard")
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminOrdersSection(
    uiState: StoreUiState,
    onUpdateOrderStatus: (String, String) -> Unit
) {
    var showPendingOnly by rememberSaveable { mutableStateOf(true) }
    val filteredOrders = remember(uiState.orders, showPendingOnly) {
        uiState.orders.filter { ow ->
            val isPending = ow.order.status in listOf("Placed", "Confirmed", "Packed", "Out for Delivery")
            if (showPendingOnly) isPending else !isPending
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = showPendingOnly,
                    onClick = { showPendingOnly = true },
                    label = { Text("Pending (${uiState.salesSummary.pendingOrderCount})") },
                    modifier = Modifier.testTag("admin_orders_pending_chip")
                )
                FilterChip(
                    selected = !showPendingOnly,
                    onClick = { showPendingOnly = false },
                    label = { Text("Completed (${uiState.salesSummary.completedOrderCount})") },
                    modifier = Modifier.testTag("admin_orders_completed_chip")
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showPendingOnly) "No pending orders." else "No completed orders yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(filteredOrders, key = { it.order.orderId }) { orderWithItems ->
                AdminOrderCard(
                    orderWithItems = orderWithItems,
                    onUpdateStatus = { nextStatus ->
                        onUpdateOrderStatus(orderWithItems.order.orderId, nextStatus)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOrderCard(
    orderWithItems: OrderWithItems,
    onUpdateStatus: (String) -> Unit
) {
    val order = orderWithItems.order
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${order.orderId} • ${order.customerName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${order.customerPhone} • ${order.deliveryArea.ifBlank { "Area N/A" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatTimestamp(order.createdAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = order.status,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Address: ${order.deliveryAddress}",
                style = MaterialTheme.typography.bodySmall
            )
            if (order.housePhotoUri.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AsyncImage(
                        model = order.housePhotoUri,
                        contentDescription = "Customer house photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                    Text(
                        text = "House/gate photo attached",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Text(
                text = orderWithItems.items.joinToString { "${it.quantity}x ${it.productName}" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "COD Total: ${formatInr(order.totalPayableInr)} (incl. ${formatInr(order.deliveryChargeInr)} delivery)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (!order.status.equals("Cancelled", ignoreCase = true) &&
                !order.status.equals("Rejected", ignoreCase = true) &&
                !order.status.equals("Delivered", ignoreCase = true)
            ) {
                HorizontalDivider()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (order.status.equals("Placed", ignoreCase = true)) {
                        Button(onClick = { onUpdateStatus("Confirmed") }) {
                            Text("Accept")
                        }
                        OutlinedButton(
                            onClick = { onUpdateStatus("Rejected") },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Reject")
                        }
                    }
                    if (order.status.equals("Confirmed", ignoreCase = true)) {
                        FilledTonalButton(onClick = { onUpdateStatus("Packed") }) {
                            Text("Mark Packed")
                        }
                    }
                    if (order.status.equals("Packed", ignoreCase = true)) {
                        FilledTonalButton(onClick = { onUpdateStatus("Out for Delivery") }) {
                            Text("Out for Delivery")
                        }
                    }
                    if (order.status.equals("Out for Delivery", ignoreCase = true) ||
                        order.status.equals("Confirmed", ignoreCase = true) ||
                        order.status.equals("Packed", ignoreCase = true)
                    ) {
                        Button(onClick = { onUpdateStatus("Delivered") }) {
                            Text("Mark Delivered")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCatalogSection(
    uiState: StoreUiState,
    onSaveCategory: (String?, String, (Boolean) -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveProduct: (String?, String, String, String, String, Double, Double?, String, String?, Boolean, (Boolean) -> Unit) -> Unit,
    onToggleProductStock: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onProcessPickedImage: (Uri, String, (String?) -> Unit) -> Unit
) {
    var categoryNameInput by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showProductDialog by rememberSaveable { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var productToDelete by remember { mutableStateOf<ProductEntity?>(null) }

    val filtered = remember(uiState.products, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) uiState.products
        else uiState.products.filter {
            it.name.contains(q, ignoreCase = true) || it.categoryName.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Categories (${uiState.categories.size})", fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = categoryNameInput,
                            onValueChange = { categoryNameInput = it },
                            label = { Text("New Category Name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_new_category_input")
                        )
                        Button(
                            onClick = {
                                onSaveCategory(null, categoryNameInput) { ok ->
                                    if (ok) categoryNameInput = ""
                                }
                            },
                            enabled = categoryNameInput.trim().length >= 2,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_add_category_button")
                        ) {
                            Text("Add")
                        }
                    }

                    if (uiState.categories.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.categories.forEach { cat ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                                    ) {
                                        Text(cat.name, style = MaterialTheme.typography.labelMedium)
                                        IconButton(
                                            onClick = { onDeleteCategory(cat.id) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete ${cat.name}",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter products (${uiState.products.size})...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        editingProduct = null
                        showProductDialog = true
                    },
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("admin_add_product_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Product")
                }
            }
        }

        items(filtered, key = { it.id }) { product ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!product.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(product.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${product.categoryName} • ${formatInr(product.priceInr)}${if (product.unit.isNotBlank()) " / ${product.unit}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = product.inStock,
                        onCheckedChange = { onToggleProductStock(product.id, it) }
                    )
                    IconButton(onClick = {
                        editingProduct = product
                        showProductDialog = true
                    }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit ${product.name}")
                    }
                    IconButton(onClick = { productToDelete = product }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${product.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (showProductDialog) {
        AdminProductEditorDialog(
            uiState = uiState,
            existing = editingProduct,
            onProcessPickedImage = onProcessPickedImage,
            onDismiss = { showProductDialog = false },
            onSave = { name, desc, catId, catName, price, mrp, unit, imageUrl, inStock ->
                onSaveProduct(
                    editingProduct?.id,
                    name,
                    desc,
                    catId,
                    catName,
                    price,
                    mrp,
                    unit,
                    imageUrl,
                    inStock
                ) { ok ->
                    if (ok) showProductDialog = false
                }
            }
        )
    }

    productToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Delete Product?") },
            text = { Text("Remove \"${target.name}\" from the store catalog? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(target.id)
                        productToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminProductEditorDialog(
    uiState: StoreUiState,
    existing: ProductEntity?,
    onProcessPickedImage: (Uri, String, (String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double, Double?, String, String?, Boolean) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var description by rememberSaveable { mutableStateOf(existing?.description ?: "") }
    var selectedCategoryId by rememberSaveable {
        mutableStateOf(existing?.categoryId ?: uiState.categories.firstOrNull()?.id ?: "")
    }
    var selectedCategoryName by rememberSaveable {
        mutableStateOf(existing?.categoryName ?: uiState.categories.firstOrNull()?.name ?: "")
    }
    var priceText by rememberSaveable { mutableStateOf(existing?.priceInr?.toString() ?: "") }
    var mrpText by rememberSaveable { mutableStateOf(existing?.mrpInr?.toString() ?: "") }
    var unit by rememberSaveable { mutableStateOf(existing?.unit ?: "") }
    var imageUrl by rememberSaveable { mutableStateOf(existing?.imageUrl ?: "") }
    var inStock by rememberSaveable { mutableStateOf(existing?.inStock ?: true) }
    var categoryExpanded by rememberSaveable { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onProcessPickedImage(uri, "product_images") { savedPath ->
                if (!savedPath.isNullOrBlank()) {
                    imageUrl = savedPath
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Store Product" else "Edit Product") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Product Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = !categoryExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCategoryName.ifBlank { "Select Category *" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            uiState.categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        selectedCategoryName = cat.name
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Price ₹ *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mrpText,
                            onValueChange = { mrpText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("MRP ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Pack Size / Unit (e.g. 1 kg, 500 ml)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (imageUrl.isBlank()) "Pick Image" else "Change Image")
                        }
                        if (imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = "Selected product image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }
                    }
                }
                item {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("In Stock", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = inStock, onCheckedChange = { inStock = it })
                    }
                }
            }
        },
        confirmButton = {
            val parsedPrice = priceText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    onSave(
                        name,
                        description,
                        selectedCategoryId,
                        selectedCategoryName,
                        parsedPrice,
                        mrpText.toDoubleOrNull(),
                        unit,
                        imageUrl.takeIf { it.isNotBlank() },
                        inStock
                    )
                },
                enabled = name.trim().length >= 2 && parsedPrice > 0.0 && selectedCategoryId.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AdminDeliveryAreasSection(
    uiState: StoreUiState,
    onAddDeliveryArea: (String?, String) -> Unit,
    onToggleDeliveryArea: (String, Boolean) -> Unit,
    onDeleteDeliveryArea: (String) -> Unit
) {
    var areaInput by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = areaInput,
                    onValueChange = { areaInput = it },
                    label = { Text("Add Delivery Area") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onAddDeliveryArea(null, areaInput)
                        areaInput = ""
                    },
                    enabled = areaInput.trim().length >= 2,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Add")
                }
            }
        }

        items(uiState.deliveryAreas, key = { it.areaId }) { area ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(area.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = area.isActive,
                            onCheckedChange = { onToggleDeliveryArea(area.areaId, it) }
                        )
                        IconButton(onClick = { onDeleteDeliveryArea(area.areaId) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${area.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReviewsAndSettingsSection(
    uiState: StoreUiState,
    onSetReviewApproved: (String, Boolean) -> Unit,
    onDeleteReview: (String) -> Unit,
    onUpdateStoreWhatsapp: (String) -> Unit,
    onSetOrderNotifications: (Boolean) -> Unit
) {
    var whatsappInput by rememberSaveable(uiState.preferences.storeWhatsappNumber) {
        mutableStateOf(uiState.preferences.storeWhatsappNumber)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Store Operations & WhatsApp", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = whatsappInput,
                        onValueChange = { whatsappInput = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                        label = { Text("Store WhatsApp Business Number (with +91)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdateStoreWhatsapp(whatsappInput) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save WhatsApp Number")
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Order Notifications", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Notify owner when new COD orders arrive",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.preferences.orderNotificationsEnabled,
                            onCheckedChange = onSetOrderNotifications
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Customer Reviews Moderation (${uiState.reviews.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.reviews.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No customer reviews submitted yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.reviews, key = { it.reviewId }) { review ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${review.productName} (${review.rating}★)",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Switch(
                                    checked = review.isApproved,
                                    onCheckedChange = { onSetReviewApproved(review.reviewId, it) }
                                )
                                IconButton(onClick = { onDeleteReview(review.reviewId) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete review",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        Text(review.comment, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "By ${review.customerName} • ${formatTimestamp(review.createdAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
