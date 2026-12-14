package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CartItemEntity
import com.example.data.local.OrderEntity
import com.example.data.repository.StoreRepository
import com.example.ui.StoreUiState
import com.example.ui.components.MinimumOrderProgressCard
import com.example.ui.components.formatInr
import com.example.ui.i18n.LocalAppStrings
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    uiState: StoreUiState,
    onUpdateQuantity: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onProcessPickedImage: (Uri, String, (String?) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onPlaceOrder: (
        name: String,
        phone: String,
        area: String,
        address: String,
        housePhotoUri: String,
        notes: String,
        redeemPoints: Int,
        onSuccess: (OrderEntity) -> Unit
    ) -> Unit,
    onBrowseShop: () -> Unit,
    onOrderPlacedNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var customerName by rememberSaveable { mutableStateOf(uiState.preferences.customerName) }
    var customerPhone by rememberSaveable { mutableStateOf(uiState.preferences.customerPhone) }
    var deliveryArea by rememberSaveable { mutableStateOf(uiState.preferences.preferredDeliveryArea) }
    var deliveryAddress by rememberSaveable { mutableStateOf(uiState.preferences.customerAddress) }
    var housePhotoUri by rememberSaveable { mutableStateOf("") }
    var orderNotes by rememberSaveable { mutableStateOf("") }
    var redeemRewards by rememberSaveable { mutableStateOf(false) }
    var areaDropdownExpanded by rememberSaveable { mutableStateOf(false) }

    val housePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onProcessPickedImage(uri, "house_photos") { savedPath ->
                if (!savedPath.isNullOrBlank()) {
                    housePhotoUri = savedPath
                }
            }
        }
    }

    LaunchedEffect(
        uiState.preferences.customerName,
        uiState.preferences.customerPhone,
        uiState.preferences.customerAddress,
        uiState.preferences.preferredDeliveryArea,
        uiState.activeDeliveryAreas
    ) {
        if (customerName.isBlank() && uiState.preferences.customerName.isNotBlank()) {
            customerName = uiState.preferences.customerName
        }
        if (customerPhone.isBlank() && uiState.preferences.customerPhone.isNotBlank()) {
            customerPhone = uiState.preferences.customerPhone
        }
        if (deliveryAddress.isBlank() && uiState.preferences.customerAddress.isNotBlank()) {
            deliveryAddress = uiState.preferences.customerAddress
        }
        if (deliveryArea.isBlank()) {
            val preferred = uiState.preferences.preferredDeliveryArea
            val firstActive = uiState.activeDeliveryAreas.firstOrNull()?.name ?: ""
            deliveryArea = if (preferred.isNotBlank() && uiState.activeDeliveryAreas.any { it.name.equals(preferred, true) }) {
                preferred
            } else {
                firstActive
            }
        }
    }

    if (uiState.cartItems.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_cart_card")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Your Cart is Empty",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Browse Azmat Bandi Store products and add items worth at least ₹${uiState.minimumOrderInr.toInt()} to place a COD order (₹${uiState.preferences.deliveryChargeInr.toInt()} flat delivery).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onBrowseShop,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cart_browse_shop_button")
                    ) {
                        Text("Browse Store")
                    }
                }
            }
        }
        return
    }

    val totals = StoreRepository.calculateCheckoutTotals(
        subtotalInr = uiState.cartSubtotalInr,
        minimumOrderInr = uiState.minimumOrderInr,
        deliveryChargeInr = uiState.deliveryChargeInr,
        rewardBalance = uiState.preferences.rewardPointsBalance,
        requestedRedeemPoints = if (redeemRewards) uiState.preferences.rewardPointsBalance else 0
    )
    val maxRedeemablePoints = totals.maxRedeemablePoints
    val appliedPoints = totals.appliedPoints
    val deliveryCharge = totals.deliveryChargeInr
    val totalPayable = totals.totalPayableInr

    val digitsOnlyPhone = customerPhone.filter(Char::isDigit)
    val isNameValid = customerName.trim().length >= 2
    val isPhoneValid = digitsOnlyPhone.length >= 10
    val isAreaValid = deliveryArea.isNotBlank() &&
        uiState.activeDeliveryAreas.any { it.name.equals(deliveryArea.trim(), ignoreCase = true) }
    val isAddressValid = deliveryAddress.trim().length >= 6
    val isFormValid = isNameValid && isPhoneValid && isAreaValid && isAddressValid

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MinimumOrderProgressCard(
                subtotalInr = uiState.cartSubtotalInr,
                minimumOrderInr = uiState.minimumOrderInr,
                progress = uiState.minimumOrderProgress,
                isMet = uiState.isMinimumOrderMet
            )
        }

        items(uiState.cartItems, key = { it.productId }) { item ->
            CartItemRow(
                item = item,
                onIncrease = { onUpdateQuantity(item.productId, item.quantity + 1) },
                onDecrease = { onUpdateQuantity(item.productId, item.quantity - 1) },
                onRemove = { onRemoveItem(item.productId) }
            )
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Delivery & Checkout Details",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Customer Full Name *") },
                        singleLine = true,
                        isError = customerName.isNotEmpty() && !isNameValid,
                        supportingText = if (customerName.isNotEmpty() && !isNameValid) {
                            { Text("Enter at least 2 characters") }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_name_input")
                    )

                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13) },
                        label = { Text(strings.mobileNumberLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        isError = customerPhone.isNotEmpty() && !isPhoneValid,
                        supportingText = if (customerPhone.isNotEmpty() && !isPhoneValid) {
                            { Text("Enter a valid 10-digit mobile number") }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_phone_input")
                    )

                    ExposedDropdownMenuBox(
                        expanded = areaDropdownExpanded,
                        onExpandedChange = { areaDropdownExpanded = !areaDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = deliveryArea.ifBlank { "" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.selectDeliveryArea) },
                            placeholder = { Text("Choose local delivery area") },
                            isError = deliveryArea.isNotEmpty() && !isAreaValid,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaDropdownExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("checkout_area_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = areaDropdownExpanded,
                            onDismissRequest = { areaDropdownExpanded = false }
                        ) {
                            uiState.activeDeliveryAreas.forEach { area ->
                                DropdownMenuItem(
                                    text = { Text(area.name) },
                                    onClick = {
                                        deliveryArea = area.name
                                        areaDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = deliveryAddress,
                        onValueChange = { deliveryAddress = it },
                        label = { Text(strings.deliveryAddressLabel) },
                        minLines = 2,
                        maxLines = 4,
                        isError = deliveryAddress.isNotEmpty() && !isAddressValid,
                        supportingText = if (deliveryAddress.isNotEmpty() && !isAddressValid) {
                            { Text("Enter house/flat no., street & landmark") }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_address_input")
                    )

                    // Optional House / Gate Photo Upload (Zero-Permission Photo Picker)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (housePhotoUri.isNotBlank()) {
                                AsyncImage(
                                    model = housePhotoUri,
                                    contentDescription = strings.housePhotoLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.housePhotoLabel,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = if (housePhotoUri.isBlank()) "Helps our rider identify your gate quickly."
                                    else "House/gate photo attached",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    housePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("upload_house_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (housePhotoUri.isBlank()) strings.uploadHousePhoto else strings.changeHousePhoto)
                            }
                            if (housePhotoUri.isNotBlank()) {
                                IconButton(onClick = { housePhotoUri = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove house photo")
                                }
                            }
                        }
                    }

                    // Honest WhatsApp Location Share Card
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.whatsappShareTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = strings.whatsappShareNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(
                                onClick = {
                                    val digits = uiState.preferences.storeWhatsappNumber.filter(Char::isDigit)
                                    val prefill = Uri.encode(
                                        "Assalamu Alaikum / Hello Azmat Bandi Store, I am sharing my delivery location for ${customerName.ifBlank { "my order" }} (${deliveryArea.ifBlank { "Hyderabad" }}). Address: ${deliveryAddress.ifBlank { "-" }}"
                                    )
                                    val waUrl = if (digits.isNotBlank()) {
                                        "https://wa.me/$digits?text=$prefill"
                                    } else {
                                        "https://wa.me/?text=$prefill"
                                    }
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)))
                                    } catch (_: ActivityNotFoundException) {
                                        onShowMessage("WhatsApp is not installed on this device.")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("whatsapp_location_share_button")
                            ) {
                                Text(strings.whatsappShareButton)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = orderNotes,
                        onValueChange = { orderNotes = it },
                        label = { Text("Delivery Instructions (Optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_notes_input")
                    )

                    if (uiState.preferences.rewardPointsBalance > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Checkbox(
                                    checked = redeemRewards && maxRedeemablePoints > 0,
                                    onCheckedChange = { redeemRewards = it },
                                    enabled = maxRedeemablePoints > 0,
                                    modifier = Modifier.testTag("redeem_rewards_checkbox")
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Stars,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (maxRedeemablePoints > 0) {
                                        "Redeem $maxRedeemablePoints pts (Save ${formatInr(maxRedeemablePoints.toDouble())})"
                                    } else {
                                        "Available: ${uiState.preferences.rewardPointsBalance} pts (usable above ₹${uiState.minimumOrderInr.toInt()})"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // COD Only Banner
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cod_only_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.paymentMethodCodOnly,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_bill_summary_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Items Subtotal", style = MaterialTheme.typography.bodyMedium)
                                Text(formatInr(uiState.cartSubtotalInr), style = MaterialTheme.typography.bodyMedium)
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.deliveryChargeLabel, style = MaterialTheme.typography.bodyMedium)
                                Text(formatInr(deliveryCharge), style = MaterialTheme.typography.bodyMedium)
                            }

                            if (appliedPoints > 0) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Rewards Discount",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        "-${formatInr(appliedPoints.toDouble())}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }

                            HorizontalDivider()

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Total Payable (COD)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    formatInr(totalPayable),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (!uiState.isMinimumOrderMet) {
                        val shortfall = ceil(uiState.minOrderShortfallInr).toInt()
                        OutlinedButton(
                            onClick = onBrowseShop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("min_order_add_more_button")
                        ) {
                            Text("Add ₹$shortfall more to meet ₹${uiState.minimumOrderInr.toInt()} minimum")
                        }
                    } else if (!isFormValid) {
                        val missing = buildList {
                            if (!isNameValid) add("full name")
                            if (!isPhoneValid) add("10-digit mobile number")
                            if (!isAreaValid) add("delivery area")
                            if (!isAddressValid) add("complete address")
                        }
                        Text(
                            text = "Please enter ${missing.joinToString(", ")} to place your COD order.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("checkout_validation_hint")
                        )
                    }

                    Button(
                        onClick = {
                            onPlaceOrder(
                                customerName,
                                customerPhone,
                                deliveryArea,
                                deliveryAddress,
                                housePhotoUri,
                                orderNotes,
                                appliedPoints
                            ) { order ->
                                onOrderPlacedNavigate(order.orderId)
                            }
                        },
                        enabled = uiState.isMinimumOrderMet && isFormValid && !uiState.isPlacingOrder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("place_order_button")
                    ) {
                        if (uiState.isPlacingOrder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Placing COD Order...", fontWeight = FontWeight.Bold)
                        } else {
                            Text(
                                text = if (uiState.isMinimumOrderMet) {
                                    "${strings.placeOrderCod} • ${formatInr(totalPayable)}"
                                } else {
                                    strings.minOrderRequiredBtn
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItemEntity,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_item_${item.productId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (!item.productImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.productImageUrl,
                        contentDescription = item.productName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val unitLabel = if (item.unit.isNotBlank()) " • ${item.unit}" else ""
                Text(
                    text = "${formatInr(item.unitPriceInr)}$unitLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Line total: ${formatInr(item.unitPriceInr * item.quantity)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_cart_${item.productId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove item",
                        tint = MaterialTheme.colorScheme.error
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDecrease,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Decrease quantity",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "${item.quantity}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = onIncrease,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Increase quantity",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
