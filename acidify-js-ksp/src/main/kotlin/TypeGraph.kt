package org.ntqqrev.acidify.js.ksp

import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.isConstructor
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.*

internal data class ApiEntry(
    val declaration: KSClassDeclaration,
    val clientPropertyName: String?,
    val superApi: KSClassDeclaration?,
)

internal class TypeGraph(
    val targetPackage: String,
    val apis: List<ApiEntry>,
    val enums: List<KSClassDeclaration>,
    val outputTypes: List<KSClassDeclaration>,
    val inputTypes: List<KSClassDeclaration>,
) {
    private val outputSet: Set<String> = outputTypes.mapNotNull { it.qualifiedName?.asString() }.toSet()
    private val inputSet: Set<String> = inputTypes.mapNotNull { it.qualifiedName?.asString() }.toSet()
    private val enumSet: Set<String> = enums.mapNotNull { it.qualifiedName?.asString() }.toSet()

    fun isOutputModel(qName: String): Boolean = qName in outputSet
    fun isInputModel(qName: String): Boolean = qName in inputSet
    fun isEnumModel(qName: String): Boolean = qName in enumSet
}

internal object TypeGraphBuilder {
    private val skippedMethodNames = setOf("equals", "hashCode", "toString")

    internal val primitiveTypes = setOf(
        "kotlin.Unit",
        "kotlin.Boolean",
        "kotlin.Byte",
        "kotlin.Short",
        "kotlin.Int",
        "kotlin.Long",
        "kotlin.Float",
        "kotlin.Double",
        "kotlin.String",
        "kotlin.ByteArray",
    )

    internal val sessionStoreTypes = setOf(
        "org.ntqqrev.acidify.model.SessionStore",
        "org.ntqqrev.acidify.model.PcSessionStore",
        "org.ntqqrev.acidify.model.AndroidSessionStore",
    )

    internal const val MEDIA_SOURCE_QNAME = "org.ntqqrev.acidify.spi.MediaSource"
    internal const val THROWABLE_QNAME = "kotlin.Throwable"

