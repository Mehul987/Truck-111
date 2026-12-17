package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AuthAndBusinessRepository
import com.example.data.FleetMasterRepository
import com.example.data.LocalAppSettings
import com.example.data.PreferencesManager
import com.example.data.TripAndMoneyRepository
import com.example.model.UiState
import com.example.ui.attemptAutoSignIn
import com.example.ui.authStateFlow
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GreenToastBanner
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.navigation.OwnerAppShell
import com.example.ui.onGoogleSignInClicked
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.BusinessSetupScreen
import com.example.ui.screens.DriverModeScaffold
import com.example.ui.screens.PinLockScreen
import com.example.ui.signOutUser
import com.example.ui.theme.TruckKhataTheme
import com.example.viewmodel.FleetViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      TruckKhataAppRoot()
    }
  }
}

@Composable
private fun TruckKhataAppRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val prefs = remember(context) { PreferencesManager(context) }
  val localSettings by prefs.settingsFlow.collectAsStateWithLifecycle(initialValue = LocalAppSettings())
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
  var autoSignInDone by remember { mutableStateOf(Firebase.auth.currentUser != null) }

  LaunchedEffect(Unit) {
    Firebase.auth.authStateFlow().collect { user ->
      currentUser = user
    }
  }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        currentUser = Firebase.auth.currentUser
        autoSignInDone = true
      },
      onUnauthenticated = { autoSignInDone = true },
      scope = this
    )
  }

  TruckKhataTheme(
    language = localSettings.language,
    largeText = localSettings.largeText
  ) {
    val signedInUser = currentUser
    if (signedInUser == null) {
      if (!autoSignInDone) {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { pad ->
          Box(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            SkeletonListPlaceholder(count = 4)
          }
        }
      } else {
        var authHintError by remember { mutableStateOf<String?>(null) }
        Box(modifier = Modifier.fillMaxSize()) {
          AuthGateScreen(
            selectedLanguage = localSettings.language,
            onSelectLanguage = { lang -> scope.launch { prefs.setLanguage(lang) } },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onDriverPortalSelected = {
              scope.launch { prefs.setActiveMode("DRIVER") }
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onAuthError = { authHintError = it },
                scope = scope
              )
            }
          )
          if (authHintError != null) {
            ErrorBanner(
              message = authHintError!!,
              onDismiss = { authHintError = null },
              modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
            )
          }
        }
      }
    } else {
      key(signedInUser.uid) {
        val vm: FleetViewModel = viewModel(
          key = signedInUser.uid,
          factory = viewModelFactory {
            initializer {
              FleetViewModel(
                authRepo = AuthAndBusinessRepository(context),
                masterRepo = FleetMasterRepository(context),
                opsRepo = TripAndMoneyRepository(context),
                prefs = prefs,
                currentUserId = signedInUser.uid
              )
            }
          }
        )

        LaunchedEffect(signedInUser.uid) {
          vm.ensureSignedInProfile(
            displayName = signedInUser.displayName.orEmpty(),
            email = signedInUser.email
          )
        }

        val fleetState by vm.fleetState.collectAsStateWithLifecycle()
        val dateRange by vm.dateRangePreset.collectAsStateWithLifecycle()
        val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
        val errorBanner by vm.errorBanner.collectAsStateWithLifecycle()
        val isSaving by vm.isSaving.collectAsStateWithLifecycle()
        var pinUnlocked by remember(signedInUser.uid) { mutableStateOf(false) }

        if (localSettings.pinCode.length == 4 && !pinUnlocked) {
          PinLockScreen(
            expectedPin = localSettings.pinCode,
            onUnlocked = { pinUnlocked = true },
            onForgotReset = {
              vm.setPinCode("")
              pinUnlocked = true
            }
          )
        } else {
          when (val state = fleetState) {
            is UiState.Loading -> {
              Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { pad ->
                Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
                  SkeletonListPlaceholder(count = 5)
                }
              }
            }

            is UiState.Error -> {
              Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { pad ->
                Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
                  ErrorBanner(
                    message = state.message,
                    onRetry = {
                      vm.ensureSignedInProfile(
                        displayName = signedInUser.displayName.orEmpty(),
                        email = signedInUser.email
                      )
                    },
                    onDismiss = {
                      signOutUser(credentialManager, scope) { currentUser = null }
                    }
                  )
                }
              }
            }

            is UiState.Success -> {
              val bundle = state.data
              if (bundle.activeBusiness == null) {
                Box(modifier = Modifier.fillMaxSize()) {
                  BusinessSetupScreen(
                    defaultOwnerName = bundle.userProfile?.name ?: signedInUser.displayName.orEmpty(),
                    isSaving = isSaving,
                    onSaveBusiness = { ownerName, businessName, city, stateName, businessType, gstin, pan, address, biltyPrefix ->
                      vm.createBusiness(
                        ownerName = ownerName,
                        businessName = businessName,
                        city = city,
                        state = stateName,
                        businessType = businessType,
                        gstin = gstin,
                        pan = pan,
                        address = address,
                        biltyPrefix = biltyPrefix,
                        fyStartMonth = 4L
                      )
                    }
                  )
                  if (errorBanner != null) {
                    ErrorBanner(
                      message = errorBanner!!,
                      onDismiss = vm::clearError,
                      modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp)
                    )
                  }
                }
              } else if (localSettings.activeMode == "DRIVER") {
                Box(modifier = Modifier.fillMaxSize()) {
                  DriverModeScaffold(
                    bundle = bundle,
                    language = localSettings.language,
                    isSaving = isSaving,
                    onSelectLanguage = vm::setLanguage,
                    onSwitchToOwnerMode = { vm.setActiveMode("OWNER") },
                    onSaveFuel = { entry, onDone -> vm.addFuelEntry(bundle, entry, onDone) },
                    onSaveExpense = { exp, onDone -> vm.addExpense(bundle, exp, onDone) },
                    onUpdateStage = { tId, st, delayed ->
                      vm.updateTripStage(bundle.activeBusiness, tId, st, delayed)
                    },
                    onDeliverPod = { t, endOdo, sq, sp, dq, dp, dd, dc, pod, rn, rp ->
                      vm.deliverTripWithPod(bundle.activeBusiness, t, endOdo, sq, sp, dq, dp, dd, dc, pod, rn, rp)
                    },
                    onShowToast = vm::showToast
                  )
                  if (errorBanner != null) {
                    ErrorBanner(
                      message = errorBanner!!,
                      onDismiss = vm::clearError,
                      modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(12.dp)
                    )
                  }
                  GreenToastBanner(
                    message = toastMessage,
                    onDismiss = vm::clearToast,
                    modifier = Modifier.align(Alignment.BottomCenter)
                  )
                }
              } else {
                OwnerAppShell(
                  bundle = bundle,
                  localSettings = localSettings,
                  dateRange = dateRange,
                  isSaving = isSaving,
                  toastMessage = toastMessage,
                  errorBanner = errorBanner,
                  viewModel = vm,
                  onSignOut = {
                    signOutUser(credentialManager, scope) { currentUser = null }
                  }
                )
              }
            }
          }
        }
      }
    }
  }
}
