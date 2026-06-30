package com.example.splitwiseapp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.splitwiseapp.ui.home.HomeScreen
import com.example.splitwiseapp.ui.group.GroupDetailsScreen
import com.example.splitwiseapp.ui.user.UserDetailsScreen

@Composable
fun MainNavigation() {
  val backStack = rememberNavBackStack(HomeRoute)

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        entry<HomeRoute> {
          HomeScreen(
              onGroupClick = { groupId -> backStack.add(GroupDetailsRoute(groupId)) },
              modifier = Modifier.fillMaxSize()
          )
        }
        entry<GroupDetailsRoute> { route ->
          GroupDetailsScreen(
              groupId = route.groupId,
              onUserClick = { userId -> backStack.add(UserDetailsRoute(route.groupId, userId)) },
              onBack = { backStack.removeLastOrNull() },
              modifier = Modifier.fillMaxSize()
          )
        }
        entry<UserDetailsRoute> { route ->
          UserDetailsScreen(
              groupId = route.groupId,
              userId = route.userId,
              onBack = { backStack.removeLastOrNull() },
              modifier = Modifier.fillMaxSize()
          )
        }
      },
  )
}

