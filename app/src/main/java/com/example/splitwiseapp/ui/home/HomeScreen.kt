package com.example.splitwiseapp.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.splitwiseapp.data.SplitwiseRepositoryImpl
import com.example.splitwiseapp.data.local.DatabaseProvider
import com.example.splitwiseapp.domain.model.Group
import com.example.splitwiseapp.domain.model.User
import com.example.splitwiseapp.domain.repository.SplitwiseRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// --- ViewModel ---
class HomeViewModel(private val repository: SplitwiseRepository) : ViewModel() {
    val groups: StateFlow<List<Group>> = repository.getGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val users: StateFlow<List<User>> = repository.getUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createGroup(name: String, description: String, memberIds: List<String>) {
        viewModelScope.launch {
            repository.createGroup(name, description, memberIds)
        }
    }

    fun addExpense(groupId: String, description: String, amount: Double, paidById: String, participantIds: List<String>) {
        viewModelScope.launch {
            repository.addExpense(groupId, description, amount, paidById, participantIds)
        }
    }
}

// --- UI Components ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onGroupClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current.applicationContext
    val viewModel: HomeViewModel = viewModel {
        HomeViewModel(SplitwiseRepositoryImpl(DatabaseProvider.getDatabase(context)))
    }
    val groups by viewModel.groups.collectAsState()
    val users by viewModel.users.collectAsState()

    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Splitwise",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Quick Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = { showCreateGroupDialog = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = "Create Group")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create Group")
                }

                Button(
                    onClick = { showAddExpenseDialog = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Expense")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Expense")
                }
            }

            Text(
                text = "Existing Groups",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(bottom = 12.dp),
                color = MaterialTheme.colorScheme.onBackground
            )

            if (groups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No groups found. Create one to get started!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(groups) { group ->
                        GroupCard(group = group, onClick = { onGroupClick(group.id) })
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            users = users,
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { name, desc, members ->
                viewModel.createGroup(name, desc, members)
                showCreateGroupDialog = false
            }
        )
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            groups = groups,
            users = users,
            onDismiss = { showAddExpenseDialog = false },
            onAdd = { groupId, desc, amount, paidBy, participants ->
                viewModel.addExpense(groupId, desc, amount, paidBy, participants)
                showAddExpenseDialog = false
            }
        )
    }
}

@Composable
fun GroupCard(group: Group, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = group.name,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (group.description.isNotEmpty()) {
                Text(
                    text = group.description,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Text(
                text = "${group.memberIds.size} Members",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGroupDialog(
    users: List<User>,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val selectedMembers = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Group", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Select Members",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(users) { user ->
                        val isSelected = selectedMembers.contains(user.id)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isSelected) selectedMembers.remove(user.id)
                                    else selectedMembers.add(user.id)
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    if (checked == true) selectedMembers.add(user.id)
                                    else selectedMembers.remove(user.id)
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(user.name)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name, description, selectedMembers.toList()) },
                enabled = name.isNotBlank() && selectedMembers.isNotEmpty()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseDialog(
    groups: List<Group>,
    users: List<User>,
    onDismiss: () -> Unit,
    onAdd: (String, String, Double, String, List<String>) -> Unit
) {
    var description by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    
    var selectedGroup by remember { mutableStateOf<Group?>(null) }
    var selectedGroupIndex by remember { mutableIntStateOf(-1) }
    var groupDropdownExpanded by remember { mutableStateOf(false) }

    var selectedPayer by remember { mutableStateOf<User?>(null) }
    var payerDropdownExpanded by remember { mutableStateOf(false) }

    val selectedParticipants = remember { mutableStateListOf<String>() }

    val groupMembers = remember(selectedGroup, users) {
        val memberIds = selectedGroup?.memberIds ?: emptyList()
        users.filter { it.id in memberIds }
    }

    // Update selections when group changes
    LaunchedEffect(selectedGroup) {
        selectedPayer = groupMembers.firstOrNull()
        selectedParticipants.clear()
        selectedParticipants.addAll(groupMembers.map { it.id })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Expense", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Group Dropdown
                ExposedDropdownMenuBox(
                    expanded = groupDropdownExpanded,
                    onExpandedChange = { groupDropdownExpanded = !groupDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedGroup?.name ?: "Select Group",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Group") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = groupDropdownExpanded,
                        onDismissRequest = { groupDropdownExpanded = false }
                    ) {
                        groups.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.name) },
                                onClick = {
                                    selectedGroup = group
                                    groupDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount ($)") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedGroup != null) {
                    // Payer Dropdown
                    ExposedDropdownMenuBox(
                        expanded = payerDropdownExpanded,
                        onExpandedChange = { payerDropdownExpanded = !payerDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedPayer?.name ?: "Select Payer",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Paid By") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = payerDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = payerDropdownExpanded,
                            onDismissRequest = { payerDropdownExpanded = false }
                        ) {
                            groupMembers.forEach { member ->
                                DropdownMenuItem(
                                    text = { Text(member.name) },
                                    onClick = {
                                        selectedPayer = member
                                        payerDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Split selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Split Details", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        TextButton(
                            onClick = {
                                if (selectedParticipants.size == groupMembers.size) {
                                    selectedParticipants.clear()
                                } else {
                                    selectedParticipants.clear()
                                    selectedParticipants.addAll(groupMembers.map { it.id })
                                }
                            }
                        ) {
                            Text(if (selectedParticipants.size == groupMembers.size) "Deselect All" else "Select All")
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(groupMembers) { member ->
                            val isSelected = selectedParticipants.contains(member.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isSelected) selectedParticipants.remove(member.id)
                                        else selectedParticipants.add(member.id)
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        if (checked == true) selectedParticipants.add(member.id)
                                        else selectedParticipants.remove(member.id)
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(member.name)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val amount = amountStr.toDoubleOrNull()
            Button(
                onClick = {
                    if (selectedGroup != null && selectedPayer != null && amount != null && amount > 0 && selectedParticipants.isNotEmpty()) {
                        onAdd(
                            selectedGroup!!.id,
                            description,
                            amount,
                            selectedPayer!!.id,
                            selectedParticipants.toList()
                        )
                    }
                },
                enabled = selectedGroup != null && selectedPayer != null && amount != null && amount > 0 && selectedParticipants.isNotEmpty() && description.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
