package com.example.splitwiseapp.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: String,
    val name: String,
    val email: String
)

@Serializable
data class Group(
    val id: String,
    val name: String,
    val description: String,
    val memberIds: List<String>
)

@Serializable
data class Expense(
    val id: String,
    val groupId: String,
    val description: String,
    val amount: Double,
    val paidById: String,
    val participantIds: List<String>,
    val timestamp: Long
)

data class UserGroupBalance(
    val user: User,
    val netBalance: Double
)

data class BilateralSettlement(
    val otherUser: User,
    val amount: Double // Positive means current user receives from otherUser, negative means current user owes otherUser
)
