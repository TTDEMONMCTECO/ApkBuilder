package com.example.domain.usecase

import com.example.domain.model.BuildType
import com.example.domain.model.GeneratedWorkflow
import com.example.domain.model.WorkflowConfig
import javax.inject.Inject

class GenerateWorkflowYamlUseCase @Inject constructor() {

    operator fun invoke(config: WorkflowConfig): GeneratedWorkflow {
        val cleanModule = config.moduleName.trim().trimStart(':').ifBlank { "app" }
        val cleanFileName = config.workflowFileName.trim()
            .ifBlank { WorkflowConfig.defaultFileName(config.buildType) }
            .let { if (it.endsWith(".yml") || it.endsWith(".yaml")) it else "$it.yml" }
        val filePath = ".github/workflows/$cleanFileName"
        val repoSlug = config.repo.lowercase().replace(Regex("[^a-z0-9-_]"), "-")
        val buildSlug = config.buildType.shortLabel.lowercase()
        val artifactName = "$repoSlug-$buildSlug-apk"
        val gradleCmd = if (config.useGradleWrapper) "./gradlew" else "gradle"
        val gradleTask = ":$cleanModule:${config.buildType.gradleTaskSuffix}"
        val apkGlob = "$cleanModule/build/outputs/apk/${config.buildType.artifactSubdir}/*.apk"

        val triggerSection = buildString {
            appendLine("on:")
            appendLine("  workflow_dispatch:")
            if (config.triggerOnPush) {
                appendLine("  push:")
                appendLine("    branches: [ \"${config.branch}\" ]")
            }
        }.trimEnd()

        val gradlewChmodStep = if (config.useGradleWrapper) {
            """
      - name: Grant execute permission for gradlew
        run: chmod +x ./gradlew
"""
        } else {
            ""
        }

        val releaseSigningSteps = if (
            config.buildType == BuildType.RELEASE && config.includeReleaseSigningSecrets
        ) {
            """
      - name: Decode Release Keystore (if secret configured)
        if: ${'$'}{{ secrets.KEYSTORE_BASE64 != '' }}
        shell: bash
        run: |
          echo "${'$'}{{ secrets.KEYSTORE_BASE64 }}" | base64 --decode > ${'$'}{{ runner.temp }}/release.jks
          echo "SIGNING_KEYSTORE_PATH=${'$'}{{ runner.temp }}/release.jks" >> ${'$'}GITHUB_ENV
"""
        } else {
            ""
        }

        val buildEnvBlock = if (
            config.buildType == BuildType.RELEASE && config.includeReleaseSigningSecrets
        ) {
            """
        env:
          STORE_PASSWORD: ${'$'}{{ secrets.STORE_PASSWORD }}
          KEY_ALIAS: ${'$'}{{ secrets.KEY_ALIAS }}
          KEY_PASSWORD: ${'$'}{{ secrets.KEY_PASSWORD }}"""
        } else {
            ""
        }

        val yaml = buildString {
            appendLine("name: ForgeAPK ${config.buildType.displayName}")
            appendLine()
            appendLine(triggerSection)
            appendLine()
            appendLine("permissions:")
            appendLine("  contents: read")
            appendLine()
            appendLine("jobs:")
            appendLine("  build-${buildSlug}-apk:")
            appendLine("    name: Build ${config.buildType.displayName}")
            appendLine("    runs-on: ubuntu-latest")
            appendLine()
            appendLine("    steps:")
            appendLine("      - name: Checkout repository")
            appendLine("        uses: actions/checkout@v4")
            appendLine()
            appendLine("      - name: Set up JDK ${config.javaVersion}")
            appendLine("        uses: actions/setup-java@v4")
            appendLine("        with:")
            appendLine("          distribution: temurin")
            appendLine("          java-version: \"${config.javaVersion}\"")
            appendLine()
            appendLine("      - name: Setup Gradle")
            appendLine("        uses: gradle/actions/setup-gradle@v4")
            if (gradlewChmodStep.isNotEmpty()) {
                append(gradlewChmodStep)
            }
            if (releaseSigningSteps.isNotEmpty()) {
                append(releaseSigningSteps)
            }
            appendLine()
            appendLine("      - name: Build ${config.buildType.displayName}")
            if (buildEnvBlock.isNotEmpty()) {
                appendLine(buildEnvBlock.trimStart('\n'))
            }
            appendLine("        run: $gradleCmd $gradleTask --no-daemon --stacktrace")
            appendLine()
            appendLine("      - name: Upload ${config.buildType.displayName}")
            appendLine("        uses: actions/upload-artifact@v4")
            appendLine("        with:")
            appendLine("          name: $artifactName")
            appendLine("          path: $apkGlob")
            appendLine("          if-no-files-found: error")
        }

        val commitMessage = "ci(forgeapk): configure ${config.buildType.shortLabel.lowercase()} APK build workflow"

        return GeneratedWorkflow(
            fileName = cleanFileName,
            filePath = filePath,
            yamlContent = yaml,
            commitMessage = commitMessage
        )
    }
}
