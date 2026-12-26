package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.data.CalculationRepository
import com.example.domain.ThemeMode
import com.example.domain.UiState
import com.example.ui.CalculatorScreen
import com.example.ui.theme.CalculatorTheme
import com.example.viewmodel.CalculatorViewModel
import com.example.viewmodel.CloudSyncViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CalculatorAppRoot()
        }
    }
}

@Composable
private fun CalculatorAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val calculatorViewModel: CalculatorViewModel = viewModel()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        val credentialManager = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
        )
    }

    val signedInMsg = context.getString(R.string.account_signed_in_toast)
    val signedOutMsg = context.getString(R.string.account_signed_out_toast)
    val copiedMsg = context.getString(R.string.history_copied_message)
    val recalledMsg = context.getString(R.string.history_recalled_message)

    CalculatorTheme(themeMode = themeMode) {
        val user = currentUser
        if (user == null) {
            // Unauthenticated guest session: zero Firestore reads, writes, or listeners.
            GuestCalculatorHost(
                calculatorViewModel = calculatorViewModel,
                themeMode = themeMode,
                snackbarHostState = snackbarHostState,
                onThemeModeSelected = { themeMode = it },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    scope.launch { snackbarHostState.showSnackbar(signedInMsg) }
                },
                onAuthError = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onCopyFeedback = {
                    scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                },
                onRecalledFeedback = {
                    scope.launch { snackbarHostState.showSnackbar(recalledMsg) }
                },
            )
        } else {
            // Authenticated session: key both composition and ViewModel by uid so switching
            // accounts tears down old Firestore listeners cleanly.
            val uid = user.uid
            key(uid) {
                SignedInCalculatorHost(
                    user = user,
                    calculatorViewModel = calculatorViewModel,
                    themeMode = themeMode,
                    snackbarHostState = snackbarHostState,
                    onThemeModeUpdated = { themeMode = it },
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        scope.launch { snackbarHostState.showSnackbar(signedInMsg) }
                    },
                    onAuthError = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onSignedOut = {
                        currentUser = null
                        scope.launch { snackbarHostState.showSnackbar(signedOutMsg) }
                    },
                    onCopyFeedback = {
                        scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                    },
                    onRecalledFeedback = {
                        scope.launch { snackbarHostState.showSnackbar(recalledMsg) }
                    },
                )
            }
        }
    }
}

@Composable
private fun GuestCalculatorHost(
    calculatorViewModel: CalculatorViewModel,
    themeMode: ThemeMode,
    snackbarHostState: SnackbarHostState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onCopyFeedback: () -> Unit,
    onRecalledFeedback: () -> Unit,
) {
    val uiState by calculatorViewModel.uiState.collectAsStateWithLifecycle()

    CalculatorScreen(
        uiState = uiState,
        currentUser = null,
        themeMode = themeMode,
        historyState = UiState.Success(uiState.sessionHistory),
        snackbarHostState = snackbarHostState,
        onDigit = calculatorViewModel::onDigit,
        onOperator = calculatorViewModel::onOperator,
        onParenthesis = calculatorViewModel::onParenthesis,
        onPercent = calculatorViewModel::onPercent,
        onConstant = calculatorViewModel::onConstant,
        onFunction = calculatorViewModel::onFunction,
        onPower = calculatorViewModel::onPower,
        onFactorial = calculatorViewModel::onFactorial,
        onSquare = calculatorViewModel::onSquare,
        onBackspace = calculatorViewModel::onBackspace,
        onClear = calculatorViewModel::onClear,
        onEquals = { calculatorViewModel.onEquals() },
        onToggleAngleMode = { calculatorViewModel.toggleAngleMode() },
        onToggleScientificExpanded = calculatorViewModel::toggleScientificExpanded,
        onToggleInverseMode = calculatorViewModel::toggleInverseMode,
        onRecallExpression = {
            calculatorViewModel.recallExpression(it)
            onRecalledFeedback()
        },
        onRecallResult = {
            calculatorViewModel.recallResult(it)
            onRecalledFeedback()
        },
        onDeleteHistoryItem = calculatorViewModel::deleteSessionHistoryItem,
        onUpdateHistoryNote = calculatorViewModel::updateSessionHistoryNote,
        onClearHistory = calculatorViewModel::clearSessionHistory,
        onThemeModeSelected = onThemeModeSelected,
        onAuthSuccess = onAuthSuccess,
        onAuthError = onAuthError,
        onSignedOut = {},
        onCopyFeedback = onCopyFeedback,
    )
}

