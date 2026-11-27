// Copyright (C) 2025 Zac Sweers
// SPDX-License-Identifier: Apache-2.0
package dev.zacsweers.metro.compiler.compat

import org.jetbrains.kotlin.KtFakeSourceElementKind
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSeverity
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSourceLocation
import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.config.CommonConfigurationKeys
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.FirElement
import org.jetbrains.kotlin.fir.FirEvaluatorResult
import org.jetbrains.kotlin.fir.FirEvaluatorResult.CompileTimeException
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.builder.FirFunctionBuilder
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationWithName
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrPackageFragment
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrConstructorSymbol
import org.jetbrains.kotlin.ir.symbols.IrPropertySymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.util.KotlinLikeDumpOptions
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.tooling.core.KotlinToolingVersion

private const val COMPILER_VERSION_FILE = "META-INF/compiler.version"

public fun loadCompilerVersionOrNull(): KotlinToolingVersion? {
  return loadCompilerVersionStringOrNull()?.let(::KotlinToolingVersion)
}

public fun loadCompilerVersionStringOrNull(): String? {
  val inputStream =
    FirExtensionRegistrar::class.java.classLoader?.getResourceAsStream(COMPILER_VERSION_FILE)
      ?: return null
  return inputStream.bufferedReader().use { it.readText() }.takeUnless { it.isBlank() }
}

@CompatApi(
  since = "2.3.20-Beta2",
  reason = CompatApi.Reason.COMPAT,
  message =
    "External repeatable annotations are not readable in IR until 2.3.20-Beta2. https://youtrack.jetbrains.com/issue/KT-83185",
)
public expect val supportsExternalRepeatableAnnotations: Boolean

@CompatApi(
  since = "2.3.20",
  reason = CompatApi.Reason.COMPAT,
  message =
    """
        IR doesn't support reporting source-less elements until 2.3.20.
        Note that this is somewhat fluid across the 2.3.20 dev builds
      """,
)
public expect val supportsSourcelessIrDiagnostics: Boolean

@CompatApi(
  since = "2.3.20",
  reason = CompatApi.Reason.COMPAT,
  message =
    "2.3.20 introduced source-aware declaration finders that automatically record backend plugin lookups for incremental compilation",
)
public expect val supportsAutomaticDeclarationFinderTracking: Boolean

@CompatApi(
  since = "2.4.0",
  reason = CompatApi.Reason.COMPAT,
  message = "2.4.0 invalidates incremental compilation when annotation arguments change",
)
public expect val supportsAnnotationArgumentInvalidation: Boolean

@CompatApi(
  since = "2.4.20-dev-6138",
  reason = CompatApi.Reason.COMPAT,
  message = "2.4.20-dev-6138 supports Metro's metadata-visible IR-generated classes",
)
public expect val supportsIrGeneratedClasses: Boolean

@CompatApi(
  since = "2.4.0",
  reason = CompatApi.Reason.ABI_CHANGE,
  message = "2.4 removed the session parameter from FirAnnotation argument helpers",
)
public expect fun FirAnnotation.getBooleanArgumentCompat(name: Name, session: FirSession): Boolean?

@CompatApi(
  since = "2.4.0",
  reason = CompatApi.Reason.ABI_CHANGE,
  message = "2.4 removed the session parameter from FirAnnotation argument helpers",
)
public expect fun FirAnnotation.getStringArgumentCompat(name: Name, session: FirSession): String?

/**
 * Version-safe access to Kotlin's plugin-generated fake source kind. Kotlin 2.4.20 split
 * `PluginGenerated` into nested variants such as `PluginGenerated.Default`, and direct constant
 * references can be inlined into Metro code that runs on older compilers.
 */
@CompatApi(
  since = "2.4.20-dev-3583",
  reason = CompatApi.Reason.ABI_CHANGE,
  message = "2.4.20-dev-3583 split PluginGenerated into nested source element kinds",
)
public expect val pluginGeneratedSourceElementKind: KtFakeSourceElementKind

@CompatApi(
  since = "2.4.20-dev-3583",
  reason = CompatApi.Reason.ABI_CHANGE,
  message = "2.4.20-dev-3583 upstreamed custom Kotlin-like IR name rendering",
)
public expect fun IrElement.dumpKotlinLikeCompat(
  options: KotlinLikeDumpOptions,
  classNameTransformer: (context: IrDeclaration?, declaration: IrDeclarationWithName) -> String,
): String