    fun build(
        targetPackage: String,
        clientDecl: KSClassDeclaration,
        extraApiDecls: List<KSClassDeclaration>,
        extraOutputDecls: List<KSClassDeclaration>,
        extraInputDecls: List<KSClassDeclaration>,
        logger: KSPLogger,
    ): TypeGraph {
        val apiEntries = LinkedHashMap<String, ApiEntry>()

        // 1. Register extra APIs (e.g. AuthApi, PcAuthApi, AndroidAuthApi) first so superApi lookup works
        for (decl in extraApiDecls) {
            val qName = decl.qualifiedName?.asString() ?: continue
            apiEntries[qName] = ApiEntry(
                declaration = decl,
                clientPropertyName = null,
                superApi = null,
            )
        }

        // 2. Discover all public API properties on AcidifyClient (e.g. messages, contacts, groups, ...)
        for (prop in clientDecl.getAllProperties()) {
            if (!prop.isPublicApi()) continue
            val propType = prop.type.resolve()
            val decl = propType.declaration as? KSClassDeclaration ?: continue
            val qName = decl.qualifiedName?.asString() ?: continue
            if (decl.packageName.asString() == "org.ntqqrev.acidify.api" && qName !in apiEntries) {
                apiEntries[qName] = ApiEntry(
                    declaration = decl,
                    clientPropertyName = prop.simpleName.asString(),
                    superApi = null,
                )
            }
        }

        // 3. Resolve superApi relationships among registered APIs (e.g. PcAuthApi -> AuthApi)
        val resolvedApis = apiEntries.values.map { entry ->
            val superApi = entry.declaration.superTypes
                .mapNotNull { it.resolve().declaration as? KSClassDeclaration }
                .firstOrNull { superDecl ->
                    val sq = superDecl.qualifiedName?.asString()
                    sq != null && sq in apiEntries && sq != entry.declaration.qualifiedName?.asString()
                }
            entry.copy(superApi = superApi)
        }.sortedWith(
            compareBy<ApiEntry>(
                { if (it.superApi == null) 0 else 1 },
                { it.declaration.qualifiedName?.asString().orEmpty() },
            ),
        )

        val enums = LinkedHashMap<String, KSClassDeclaration>()
        val outputs = LinkedHashMap<String, KSClassDeclaration>()
        val inputs = LinkedHashMap<String, KSClassDeclaration>()

        fun visitOutputType(type: KSType) {
            if (type.isError) {
                logger.error("Unresolved output type: $type")
                return
            }
            if (type.isFunctionType) {
                return
            }
            val decl = type.declaration as? KSClassDeclaration ?: return
            val qName = decl.qualifiedName?.asString() ?: return
            if (qName in primitiveTypes || qName in sessionStoreTypes || qName == THROWABLE_QNAME || qName == MEDIA_SOURCE_QNAME) {
                return
            }
            when (qName) {
                "kotlin.collections.List", "kotlin.collections.Set", "kotlin.collections.Collection", "kotlin.Array" -> {
                    type.arguments.firstOrNull()?.type?.resolve()?.let(::visitOutputType)
                    return
                }

                "kotlin.collections.Map" -> {
                    type.arguments.forEach { it.type?.resolve()?.let(::visitOutputType) }
                    return
                }

                "kotlin.Pair" -> {
                    type.arguments.forEach { it.type?.resolve()?.let(::visitOutputType) }
                    return
                }
            }
            if (decl.classKind == ClassKind.ENUM_CLASS) {
                enums.putIfAbsent(qName, decl)
                return
            }
            if (qName in outputs) return
            outputs[qName] = decl

            if (Modifier.SEALED in decl.modifiers) {
                decl.getSealedSubclasses()
                    .sortedBy { it.qualifiedName?.asString().orEmpty() }
                    .forEach { sub ->
                        visitOutputType(sub.asStarProjectedType())
                    }
            } else if (decl.classKind != ClassKind.OBJECT) {
                for (prop in decl.publicOutputProperties()) {
                    visitOutputType(prop.type.resolve())
                }
            }
        }

        fun visitInputType(type: KSType) {
            if (type.isError) {
                logger.error("Unresolved input type: $type")
                return
            }
            if (type.isFunctionType) {
                return
            }
            val decl = type.declaration as? KSClassDeclaration ?: return
            val qName = decl.qualifiedName?.asString() ?: return
            if (qName in primitiveTypes || qName in sessionStoreTypes || qName == THROWABLE_QNAME || qName == MEDIA_SOURCE_QNAME) {
                return
            }
            when (qName) {
                "kotlin.collections.List", "kotlin.collections.Set", "kotlin.collections.Collection", "kotlin.Array" -> {
                    type.arguments.firstOrNull()?.type?.resolve()?.let(::visitInputType)
                    return
                }

                "kotlin.collections.Map" -> {
                    type.arguments.forEach { it.type?.resolve()?.let(::visitInputType) }
                    return
                }

                "kotlin.Pair" -> {
                    type.arguments.forEach { it.type?.resolve()?.let(::visitInputType) }
                    return
                }
            }
            if (decl.classKind == ClassKind.ENUM_CLASS) {
                enums.putIfAbsent(qName, decl)
                return
            }
            if (qName in inputs) return
            inputs[qName] = decl

            if (Modifier.SEALED in decl.modifiers) {
                decl.getSealedSubclasses()
                    .sortedBy { it.qualifiedName?.asString().orEmpty() }
                    .forEach { sub ->
                        if (sub.classKind != ClassKind.OBJECT) {
                            sub.primaryConstructor?.parameters?.forEach { param ->
                                visitInputType(param.type.resolve())
                            }
                        }
                    }
            } else if (decl.classKind != ClassKind.OBJECT) {
                decl.primaryConstructor?.parameters?.forEach { param ->
                    visitInputType(param.type.resolve())
                }
            }
        }

        // 4. Walk extra output & input roots
        for (decl in extraOutputDecls) {
            visitOutputType(decl.asStarProjectedType())
        }
        for (decl in extraInputDecls) {
            visitInputType(decl.asStarProjectedType())
        }

        // 5. Walk every public method on every API class
        for (entry in resolvedApis) {
            for (fn in entry.declaration.publicApiMethods(entry.superApi)) {
                fn.returnType?.resolve()?.let(::visitOutputType)
                for (param in fn.parameters) {
                    visitInputType(param.type.resolve())
                }
            }
        }

        return TypeGraph(
            targetPackage = targetPackage,
            apis = resolvedApis,
            enums = enums.values.sortedBy { it.qualifiedName?.asString().orEmpty() },
            outputTypes = outputs.values.toList(),
            inputTypes = inputs.values.toList(),
        )
    }