@Composable
private fun SignedInCalculatorHost(
    user: FirebaseUser,
    calculatorViewModel: CalculatorViewModel,
    themeMode: ThemeMode,
    snackbarHostState: SnackbarHostState,
    onThemeModeUpdated: (ThemeMode) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onSignedOut: () -> Unit,
    onCopyFeedback: () -> Unit,
    onRecalledFeedback: () -> Unit,
) {
    val uid = user.uid
    val cloudViewModel: CloudSyncViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CloudSyncViewModel(CalculationRepository(db), uid)
            }
        },
    )

    val uiState by calculatorViewModel.uiState.collectAsStateWithLifecycle()
    val historyState by cloudViewModel.historyState.collectAsStateWithLifecycle()
    val prefs by cloudViewModel.preferencesState.collectAsStateWithLifecycle()

    LaunchedEffect(prefs) {
        prefs?.let { syncedPrefs ->
            onThemeModeUpdated(syncedPrefs.parsedThemeMode)
            calculatorViewModel.setAngleMode(syncedPrefs.parsedAngleMode)
        }
    }

    LaunchedEffect(cloudViewModel) {
        cloudViewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    CalculatorScreen(
        uiState = uiState,
        currentUser = user,
        themeMode = themeMode,
        historyState = historyState,
        snackbarHostState = snackbarHostState,
        onDigit = calculatorViewModel::onDigit,
        onOperator = calculatorViewModel::onOperator,
        onParenthesis = calculatorViewModel::onParenthesis,
        onPercent = calculatorViewModel::onPercent,
        onConstant = calculatorViewModel::onConstant,
        onFunction = calculatorViewModel::onFunction,
        onPower = calculatorViewModel::onPower,
        onFactorial = calculatorViewModel::onFactorial,
        onSquare = calculatorViewModel::onSquare,
        onBackspace = calculatorViewModel::onBackspace,
        onClear = calculatorViewModel::onClear,
        onEquals = {
            calculatorViewModel.onEquals()?.let { evaluated ->
                cloudViewModel.recordCalculation(
                    expression = evaluated.expression,
                    result = evaluated.result,
                    angleMode = evaluated.angleMode,
                )
            }
        },
        onToggleAngleMode = {
            val nextMode = calculatorViewModel.toggleAngleMode()
            cloudViewModel.savePreferences(themeMode, nextMode)
        },
        onToggleScientificExpanded = calculatorViewModel::toggleScientificExpanded,
        onToggleInverseMode = calculatorViewModel::toggleInverseMode,
        onRecallExpression = {
            calculatorViewModel.recallExpression(it)
            onRecalledFeedback()
        },
        onRecallResult = {
            calculatorViewModel.recallResult(it)
            onRecalledFeedback()
        },
        onDeleteHistoryItem = cloudViewModel::deleteCalculation,
        onUpdateHistoryNote = cloudViewModel::updateNote,
        onClearHistory = cloudViewModel::clearAllHistory,
        onThemeModeSelected = { selected ->
            onThemeModeUpdated(selected)
            cloudViewModel.savePreferences(selected, uiState.angleMode)
        },
        onAuthSuccess = onAuthSuccess,
        onAuthError = onAuthError,
        onSignedOut = onSignedOut,
        onCopyFeedback = onCopyFeedback,
    )
}
