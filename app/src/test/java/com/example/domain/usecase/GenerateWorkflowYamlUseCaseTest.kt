package com.example.domain.usecase

import com.example.domain.model.BuildType
import com.example.domain.model.WorkflowConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerateWorkflowYamlUseCaseTest {

    private val useCase = GenerateWorkflowYamlUseCase()

    @Test
    fun `generates debug apk workflow yaml correctly`() {
        val config = WorkflowConfig(
            owner = "octocat",
            repo = "SampleComposeApp",
            branch = "main",
            buildType = BuildType.DEBUG,
            javaVersion = "17",
            moduleName = "app"
        )

        val result = useCase(config)

        assertEquals(".github/workflows/forge-apk-debug.yml", result.filePath)
        assertTrue(result.yamlContent.contains("name: ForgeAPK Debug APK"))
        assertTrue(result.yamlContent.contains("./gradlew :app:assembleDebug --no-daemon"))
        assertTrue(result.yamlContent.contains("path: app/build/outputs/apk/debug/*.apk"))
        assertTrue(result.yamlContent.contains("workflow_dispatch:"))
    }

    @Test
    fun `generates release apk workflow yaml with signing secrets`() {
        val config = WorkflowConfig(
            owner = "octocat",
            repo = "SampleComposeApp",
            branch = "release",
            buildType = BuildType.RELEASE,
            javaVersion = "21",
            moduleName = "app",
            triggerOnPush = true,
            includeReleaseSigningSecrets = true
        )

        val result = useCase(config)

        assertEquals(".github/workflows/forge-apk-release.yml", result.filePath)
        assertTrue(result.yamlContent.contains("java-version: \"21\""))
        assertTrue(result.yamlContent.contains("./gradlew :app:assembleRelease --no-daemon"))
        assertTrue(result.yamlContent.contains("path: app/build/outputs/apk/release/*.apk"))
        assertTrue(result.yamlContent.contains("secrets.KEYSTORE_BASE64"))
        assertTrue(result.yamlContent.contains("branches: [ \"release\" ]"))
    }
}
