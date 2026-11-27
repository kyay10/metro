// Copyright (C) 2026 Zac Sweers
// SPDX-License-Identifier: Apache-2.0
package dev.zacsweers.metro.compiler.compat

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder as CompilerDeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.fir.declarations.builder.FirFunctionBuilder
import org.jetbrains.kotlin.ir.declarations.IrFile

public actual typealias DeclarationFinder = CompilerDeclarationFinder

public actual val IrPluginContext.finderForBuiltinsCompat: DeclarationFinder
  get() = finderForBuiltins()

public actual fun IrPluginContext.finderForSourceCompat(fromFile: IrFile): DeclarationFinder =
  finderForSource(fromFile)

public actual var FirFunctionBuilder.isLocalCompat: Boolean by FirFunctionBuilder::isLocal

@CompatApi(
  since = "2.3.20-Beta2",
  reason = COMPAT,
  message =
    "External repeatable annotations are not readable in IR until 2.3.20-Beta2. https://youtrack.jetbrains.com/issue/KT-83185",
)
public actual val supportsExternalRepeatableAnnotations: Boolean
  get() = true
@CompatApi(
  since = "2.3.20",
  reason = CompatApi.Reason.COMPAT,
  message =
    """
        IR doesn't support reporting source-less elements until 2.3.20.
        Note that this is somewhat fluid across the 2.3.20 dev builds
      """,
)
public actual val supportsSourcelessIrDiagnostics: Boolean
  get() = true

@CompatApi(
  since = "2.3.20",
  reason = COMPAT,
  message =
    "2.3.20 introduced source-aware declaration finders that automatically record backend plugin lookups for incremental compilation",
)
public actual val supportsAutomaticDeclarationFinderTracking: Boolean
  get() = true
