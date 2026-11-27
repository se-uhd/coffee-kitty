package de.seuhd.campuscoffee

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream
import javax.inject.Inject

/**
 * Runs a check of the command line of code-slop (doc/adr/013-limits-for-text.md) on the repository and fails with
 * [header] and the violations when the check reports any, as the tasks of build-logic did before code-slop.
 */
abstract class CodeSlopTask
    @Inject
    constructor(
        private val exec: ExecOperations
    ) : DefaultTask() {
        @get:Classpath
        abstract val classpath: ConfigurableFileCollection

        @get:Input
        abstract val arguments: ListProperty<String>

        @get:Input
        abstract val header: Property<String>

        @get:Input
        abstract val ignoreViolations: Property<Boolean>

        @get:InputFiles
        @get:PathSensitive(PathSensitivity.RELATIVE)
        abstract val checkedFiles: ConfigurableFileCollection

        @get:Internal
        abstract val root: DirectoryProperty

        @TaskAction
        fun run() {
            val output = ByteArrayOutputStream()
            val result =
                exec.javaexec {
                    classpath = this@CodeSlopTask.classpath
                    mainClass.set("de.seuhd.codeslop.cli.MainKt")
                    args(arguments.get() + listOf("--root", root.get().asFile.path))
                    standardOutput = output
                    errorOutput = output
                    isIgnoreExitValue = true
                }
            val text = output.toString(Charsets.UTF_8).trim()
            val violations = result.exitValue == VIOLATIONS
            val message = listOf(header.get(), text).filter { it.isNotEmpty() }.joinToString("\n")
            when {
                violations && !ignoreViolations.get() -> throw GradleException(message)
                result.exitValue != 0 && !violations -> throw GradleException(text)
                text.isNotEmpty() && result.exitValue == 0 -> logger.lifecycle(text)
            }
        }

        private companion object {
            const val VIOLATIONS = 2
        }
    }
