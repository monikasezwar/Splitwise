package com.example.splitwiseapp.domain.usecase

import com.example.splitwiseapp.domain.model.BilateralSettlement
import com.example.splitwiseapp.domain.model.Expense
import com.example.splitwiseapp.domain.model.User
import com.example.splitwiseapp.domain.model.UserGroupBalance

class GetGroupBalancesUseCase {
    operator fun invoke(users: List<User>, expenses: List<Expense>): List<UserGroupBalance> {
        val balanceMap = users.associateWith { 0.0 }.toMutableMap()

        for (expense in expenses) {
            val payer = users.find { it.id == expense.paidById } ?: continue
            val shareCount = expense.participantIds.size
            if (shareCount == 0) continue
            val shareAmount = expense.amount / shareCount

            // Payer paid the full amount
            balanceMap[payer] = (balanceMap[payer] ?: 0.0) + expense.amount

            // Each participant owes their share
            for (partId in expense.participantIds) {
                val participant = users.find { it.id == partId } ?: continue
                balanceMap[participant] = (balanceMap[participant] ?: 0.0) - shareAmount
            }
        }

        return balanceMap.map { (user, balance) ->
            UserGroupBalance(user, balance)
        }
    }
}

class GetBilateralSettlementsUseCase {
    operator fun invoke(targetUserId: String, users: List<User>, expenses: List<Expense>): List<BilateralSettlement> {
        val targetUser = users.find { it.id == targetUserId } ?: return emptyList()
        val otherUsers = users.filter { it.id != targetUserId }
        
        // Owes[A][B] = how much A owes B
        val owes = mutableMapOf<String, MutableMap<String, Double>>()
        users.forEach { owes[it.id] = mutableMapOf() }

        for (expense in expenses) {
            val payerId = expense.paidById
            val shareCount = expense.participantIds.size
            if (shareCount == 0) continue
            val shareAmount = expense.amount / shareCount

            for (partId in expense.participantIds) {
                if (partId != payerId) {
                    val currentOwed = owes[partId]?.get(payerId) ?: 0.0
                    owes[partId]?.set(payerId, currentOwed + shareAmount)
                }
            }
        }

        return otherUsers.map { other ->
            // What other owes targetUser
            val otherOwesTarget = owes[other.id]?.get(targetUserId) ?: 0.0
            // What targetUser owes other
            val targetOwesOther = owes[targetUserId]?.get(other.id) ?: 0.0
            
            val netAmount = otherOwesTarget - targetOwesOther
            BilateralSettlement(other, netAmount)
        }
    }
}
