package com.example.splitwiseapp.ui.user

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.splitwiseapp.data.SplitwiseRepositoryImpl
import com.example.splitwiseapp.data.local.DatabaseProvider
import com.example.splitwiseapp.domain.model.BilateralSettlement
import com.example.splitwiseapp.domain.model.Group
import com.example.splitwiseapp.domain.model.User
import com.example.splitwiseapp.domain.repository.SplitwiseRepository
import com.example.splitwiseapp.domain.usecase.GetBilateralSettlementsUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.util.Locale

// --- ViewModel ---
class UserDetailsViewModel(
    private val groupId: String,
    private val userId: String,
    private val repository: SplitwiseRepository,
    private val getBilateralSettlementsUseCase: GetBilateralSettlementsUseCase = GetBilateralSettlementsUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow<UserDetailsUiState>(UserDetailsUiState.Loading)
    val uiState: StateFlow<UserDetailsUiState> = _uiState.asStateFlow()

    init {
        loadUserDetails()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadUserDetails() {
        combine(
            repository.getUserById(userId),
            repository.getGroupById(groupId)
        ) { user, group ->
            Pair(user, group)
        }.flatMapLatest { pair ->
            val user = pair.first
            val group = pair.second
            if (user == null || group == null) {
                flowOf(UserDetailsUiState.Error("User or group not found"))
            } else {
                val nonNullUser: User = user
                val nonNullGroup: Group = group
                val usersFlow = repository.getUsersByIds(nonNullGroup.memberIds)
                val expensesFlow = repository.getExpensesByGroup(groupId)
                combine(usersFlow, expensesFlow) { users, expenses ->
                    val settlements = getBilateralSettlementsUseCase(userId, users, expenses)
                    val totalNetBalance = settlements.sumOf { it.amount }
                    UserDetailsUiState.Success(nonNullUser, settlements, totalNetBalance)
                }
            }
        }.onEach { state -> _uiState.value = state }
         .catch { err -> _uiState.value = UserDetailsUiState.Error(err.message ?: "Unknown error") }
         .launchIn(viewModelScope)
    }
}

sealed interface UserDetailsUiState {
    object Loading : UserDetailsUiState
    data class Error(val message: String) : UserDetailsUiState
    data class Success(
        val user: User,
        val settlements: List<BilateralSettlement>,
        val totalNetBalance: Double
    ) : UserDetailsUiState
}

// --- UI Components ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailsScreen(
    groupId: String,
    userId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val viewModel: UserDetailsViewModel = viewModel(key = "$groupId-$userId") {
        UserDetailsViewModel(groupId, userId, SplitwiseRepositoryImpl(DatabaseProvider.getDatabase(context)))
    }
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (val state = uiState) {
                            is UserDetailsUiState.Success -> "${state.user.name}'s Settlements"
                            else -> "User Details"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            when (val state = uiState) {
                is UserDetailsUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UserDetailsUiState.Error -> {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is UserDetailsUiState.Success -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // User Summary Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (state.totalNetBalance >= 0) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "Overall Net Balance",
                                    fontSize = 14.sp,
                                    color = if (state.totalNetBalance >= 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    }
                                )
                                val textPrefix = if (state.totalNetBalance > 0.005) "+" else ""
                                Text(
                                    String.format(Locale.getDefault(), "%s$%.2f", textPrefix, state.totalNetBalance),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.totalNetBalance >= 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Bilateral Settlements",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(bottom = 12.dp),
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        if (state.settlements.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No other members in group", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(state.settlements) { settlement ->
                                    BilateralSettlementCard(
                                        targetUserName = state.user.name,
                                        settlement = settlement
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

@Composable
fun BilateralSettlementCard(
    targetUserName: String,
    settlement: BilateralSettlement
) {
    val greenColor = MaterialTheme.colorScheme.primary
    val redColor = MaterialTheme.colorScheme.error
    val grayColor = MaterialTheme.colorScheme.outline

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = settlement.otherUser.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = settlement.otherUser.email,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                val absAmount = kotlin.math.abs(settlement.amount)
                if (settlement.amount > 0.005) {
                    Text(
                        text = "owes $targetUserName",
                        fontSize = 11.sp,
                        color = greenColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = String.format(Locale.getDefault(), "$%.2f", absAmount),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = greenColor
                    )
                } else if (settlement.amount < -0.005) {
                    Text(
                        text = "$targetUserName owes",
                        fontSize = 11.sp,
                        color = redColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = String.format(Locale.getDefault(), "$%.2f", absAmount),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = redColor
                    )
                } else {
                    Text(
                        text = "settled up",
                        fontSize = 14.sp,
                        color = grayColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
