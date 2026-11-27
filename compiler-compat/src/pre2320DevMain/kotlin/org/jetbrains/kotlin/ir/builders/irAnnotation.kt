// Copyright (C) 2026 Zac Sweers
// SPDX-License-Identifier: Apache-2.0
package org.jetbrains.kotlin.ir.builders

import dev.zacsweers.metro.compiler.compat.CompatApi
import dev.zacsweers.metro.compiler.compat.CompatApi.Reason.ABI_CHANGE
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.expressions.IrAnnotation
import org.jetbrains.kotlin.ir.symbols.IrConstructorSymbol
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.util.parentAsClass

@CompatApi(
  since = "2.3.20",
  reason = ABI_CHANGE,
  message = "2.3.20 introduced IrAnnotation for IrConstructorCall",
)
public fun IrBuilder.irAnnotation(
  callee: IrConstructorSymbol,
  typeArguments: List<IrType>,
): IrAnnotation = irCallConstructor(callee, typeArguments)

@CompatApi(
  since = "2.3.20",
  reason = ABI_CHANGE,
  message = "2.3.20 introduced IrAnnotation for IrConstructorCall",
)
public fun IrBuilder.irAnnotation(
  callee: IrConstructorSymbol,
  type: IrType,
  constructedClass: IrClass = callee.owner.parentAsClass,
): IrAnnotation = irCall(callee, type, constructedClass)

@CompatApi(
  since = "2.3.20",
  reason = ABI_CHANGE,
  message = "2.3.20 introduced IrAnnotation for IrConstructorCall",
)
public fun IrBuilder.irAnnotation(callee: IrConstructorSymbol): IrAnnotation =
  irAnnotation(callee, callee.owner.returnType)
