package com.example.splitwiseapp.domain.repository

import com.example.splitwiseapp.domain.model.Expense
import com.example.splitwiseapp.domain.model.Group
import com.example.splitwiseapp.domain.model.User
import kotlinx.coroutines.flow.Flow

interface SplitwiseRepository {
    fun getGroups(): Flow<List<Group>>
    fun getGroupById(groupId: String): Flow<Group?>
    fun getUsers(): Flow<List<User>>
    fun getUserById(userId: String): Flow<User?>
    fun getUsersByIds(userIds: List<String>): Flow<List<User>>
    fun getExpensesByGroup(groupId: String): Flow<List<Expense>>
    
    suspend fun createGroup(name: String, description: String, memberIds: List<String>): Result<Unit>
    suspend fun addExpense(groupId: String, description: String, amount: Double, paidById: String, participantIds: List<String>): Result<Unit>
    suspend fun createUser(name: String, email: String): Result<User>
}
