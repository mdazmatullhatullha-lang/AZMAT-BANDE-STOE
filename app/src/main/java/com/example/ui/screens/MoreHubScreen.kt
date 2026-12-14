package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.StoreUiState
import com.example.ui.components.DiagnosticReportCard
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreHubScreen(
    uiState: StoreUiState,
    initialTab: Int = 0,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSignInOrRegister: (
        name: String,
        email: String,
        phone: String,
        address: String,
        password: String,
        isRegister: Boolean,
        onComplete: (Boolean, String) -> Unit
    ) -> Unit,
    onUpdateDeliveryDetails: (phone: String, address: String, area: String) -> Unit,
    onSignOut: () -> Unit,
    onClearCustomerProfileData: () -> Unit,
    onSubmitDemand: (
        itemName: String,
        categoryName: String,
        preferredPrice: Double?,
        quantityNote: String,
        details: String,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onSyncRewards: () -> Unit,
    onUpdateBackendUrl: (String) -> Unit,
    onTestConnection: () -> Unit,
    onSyncCatalog: () -> Unit,
    onSetupAdminPin: (String, (Boolean) -> Unit) -> Unit,
    onUnlockAdminWithPin: (String, (Boolean) -> Unit) -> Unit,
    onLockAdmin: () -> Unit,
    onSaveCategory: (String?, String, (Boolean) -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveProduct: (String?, String, String, String, String, Double, Double?, String, String?, Boolean, (Boolean) -> Unit) -> Unit,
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
    val strings = LocalAppStrings.current
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf(
        strings.tabAccount,
        strings.tabDemand,
        strings.tabRewards,
        strings.tabAdmin,
        strings.tabBackend
    )

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab.coerceIn(0, tabs.lastIndex),
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("more_tab_$index")
                )
            }
        }

        when (selectedTab) {
            0 -> CustomerAccountTab(
                uiState = uiState,
                onLanguageSelected = onLanguageSelected,
                onSignInOrRegister = onSignInOrRegister,
                onUpdateDeliveryDetails = onUpdateDeliveryDetails,
                onSignOut = onSignOut,
                onClearCustomerProfileData = onClearCustomerProfileData
            )
            1 -> CustomerDemandTab(
                uiState = uiState,
                onSubmitDemand = onSubmitDemand
            )
            2 -> RewardsTab(
                uiState = uiState,
                onSyncRewards = onSyncRewards
            )
            3 -> AdminDashboardScreen(
                uiState = uiState,
                onSetupAdminPin = onSetupAdminPin,
                onUnlockAdminWithPin = onUnlockAdminWithPin,
                onLockAdmin = onLockAdmin,
                onSaveCategory = onSaveCategory,
                onDeleteCategory = onDeleteCategory,
                onSaveProduct = onSaveProduct,
                onToggleProductStock = onToggleProductStock,
                onDeleteProduct = onDeleteProduct,
                onUpdateOrderStatus = onUpdateOrderStatus,
                onAddDeliveryArea = onAddDeliveryArea,
                onToggleDeliveryArea = onToggleDeliveryArea,
                onDeleteDeliveryArea = onDeleteDeliveryArea,
                onSetReviewApproved = onSetReviewApproved,
                onDeleteReview = onDeleteReview,
                onUpdateStoreWhatsapp = onUpdateStoreWhatsapp,
                onSetOrderNotifications = onSetOrderNotifications,
                onProcessPickedImage = onProcessPickedImage
            )
            else -> BackendSettingsTab(
                uiState = uiState,
                onUpdateBackendUrl = onUpdateBackendUrl,
                onTestConnection = onTestConnection,
                onSyncCatalog = onSyncCatalog
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CustomerAccountTab(
    uiState: StoreUiState,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSignInOrRegister: (String, String, String, String, String, Boolean, (Boolean, String) -> Unit) -> Unit,
    onUpdateDeliveryDetails: (String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onClearCustomerProfileData: () -> Unit
) {
    val strings = LocalAppStrings.current
    val prefs = uiState.preferences
    var isRegisterMode by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showDeleteProfileDialog by remember { mutableStateOf(false) }

    var editPhone by rememberSaveable(prefs.customerPhone) { mutableStateOf(prefs.customerPhone) }
    var editAddress by rememberSaveable(prefs.customerAddress) { mutableStateOf(prefs.customerAddress) }
    var editArea by rememberSaveable(prefs.preferredDeliveryArea) { mutableStateOf(prefs.preferredDeliveryArea) }
    var areaExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Multi-language selector card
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.languageLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = uiState.currentLanguage == lang,
                                onClick = { onLanguageSelected(lang) },
                                label = { Text(lang.nativeLabel) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }
        }

        if (prefs.isSignedIn) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = prefs.customerName.ifBlank { "Customer" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = prefs.customerEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sign Out")
                            }
                        }

                        HorizontalDivider()

                        OutlinedTextField(
                            value = editPhone,
                            onValueChange = { editPhone = it.take(13) },
                            label = { Text("Saved Phone") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        ExposedDropdownMenuBox(
                            expanded = areaExpanded,
                            onExpandedChange = { areaExpanded = !areaExpanded }
                        ) {
                            OutlinedTextField(
                                value = editArea,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Preferred Delivery Area") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = areaExpanded,
                                onDismissRequest = { areaExpanded = false }
                            ) {
                                uiState.activeDeliveryAreas.forEach { area ->
                                    DropdownMenuItem(
                                        text = { Text(area.name) },
                                        onClick = {
                                            editArea = area.name
                                            areaExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = editAddress,
                            onValueChange = { editAddress = it },
                            label = { Text("Saved Delivery Address") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onUpdateDeliveryDetails(editPhone, editAddress, editArea) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_delivery_profile_button")
                        ) {
                            Text("Update Delivery Details")
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isRegisterMode) "Create Customer Account" else "Customer Sign In",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sign in to sync your customer profile, saved delivery address, rewards, and orders with Azmat Bandi Store.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Full Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_name_input")
                            )
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_email_input")
                        )

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it.take(13) },
                                label = { Text("Mobile Number") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_phone_input")
                            )
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text("Delivery Address") },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_address_input")
                            )
                        }

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_password_input")
                        )

                        if (!uiState.authErrorMessage.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_error_banner")
                            ) {
                                Text(
                                    text = uiState.authErrorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onSignInOrRegister(
                                    name,
                                    email,
                                    phone,
                                    address,
                                    password,
                                    isRegisterMode
                                ) { _, _ -> }
                            },
                            enabled = !uiState.isAuthenticating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_submit_button")
                        ) {
                            if (uiState.isAuthenticating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isRegisterMode) "Creating Account..." else "Signing In...")
                            } else {
                                Text(if (isRegisterMode) "Create Account" else "Sign In")
                            }
                        }

                        TextButton(
                            onClick = { isRegisterMode = !isRegisterMode },
                            enabled = !uiState.isAuthenticating,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                if (isRegisterMode) "Already have an account? Sign In"
                                else "New customer? Create Account"
                            )
                        }
                    }
                }
            }
        }

        // Privacy & Data Control card for Play Data Safety compliance
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("privacy_data_control_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Customer Privacy & Data Control",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "• Data used only for local delivery & order updates: Name, mobile number, delivery area/address, and optional house/gate photo selected via Android Photo Picker.\n" +
                            "• Cash on Delivery (COD) only: No bank, card, or UPI credentials are collected.\n" +
                            "• Security: HTTPS-only API transport; customer session tokens and profile preferences are excluded from unencrypted device backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showDeleteProfileDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_saved_profile_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Saved Profile Data")
                    }
                }
            }
        }
    }

    if (showDeleteProfileDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteProfileDialog = false },
            title = { Text("Delete Saved Profile Data?") },
            text = {
                Text("This clears your saved name, email, phone number, delivery address, and session token from this device. Your store catalog, local delivery areas, and past orders remain intact.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearCustomerProfileData()
                        showDeleteProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_profile_button")
                ) {
                    Text("Delete Profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteProfileDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CustomerDemandTab(
    uiState: StoreUiState,
    onSubmitDemand: (String, String, Double?, String, String, (Boolean) -> Unit) -> Unit
) {
    var itemName by rememberSaveable { mutableStateOf("") }
    var categoryName by rememberSaveable { mutableStateOf("") }
    var preferredPrice by rememberSaveable { mutableStateOf("") }
    var quantityNote by rememberSaveable { mutableStateOf("") }
    var details by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Customer Demand Request",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Need a product or brand not currently listed? Submit a demand request directly to Azmat Bandi Store.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("Requested Product Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("demand_item_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = categoryName,
                            onValueChange = { categoryName = it },
                            label = { Text("Category") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = preferredPrice,
                            onValueChange = { preferredPrice = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Target ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    OutlinedTextField(
                        value = quantityNote,
                        onValueChange = { quantityNote = it },
                        label = { Text("Pack Size / Quantity (e.g. 5 kg, 2 packs)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Additional Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSubmitDemand(
                                itemName,
                                categoryName,
                                preferredPrice.toDoubleOrNull(),
                                quantityNote,
                                details
                            ) { ok ->
                                if (ok) {
                                    itemName = ""
                                    categoryName = ""
                                    preferredPrice = ""
                                    quantityNote = ""
                                    details = ""
                                }
                            }
                        },
                        enabled = itemName.trim().length >= 2 && !uiState.isSubmittingDemand,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_demand_button")
                    ) {
                        if (uiState.isSubmittingDemand) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Submitting...")
                        } else {
                            Text("Submit Demand Request")
                        }
                    }
                }
            }
        }

        if (uiState.demandRequests.isNotEmpty()) {
            item {
                Text(
                    text = "Submitted Requests (${uiState.demandRequests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(uiState.demandRequests, key = { it.requestId }) { req ->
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
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = req.itemName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = if (req.syncedWithBackend) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = CircleShape
                            ) {
                                Text(
                                    text = req.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        val meta = listOfNotNull(
                            req.categoryName.takeIf { it.isNotBlank() },
                            req.quantityNote.takeIf { it.isNotBlank() },
                            req.preferredPriceInr?.let { "Target ${formatInr(it)}" }
                        ).joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${req.requestId} • ${formatTimestamp(req.createdAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardsTab(
    uiState: StoreUiState,
    onSyncRewards: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rewards_balance_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Stars,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Store Rewards",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        FilledTonalButton(
                            onClick = onSyncRewards,
                            enabled = !uiState.isSyncingRewards,
                            modifier = Modifier.testTag("sync_rewards_button")
                        ) {
                            if (uiState.isSyncingRewards) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Syncing...")
                            } else {
                                Text("Sync")
                            }
                        }
                    }

                    Text(
                        text = "${uiState.preferences.rewardPointsBalance} Points",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = "Redeemable value: ${formatInr(uiState.preferences.rewardPointsBalance.toDouble())} • Earn 1 pt per ₹50 ordered above the ₹150 minimum.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        if (uiState.rewardTransactions.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No reward transactions yet. Place a COD order or sync with your customer account.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            item {
                Text(
                    text = "Points History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(uiState.rewardTransactions, key = { it.txId }) { tx ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatTimestamp(tx.createdAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (tx.pointsDelta >= 0) "+${tx.pointsDelta} pts" else "${tx.pointsDelta} pts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (tx.pointsDelta >= 0) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackendSettingsTab(
    uiState: StoreUiState,
    onUpdateBackendUrl: (String) -> Unit,
    onTestConnection: () -> Unit,
    onSyncCatalog: () -> Unit
) {
    var urlInput by rememberSaveable(uiState.preferences.backendBaseUrl) {
        mutableStateOf(uiState.preferences.backendBaseUrl)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Backend & API Configuration",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Configure the HTTPS base URL for Azmat Bandi Store REST endpoints (/api/store/config, /api/catalog, /api/orders, /api/customers, /api/demands, /api/rewards).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Store Backend HTTPS URL") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backend_url_input")
                    )

                    Button(
                        onClick = { onUpdateBackendUrl(urlInput) },
                        enabled = urlInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_backend_url_button")
                    ) {
                        Text("Save Backend URL")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = onTestConnection,
                            enabled = !uiState.isTestingConnection,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_test_connection_button")
                        ) {
                            Icon(Icons.Rounded.WifiFind, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uiState.isTestingConnection) "Testing..." else "Test API")
                        }
                        FilledTonalButton(
                            onClick = onSyncCatalog,
                            enabled = !uiState.isSyncing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_sync_catalog_button")
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uiState.isSyncing) "Syncing..." else "Sync Now")
                        }
                    }

                    uiState.diagnosticReport?.let { report ->
                        DiagnosticReportCard(report = report)
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Database Persistence & Play AAB Info",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Room SQLite v2 (Non-Destructive MIGRATION_1_2): Preserves all categories, products, orders, cart, wishlist, demands, rewards, reviews & ${uiState.deliveryAreas.size} delivery areas across app restarts/upgrades.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()
                    Text(
                        text = "Application ID: ${BuildConfig.APPLICATION_ID}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • Debug: ${BuildConfig.DEBUG}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Store Rules: Min Order ₹${uiState.minimumOrderInr.toInt()} • Delivery ₹${uiState.preferences.deliveryChargeInr.toInt()} • Cash on Delivery Only",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
