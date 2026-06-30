package com.example.splitwiseapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.splitwiseapp.domain.model.Expense
import com.example.splitwiseapp.domain.model.Group
import com.example.splitwiseapp.domain.model.User

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String
) {
    fun toDomain(): User = User(id, name, email)
}

fun User.toEntity(): UserEntity = UserEntity(id, name, email)

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val memberIds: List<String>
) {
    fun toDomain(): Group = Group(id, name, description, memberIds)
}

fun Group.toEntity(): GroupEntity = GroupEntity(id, name, description, memberIds)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val description: String,
    val amount: Double,
    val paidById: String,
    val participantIds: List<String>,
    val timestamp: Long
) {
    fun toDomain(): Expense = Expense(id, groupId, description, amount, paidById, participantIds, timestamp)
}

fun Expense.toEntity(): ExpenseEntity = ExpenseEntity(id, groupId, description, amount, paidById, participantIds, timestamp)
