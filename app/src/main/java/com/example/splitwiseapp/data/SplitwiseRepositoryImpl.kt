package com.example.splitwiseapp.data

import com.example.splitwiseapp.data.local.ExpenseEntity
import com.example.splitwiseapp.data.local.GroupEntity
import com.example.splitwiseapp.data.local.SplitwiseDatabase
import com.example.splitwiseapp.data.local.UserEntity
import com.example.splitwiseapp.domain.model.Expense
import com.example.splitwiseapp.domain.model.Group
import com.example.splitwiseapp.domain.model.User
import com.example.splitwiseapp.domain.repository.SplitwiseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

class SplitwiseRepositoryImpl(private val database: SplitwiseDatabase) : SplitwiseRepository {

    init {
        prepopulateDatabase()
    }

    private fun prepopulateDatabase() {
        CoroutineScope(Dispatchers.IO).launch {
            if (database.userDao().getUserCount() == 0) {
                val defaultUsers = listOf(
                    UserEntity("u1", "Alice", "alice@example.com"),
                    UserEntity("u2", "Bob", "bob@example.com"),
                    UserEntity("u3", "Charlie", "charlie@example.com"),
                    UserEntity("u4", "David", "david@example.com"),
                    UserEntity("u5", "Emily", "emily@example.com")
                )
                database.userDao().insertUsers(defaultUsers)
            }

            if (database.groupDao().getGroupCount() == 0) {
                val defaultGroups = listOf(
                    GroupEntity("g1", "Apartment 4B", "Monthly roommate expenses and bills", listOf("u1", "u2", "u3")),
                    GroupEntity("g2", "Hawaii Trip 2026", "Joint expenses for summer vacation", listOf("u1", "u2", "u4", "u5")),
                    GroupEntity("g3", "Dinner Club", "Weekly food meets", listOf("u2", "u3", "u4"))
                )
                database.groupDao().insertGroups(defaultGroups)

                val defaultExpenses = listOf(
                    // Apartment 4B Expenses
                    ExpenseEntity("e1", "g1", "Rent", 1200.0, "u1", listOf("u1", "u2", "u3"), System.currentTimeMillis() - 86400000 * 3),
                    ExpenseEntity("e2", "g1", "Electricity Bill", 150.0, "u2", listOf("u1", "u2", "u3"), System.currentTimeMillis() - 86400000 * 2),
                    ExpenseEntity("e3", "g1", "Groceries", 90.0, "u3", listOf("u1", "u2"), System.currentTimeMillis() - 86400000),

                    // Hawaii Trip Expenses
                    ExpenseEntity("e4", "g2", "Airbnb Villa", 800.0, "u5", listOf("u1", "u2", "u4", "u5"), System.currentTimeMillis() - 86400000 * 5),
                    ExpenseEntity("e5", "g2", "Rental Car", 200.0, "u4", listOf("u1", "u2", "u4", "u5"), System.currentTimeMillis() - 86400000 * 4),
                    ExpenseEntity("e6", "g2", "Snorkeling Tour", 160.0, "u1", listOf("u1", "u2"), System.currentTimeMillis() - 86400000 * 2),
                    ExpenseEntity("e7", "g2", "Beach Dinner", 120.0, "u2", listOf("u4", "u5"), System.currentTimeMillis() - 86400000)
                )
                database.expenseDao().insertExpenses(defaultExpenses)
            }
        }
    }

    override fun getGroups(): Flow<List<Group>> {
        return database.groupDao().getGroups().map { list -> list.map { it.toDomain() } }
    }

    override fun getGroupById(groupId: String): Flow<Group?> {
        return database.groupDao().getGroupById(groupId).map { it?.toDomain() }
    }

    override fun getUsers(): Flow<List<User>> {
        return database.userDao().getUsers().map { list -> list.map { it.toDomain() } }
    }

    override fun getUserById(userId: String): Flow<User?> {
        return database.userDao().getUserById(userId).map { it?.toDomain() }
    }

    override fun getUsersByIds(userIds: List<String>): Flow<List<User>> {
        return database.userDao().getUsersByIds(userIds).map { list -> list.map { it.toDomain() } }
    }

    override fun getExpensesByGroup(groupId: String): Flow<List<Expense>> {
        return database.expenseDao().getExpensesByGroup(groupId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun createGroup(name: String, description: String, memberIds: List<String>): Result<Unit> {
        return try {
            val newGroup = GroupEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                description = description,
                memberIds = memberIds
            )
            database.groupDao().insertGroup(newGroup)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun addExpense(
        groupId: String,
        description: String,
        amount: Double,
        paidById: String,
        participantIds: List<String>
    ): Result<Unit> {
        return try {
            val newExpense = ExpenseEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                description = description,
                amount = amount,
                paidById = paidById,
                participantIds = participantIds,
                timestamp = System.currentTimeMillis()
            )
            database.expenseDao().insertExpense(newExpense)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createUser(name: String, email: String): Result<User> {
        return try {
            val id = UUID.randomUUID().toString()
            val newUser = UserEntity(id, name, email)
            database.userDao().insertUser(newUser)
            Result.success(User(id, name, email))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