/**
 * Returns the compiler's configured [MessageCollector], or a non-silent fallback if no collector
 * was installed. Metro still needs a message sink before an IR/FIR diagnostic reporter exists, such
 * as while validating plugin options or reporting registrar-level debug output.
 */
@CompatApi(
  since = "2.4.20",
  reason = CompatApi.Reason.COMPAT,
  message = "MessageCollector access is being phased out in favor of diagnostic reporters",
)
public fun CompilerConfiguration.messageCollectorCompat(): MessageCollector {
  // Do not fall back to PrintingMessageCollector here. It (and MessageRenderer) are CLI-only
  // classes that IDE kotlinc distributions don't ship, so referencing them throws
  // NoClassDefFoundError when the IDE's KtCompilerPluginsCache loads Metro's registrar and
  // no collector is configured (the IDE never configures one).
  return get(CommonConfigurationKeys.MESSAGE_COLLECTOR_KEY) ?: SystemErrMessageCollector()
}

/** A non-silent fallback collector that avoids CLI-only printing classes. */
private class SystemErrMessageCollector : MessageCollector {
  private var hasErrors = false

  override fun clear() {
    hasErrors = false
  }

  override fun report(
    severity: CompilerMessageSeverity,
    message: String,
    location: CompilerMessageSourceLocation?,
  ) {
    if (severity.isError) {
      hasErrors = true
    }
    val renderedLocation = location?.let { " ($it)" }.orEmpty()
    System.err.println("${severity.presentableName}: $message$renderedLocation")
  }

  override fun hasErrors(): Boolean = hasErrors
}

/** Builds a fully qualified resolved qualifier for [classSymbol]. */
@CompatApi(
  since = "2.4.20-Beta2",
  reason = CompatApi.Reason.ABI_CHANGE,
  message = "FirResolvedQualifier.symbol was renamed and isFullyQualified was removed",
)
public expect fun buildResolvedQualifierCompat(
  classId: ClassId,
  classSymbol: FirClassLikeSymbol<*>,
  classType: ConeKotlinType,
): FirResolvedQualifier

/** Creates an empty external package fragment using this module. */
@CompatApi(
  since = "2.5.0-dev-498",
  reason = CompatApi.Reason.ABI_CHANGE,
  message =
    "createEmptyExternalPackageFragment now takes IrModuleFragment instead of ModuleDescriptor",
)
public expect fun IrModuleFragment.createEmptyExternalPackageFragmentCompat(
  packageName: String
): IrPackageFragment

@CompatApi(
  since = "2.4.20-Beta2",
  reason = CompatApi.Reason.ABI_CHANGE,
  message = "IrConstructorCall arguments moved from getValueArgument(Name) to argumentMapping",
)
public expect fun IrConstructorCall.getAnnotationArgument(name: Name): IrExpression?

public expect interface DeclarationFinder {
  /**
   * Returns a class associated with given [classId]. If there is a typealias with the [classId],
   * this function returns its expansion.
   *
   * If you need to access a not-expanded typealias, use [findClassifier] instead.
   */
  public fun findClass(classId: ClassId): IrClassSymbol?

  /** Returns a class or typealias associated with given [classId]. */
  public fun findClassifier(classId: ClassId): IrSymbol?

  /**
   * Returns constructors of a class associated with given [classId]. If there is a typealias with
   * the [classId], this function returns constructors of its expansion.
   */
  public fun findConstructors(classId: ClassId): Collection<IrConstructorSymbol>

  /** Returns functions with given [callableId]. */
  public fun findFunctions(callableId: CallableId): Collection<IrSimpleFunctionSymbol>

  /** Returns properties with given [callableId]. */
  public fun findProperties(callableId: CallableId): Collection<IrPropertySymbol>
}

public expect val IrPluginContext.finderForBuiltinsCompat: DeclarationFinder

public expect fun IrPluginContext.finderForSourceCompat(fromFile: IrFile): DeclarationFinder

public expect var FirFunctionBuilder.isLocalCompat: Boolean

internal annotation class CompatApi(
  val since: String,
  val reason: Reason,
  val message: String = "",
) {
  enum class Reason {
    DELETED,
    RENAMED,
    ABI_CHANGE,
    COMPAT,
  }
}

public inline fun <reified T : FirElement> FirEvaluatorResult.unwrapOr(
  action: (CompileTimeException) -> Unit
): T? =
  when (this) {
    is CompileTimeException -> {
      action(this)
      null
    }
    is Evaluated -> this.result as? T
    else -> null
  }
