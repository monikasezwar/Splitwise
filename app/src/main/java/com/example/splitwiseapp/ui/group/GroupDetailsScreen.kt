package com.example.splitwiseapp.ui.group

import androidx.compose.foundation.clickable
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
import com.example.splitwiseapp.domain.model.Group
import com.example.splitwiseapp.domain.model.UserGroupBalance
import com.example.splitwiseapp.domain.repository.SplitwiseRepository
import com.example.splitwiseapp.domain.usecase.GetGroupBalancesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.util.Locale

// --- ViewModel ---
class GroupDetailsViewModel(
    private val groupId: String,
    private val repository: SplitwiseRepository,
    private val getGroupBalancesUseCase: GetGroupBalancesUseCase = GetGroupBalancesUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow<GroupDetailsUiState>(GroupDetailsUiState.Loading)
    val uiState: StateFlow<GroupDetailsUiState> = _uiState.asStateFlow()

    init {
        loadGroupDetails()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadGroupDetails() {
        repository.getGroupById(groupId)
            .flatMapLatest { group ->
                if (group == null) {
                    flowOf(GroupDetailsUiState.Error("Group not found"))
                } else {
                    val usersFlow = repository.getUsersByIds(group.memberIds)
                    val expensesFlow = repository.getExpensesByGroup(groupId)
                    combine(usersFlow, expensesFlow) { users, expenses ->
                        val balances = getGroupBalancesUseCase(users, expenses)
                        val totalSpent = expenses.sumOf { it.amount }
                        GroupDetailsUiState.Success(group, balances, totalSpent)
                    }
                }
            }
            .onEach { state -> _uiState.value = state }
            .catch { err -> _uiState.value = GroupDetailsUiState.Error(err.message ?: "Unknown error") }
            .launchIn(viewModelScope)
    }
}

sealed interface GroupDetailsUiState {
    object Loading : GroupDetailsUiState
    data class Error(val message: String) : GroupDetailsUiState
    data class Success(
        val group: Group,
        val balances: List<UserGroupBalance>,
        val totalSpent: Double
    ) : GroupDetailsUiState
}

// --- UI Components ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailsScreen(
    groupId: String,
    onUserClick: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current.applicationContext
    val viewModel: GroupDetailsViewModel = viewModel(key = groupId) {
        GroupDetailsViewModel(
            groupId = groupId,
            repository = SplitwiseRepositoryImpl(DatabaseProvider.getDatabase(context))
        )
    }
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (val state = uiState) {
                            is GroupDetailsUiState.Success -> state.group.name
                            else -> "Group Details"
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
                is GroupDetailsUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is GroupDetailsUiState.Error -> {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is GroupDetailsUiState.Success -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Overview Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "Total Group Expenses",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    String.format(Locale.getDefault(), "$%.2f", state.totalSpent),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Balances & Settlement",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(bottom = 12.dp),
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.balances) { balance ->
                                MemberBalanceCard(
                                    balance = balance,
                                    onClick = { onUserClick(balance.user.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MemberBalanceCard(
    balance: UserGroupBalance,
    onClick: () -> Unit
) {
    val greenColor = MaterialTheme.colorScheme.primary
    val redColor = MaterialTheme.colorScheme.error
    val grayColor = MaterialTheme.colorScheme.outline

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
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
                    text = balance.user.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = balance.user.email,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                val absAmount = kotlin.math.abs(balance.netBalance)
                if (balance.netBalance > 0.005) {
                    Text(
                        text = "gets back",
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
                } else if (balance.netBalance < -0.005) {
                    Text(
                        text = "owes",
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
