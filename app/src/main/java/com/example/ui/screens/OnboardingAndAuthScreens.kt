package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.IndianFormatting
import com.example.domain.Localization
import com.example.model.AppLanguage
import com.example.ui.GoogleSignInButton
import com.example.ui.components.ErrorBanner
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.theme.LocalSemanticColors

private val INDIAN_STATES = listOf(
  "Gujarat", "Maharashtra", "Rajasthan", "Delhi", "Haryana", "Madhya Pradesh",
  "Uttar Pradesh", "Karnataka", "Tamil Nadu", "Telangana", "Andhra Pradesh",
  "Punjab", "West Bengal", "Bihar", "Chhattisgarh", "Odisha", "Kerala", "Other"
)

private val BUSINESS_TYPES = listOf(
  "Fleet owner", "Owner-operator", "Transport agent", "Commission agent"
)

@Composable
fun AuthGateScreen(
  selectedLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  onAuthSuccess: () -> Unit,
  onDriverPortalSelected: () -> Unit
) {
  val strings = Localization.strings(selectedLanguage)
  var authError by remember { mutableStateOf<String?>(null) }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing
  ) { innerPadding ->
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(20.dp)
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.widthIn(max = 520.dp)
      ) {
        // S-01 Brand Header
        Surface(
          color = MaterialTheme.colorScheme.primary,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary)
            ) {
              Icon(
                imageVector = Icons.Filled.LocalShipping,
                contentDescription = "TruckKhata Logo",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
              )
            }
            Spacer(Modifier.height(12.dp))
            Text(
              text = "TruckKhata",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = strings.appTagline,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.secondaryContainer
            )
          }
        }

        // S-02 Language Selection Cards
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(Icons.Filled.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Choose Language / भाषा चुनें / ભાષા પસંદ કરો",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          AppLanguage.entries.forEach { lang ->
            val selected = lang == selectedLanguage
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
              ),
              border = BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectLanguage(lang) }
                .testTag("lang_card_${lang.code}")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(lang.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(lang.greeting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                }
              }
            }
          }
        }

        if (authError != null) {
          ErrorBanner(message = authError!!, onDismiss = { authError = null })
        }

        // S-03 Google Sign-In
        GoogleSignInButton(
          label = strings.signInGoogle,
          onAuthSuccess = onAuthSuccess,
          onAuthError = { authError = it }
        )

        OutlinedButton(
          onClick = onDriverPortalSelected,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("driver_mode_login_hint")
        ) {
          Icon(Icons.Filled.DirectionsCar, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("I am a Driver (Sign in & switch to Driver Mode)")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessSetupScreen(
  defaultOwnerName: String,
  isSaving: Boolean,
  onSaveBusiness: (
    ownerName: String,
    businessName: String,
    city: String,
    state: String,
    businessType: String,
    gstin: String,
    pan: String,
    address: String,
    biltyPrefix: String
  ) -> Unit,
  modifier: Modifier = Modifier
) {
  var ownerName by remember { mutableStateOf(defaultOwnerName) }
  var businessName by remember { mutableStateOf("") }
  var city by remember { mutableStateOf("") }
  var state by remember { mutableStateOf("Gujarat") }
  var businessType by remember { mutableStateOf("Fleet owner") }
  var gstin by remember { mutableStateOf("") }
  var pan by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var biltyPrefix by remember { mutableStateOf("PR") }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var showStateMenu by remember { mutableStateOf(false) }
  var showTypeMenu by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing
  ) { innerPadding ->
    Column(
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(20.dp)
    ) {
      Text(
        text = "Business Setup (S-05 / S-06)",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary
      )
      Text(
        text = "Set up your transport firm to start tracking trips, bilty, and khata.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (errorMsg != null) {
        ErrorBanner(message = errorMsg!!, onDismiss = { errorMsg = null })
      }

      RequiredFieldLabel("Owner Full Name")
      OutlinedTextField(
        value = ownerName,
        onValueChange = { ownerName = it },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("setup_owner_name")
      )

      RequiredFieldLabel("Business / Transport Name")
      OutlinedTextField(
        value = businessName,
        onValueChange = { businessName = it },
        placeholder = { Text("e.g., Patel Roadlines") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("setup_business_name")
      )

      RequiredFieldLabel("City")
      OutlinedTextField(
        value = city,
        onValueChange = { city = it },
        placeholder = { Text("e.g., Morbi") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("setup_city")
      )

      RequiredFieldLabel("State")
      ExposedDropdownMenuBox(expanded = showStateMenu, onExpandedChange = { showStateMenu = it }) {
        OutlinedTextField(
          value = state,
          onValueChange = {},
          readOnly = true,
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showStateMenu) },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = showStateMenu, onDismissRequest = { showStateMenu = false }) {
          INDIAN_STATES.forEach { st ->
            DropdownMenuItem(text = { Text(st) }, onClick = { state = st; showStateMenu = false })
          }
        }
      }

      RequiredFieldLabel("Business Type", required = false)
      ExposedDropdownMenuBox(expanded = showTypeMenu, onExpandedChange = { showTypeMenu = it }) {
        OutlinedTextField(
          value = businessType,
          onValueChange = {},
          readOnly = true,
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showTypeMenu) },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = showTypeMenu, onDismissRequest = { showTypeMenu = false }) {
          BUSINESS_TYPES.forEach { tp ->
            DropdownMenuItem(text = { Text(tp) }, onClick = { businessType = tp; showTypeMenu = false })
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
          RequiredFieldLabel("Bilty Prefix", required = false)
          OutlinedTextField(
            value = biltyPrefix,
            onValueChange = { biltyPrefix = it.take(8).uppercase() },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
        }
        Column(modifier = Modifier.weight(1.4f)) {
          RequiredFieldLabel("GSTIN (Optional)", required = false)
          OutlinedTextField(
            value = gstin,
            onValueChange = { gstin = it.take(15).uppercase() },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
        }
      }

      OutlinedTextField(
        value = pan,
        onValueChange = { pan = it.take(10).uppercase() },
        label = { Text("PAN (Optional)") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      OutlinedTextField(
        value = address,
        onValueChange = { address = it },
        label = { Text("Office Address (Optional)") },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      Button(
        onClick = {
          when {
            ownerName.trim().length < 2 -> errorMsg = "Please enter your name (min 2 characters)."
            businessName.trim().length < 2 -> errorMsg = "Please enter business name (min 2 characters)."
            city.trim().isEmpty() -> errorMsg = "Please enter city."
            !IndianFormatting.isValidGstin(gstin) -> errorMsg = "GSTIN must be valid 15-character format."
            else -> onSaveBusiness(
              ownerName, businessName, city, state, businessType, gstin, pan, address, biltyPrefix
            )
          }
        },
        enabled = !isSaving,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.secondary,
          contentColor = MaterialTheme.colorScheme.onSecondary
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("save_business_button")
      ) {
        if (isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        } else {
          Text("Save & Start TruckKhata", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun PinLockScreen(
  expectedPin: String,
  onUnlocked: () -> Unit,
  onForgotReset: () -> Unit
) {
  var pin by remember { mutableStateOf("") }
  var wrong by remember { mutableStateOf(false) }

  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(24.dp)
  ) {
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth()
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(24.dp)
      ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
        Text("Enter 4-Digit App PIN", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
          value = pin,
          onValueChange = {
            if (it.length <= 4 && it.all(Char::isDigit)) {
              pin = it
              wrong = false
              if (it.length == 4) {
                if (it == expectedPin) onUnlocked() else wrong = true
              }
            }
          },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          isError = wrong,
          supportingText = { if (wrong) Text("Incorrect PIN", color = LocalSemanticColors.current.danger) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("pin_lock_input")
        )
        TextButton(onClick = onForgotReset) {
          Text("Forgot PIN? Unlock via Google session")
        }
      }
    }
  }
}
