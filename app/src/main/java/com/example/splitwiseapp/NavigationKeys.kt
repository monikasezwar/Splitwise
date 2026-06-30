package com.example.splitwiseapp

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute : NavKey

@Serializable
data class GroupDetailsRoute(val groupId: String) : NavKey

@Serializable
data class UserDetailsRoute(val groupId: String, val userId: String) : NavKey

