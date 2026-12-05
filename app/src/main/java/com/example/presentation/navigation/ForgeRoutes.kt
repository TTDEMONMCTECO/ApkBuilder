package com.example.presentation.navigation

import kotlinx.serialization.Serializable

@Serializable
object ConnectRoute

@Serializable
object ReposRoute

@Serializable
data class BuilderRoute(
    val owner: String,
    val repo: String,
    val defaultBranch: String
)

@Serializable
data class RunMonitorRoute(
    val owner: String,
    val repo: String,
    val initialRunId: Long = -1L
)