    internal fun KSDeclaration.isPublicApi(): Boolean =
        Modifier.PUBLIC in modifiers ||
            (Modifier.INTERNAL !in modifiers && Modifier.PRIVATE !in modifiers && Modifier.PROTECTED !in modifiers)

    internal fun KSClassDeclaration.publicApiMethods(superApi: KSClassDeclaration?): List<KSFunctionDeclaration> {
        val superMethodKeys = superApi?.getDeclaredFunctions()
            ?.filter { it.isPublicApi() && it.simpleName.asString() !in skippedMethodNames }
            ?.map { it.signatureKey() }
            ?.toSet()
            ?: emptySet()

        return getDeclaredFunctions()
            .filter { fn ->
                fn.isPublicApi() &&
                    fn.extensionReceiver == null &&
                    fn.simpleName.asString() !in skippedMethodNames &&
                    !fn.isConstructor() &&
                    fn.signatureKey() !in superMethodKeys
            }
            .sortedWith(
                compareBy<KSFunctionDeclaration>(
                    { it.simpleName.asString() },
                    { it.parameters.size },
                    { it.parameters.joinToString(",") { p -> p.name?.asString().orEmpty() } },
                ),
            )
            .toList()
    }

    internal fun KSFunctionDeclaration.signatureKey(): String =
        "${simpleName.asString()}(${
            parameters.joinToString(",") { p ->
                val t = p.type.resolve()
                "${t.declaration.qualifiedName?.asString()}${if (t.isMarkedNullable) "?" else ""}"
            }
        })"

    internal fun KSClassDeclaration.publicOutputProperties(): List<KSPropertyDeclaration> {
        val ctorOrder = primaryConstructor?.parameters
            ?.mapIndexedNotNull { idx, p -> p.name?.asString()?.let { it to idx } }
            ?.toMap()
            ?: emptyMap()

        return getAllProperties()
            .filter { prop ->
                prop.isPublicApi() &&
                    prop.extensionReceiver == null &&
                    prop.simpleName.asString() != "Companion"
            }
            .sortedWith(
                compareBy<KSPropertyDeclaration>(
                    { ctorOrder[it.simpleName.asString()] ?: Int.MAX_VALUE },
                    { it.simpleName.asString() },
                ),
            )
            .toList()
    }
}

internal fun KSClassDeclaration.flatSimpleName(): String {
    val parts = ArrayDeque<String>()
    var current: KSDeclaration? = this
    while (current is KSClassDeclaration) {
        parts.addFirst(current.simpleName.asString())
        current = current.parentDeclaration
    }
    return parts.joinToString("")
}

internal fun KSClassDeclaration.jsExportName(): String = flatSimpleName()
internal fun KSClassDeclaration.jsClassName(): String = "Js${flatSimpleName()}"
internal fun KSClassDeclaration.jsInputExportName(): String = "${flatSimpleName()}Input"
internal fun KSClassDeclaration.jsInputInterfaceName(): String = "Js${flatSimpleName()}Input"
internal fun KSClassDeclaration.coreFqName(): String = qualifiedName!!.asString()
