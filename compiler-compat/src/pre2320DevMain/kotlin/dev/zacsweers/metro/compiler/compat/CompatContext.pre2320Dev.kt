// Copyright (C) 2026 Zac Sweers
// SPDX-License-Identifier: Apache-2.0
package dev.zacsweers.metro.compiler.compat

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.fir.declarations.builder.FirFunctionBuilder
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrConstructorSymbol
import org.jetbrains.kotlin.ir.symbols.IrPropertySymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId

public actual interface DeclarationFinder {
  public actual fun findClass(classId: ClassId): IrClassSymbol?

  public actual fun findClassifier(classId: ClassId): IrSymbol?

  public actual fun findConstructors(classId: ClassId): Collection<IrConstructorSymbol>

  public actual fun findFunctions(callableId: CallableId): Collection<IrSimpleFunctionSymbol>

  public actual fun findProperties(callableId: CallableId): Collection<IrPropertySymbol>
}

private class Finder(pluginContext: IrPluginContext) :
  DeclarationFinder, IrPluginContext by pluginContext {
  override fun findClass(classId: ClassId): IrClassSymbol? = referenceClass(classId)

  override fun findClassifier(classId: ClassId): IrSymbol? = findClass(classId)

  override fun findConstructors(classId: ClassId): Collection<IrConstructorSymbol> =
    referenceConstructors(classId)

  override fun findFunctions(callableId: CallableId): Collection<IrSimpleFunctionSymbol> =
    referenceFunctions(callableId)

  override fun findProperties(callableId: CallableId): Collection<IrPropertySymbol> =
    referenceProperties(callableId)
}

public actual val IrPluginContext.finderForBuiltinsCompat: DeclarationFinder
  get() = Finder(this)

public actual fun IrPluginContext.finderForSourceCompat(fromFile: IrFile): DeclarationFinder =
  finderForBuiltinsCompat

public actual var FirFunctionBuilder.isLocalCompat: Boolean
  get() = false
  set(_) {}

@CompatApi(
  since = "2.3.20-Beta2",
  reason = COMPAT,
  message =
    "External repeatable annotations are not readable in IR until 2.3.20-Beta2. https://youtrack.jetbrains.com/issue/KT-83185",
)
public actual val supportsExternalRepeatableAnnotations: Boolean
  get() = false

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
  get() = false

@CompatApi(
  since = "2.3.20",
  reason = COMPAT,
  message =
    "2.3.20 introduced source-aware declaration finders that automatically record backend plugin lookups for incremental compilation",
)
public actual val supportsAutomaticDeclarationFinderTracking: Boolean
  get() = false
