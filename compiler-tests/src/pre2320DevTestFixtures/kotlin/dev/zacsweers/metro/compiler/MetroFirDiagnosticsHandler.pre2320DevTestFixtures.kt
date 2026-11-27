// Copyright (C) 2026 Zac Sweers
// SPDX-License-Identifier: Apache-2.0
package dev.zacsweers.metro.compiler

import org.jetbrains.kotlin.cli.common.messages.AnalyzerWithCompilerReport
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSeverity
import org.jetbrains.kotlin.diagnostics.Severity
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.test.frontend.fir.FirOutputArtifact
import org.jetbrains.kotlin.test.model.TestFile

actual val FirOutputArtifact.mainFirFilesByTestFileCompat: Map<TestFile, FirFile>
  get() = mainFirFiles
actual val Severity.compilerMessageSeverity: CompilerMessageSeverity
  get() = AnalyzerWithCompilerReport.convertSeverity(this)
