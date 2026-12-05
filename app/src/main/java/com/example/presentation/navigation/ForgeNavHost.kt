package com.example.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.presentation.builder.BuilderScreen
import com.example.presentation.connect.ConnectScreen
import com.example.presentation.monitor.RunMonitorScreen
import com.example.presentation.repos.ReposScreen

@Composable
fun ForgeNavHost(
    sessionViewModel: AppSessionViewModel = hiltViewModel()
) {
    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()

    when (sessionState) {
        SessionBootstrapState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        SessionBootstrapState.Authenticated,
        SessionBootstrapState.Unauthenticated -> {
            val startDestination: Any = if (sessionState == SessionBootstrapState.Authenticated) {
                ReposRoute
            } else {
                ConnectRoute
            }

            val navController = rememberNavController()
            NavHost(
                navController = navController,
                startDestination = startDestination
            ) {
                composable<ConnectRoute> {
                    ConnectScreen(
                        onConnected = {
                            navController.navigate(ReposRoute) {
                                popUpTo(ConnectRoute) { inclusive = true }
                            }
                        }
                    )
                }

                composable<ReposRoute> {
                    ReposScreen(
                        onRepoSelected = { repo ->
                            navController.navigate(
                                BuilderRoute(
                                    owner = repo.ownerLogin,
                                    repo = repo.name,
                                    defaultBranch = repo.defaultBranch
                                )
                            )
                        },
                        onSignedOut = {
                            navController.navigate(ConnectRoute) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                composable<BuilderRoute> {
                    BuilderScreen(
                        onBack = { navController.popBackStack() },
                        onOpenMonitor = { owner, repo, runId ->
                            navController.navigate(
                                RunMonitorRoute(
                                    owner = owner,
                                    repo = repo,
                                    initialRunId = runId
                                )
                            )
                        }
                    )
                }

                composable<RunMonitorRoute> {
                    RunMonitorScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
