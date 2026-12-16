package org.ntqqrev.acidify.js.ksp

import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType

internal class TypeMapper(
    private val graph: TypeGraph,
) {
    private val pkg = graph.targetPackage

    fun jsOutputType(type: KSType): String {
        val nullable = if (type.isMarkedNullable) "?" else ""
        if (type.isFunctionType) {
            val fn = renderFunctionType(type)
            return if (type.isMarkedNullable) "($fn)?" else fn
        }
        val decl = type.declaration as? KSClassDeclaration
            ?: error("Unsupported output declaration: $type")
        val qName = decl.qualifiedName?.asString()
            ?: error("Unnamed output declaration: $type")

        val base = when {
            qName in TypeGraphBuilder.primitiveTypes -> qName.substringAfter("kotlin.")
            qName in TypeGraphBuilder.sessionStoreTypes -> "String"
            qName == TypeGraphBuilder.THROWABLE_QNAME -> "String"
            qName == TypeGraphBuilder.MEDIA_SOURCE_QNAME -> "$pkg.spi.JsMediaSource"
            qName == "kotlin.collections.List" ||
                qName == "kotlin.collections.Set" ||
                qName == "kotlin.collections.Collection" ||
                qName == "kotlin.Array" -> {
                val elem = type.arguments.first().type!!.resolve()
                "Array<${jsOutputType(elem)}>"
            }

            qName == "kotlin.collections.Map" -> {
                val keyType = type.arguments[0].type!!.resolve()
                val valType = type.arguments[1].type!!.resolve()
                if (keyType.declaration.qualifiedName?.asString() == "kotlin.String" &&
                    valType.declaration.qualifiedName?.asString() == "kotlin.String" &&
                    !keyType.isMarkedNullable && !valType.isMarkedNullable
                ) {
                    "Array<$pkg.runtime.JsStringEntry>"
                } else {
                    "Array<$pkg.runtime.JsPair<${jsOutputType(keyType)}, ${jsOutputType(valType)}>>"
                }
            }

            qName == "kotlin.Pair" -> {
                val first = type.arguments[0].type!!.resolve()
                val second = type.arguments[1].type!!.resolve()
                "$pkg.runtime.JsPair<${jsOutputType(first)}, ${jsOutputType(second)}>"
            }

            decl.classKind == ClassKind.ENUM_CLASS -> "$pkg.generated.${decl.jsClassName()}"
            graph.isOutputModel(qName) -> "$pkg.generated.${decl.jsClassName()}"
            else -> error("Unmapped output type: $qName")
        }
        return base + nullable
    }

    fun jsInputType(type: KSType, forceNullable: Boolean = false): String {
        val nullable = if (type.isMarkedNullable || forceNullable) "?" else ""
        if (type.isFunctionType) {
            val fn = renderFunctionType(type)
            return if (type.isMarkedNullable || forceNullable) "($fn)?" else fn
        }
        val decl = type.declaration as? KSClassDeclaration
            ?: error("Unsupported input declaration: $type")
        val qName = decl.qualifiedName?.asString()
            ?: error("Unnamed input declaration: $type")

        val base = when {
            qName in TypeGraphBuilder.primitiveTypes -> qName.substringAfter("kotlin.")
            qName == TypeGraphBuilder.MEDIA_SOURCE_QNAME -> "$pkg.spi.JsMediaSource"
            qName == "kotlin.collections.List" ||
                qName == "kotlin.collections.Set" ||
                qName == "kotlin.collections.Collection" ||
                qName == "kotlin.Array" -> {
                val elem = type.arguments.first().type!!.resolve()
                "Array<${jsInputType(elem)}>"
            }

            decl.classKind == ClassKind.ENUM_CLASS -> "$pkg.generated.${decl.jsClassName()}"
            graph.isInputModel(qName) -> "$pkg.generated.${decl.jsInputInterfaceName()}"
            else -> error("Unmapped input type: $qName")
        }
        return base + nullable
    }

    fun toJsExpr(expr: String, type: KSType): String {
        if (type.isFunctionType) return expr
        val decl = type.declaration as? KSClassDeclaration
            ?: error("Unsupported toJs declaration: $type")
        val qName = decl.qualifiedName?.asString()
            ?: error("Unnamed toJs declaration: $type")

        if (qName in TypeGraphBuilder.primitiveTypes) return expr

        val nonNull = type.makeNotNullable()
        val convertNonNull: (String) -> String = { v ->
            when {
                // Android session 导出默认剔除密码，与 yogurt/JS 桥的安全默认一致；
                // 需要含密码的 JSON 时走 JsAcidifyClient.sessionJson(includePassword = true)
                qName == "org.ntqqrev.acidify.model.AndroidSessionStore" -> "$v.toJson(includePassword = false)"
                qName in TypeGraphBuilder.sessionStoreTypes -> "$v.toJson()"
                qName == TypeGraphBuilder.THROWABLE_QNAME -> "($v.message ?: $v.toString())"
                qName == "kotlin.collections.List" ||
                    qName == "kotlin.collections.Set" ||
                    qName == "kotlin.collections.Collection" ||
                    qName == "kotlin.Array" -> {
                    val elem = type.arguments.first().type!!.resolve()
                    val elemExpr = toJsExpr("it", elem)
                    if (elemExpr == "it") {
                        "$v.toTypedArray()"
                    } else {
                        "$v.map { $elemExpr }.toTypedArray()"
                    }
                }

                qName == "kotlin.collections.Map" -> {
                    val keyType = type.arguments[0].type!!.resolve()
                    val valType = type.arguments[1].type!!.resolve()
                    if (keyType.declaration.qualifiedName?.asString() == "kotlin.String" &&
                        valType.declaration.qualifiedName?.asString() == "kotlin.String" &&
                        !keyType.isMarkedNullable && !valType.isMarkedNullable
                    ) {
                        "$v.entries.map { $pkg.runtime.JsStringEntry(it.key, it.value) }.toTypedArray()"
                    } else {
                        val kExpr = toJsExpr("it.key", keyType)
                        val vExpr = toJsExpr("it.value", valType)
                        "$v.entries.map { $pkg.runtime.JsPair($kExpr, $vExpr) }.toTypedArray()"
                    }
                }

                qName == "kotlin.Pair" -> {
                    val first = type.arguments[0].type!!.resolve()
                    val second = type.arguments[1].type!!.resolve()
                    "$pkg.runtime.JsPair(${toJsExpr("$v.first", first)}, ${toJsExpr("$v.second", second)})"
                }

                decl.classKind == ClassKind.ENUM_CLASS -> "$v.toJs()"
                graph.isOutputModel(qName) -> "$v.toJs()"
                else -> error("Unmapped toJs type: ${nonNull.declaration.qualifiedName?.asString()}")
            }
        }

        return if (type.isMarkedNullable) {
            "$expr?.let { ${convertNonNull("it")} }"
        } else {
            convertNonNull(expr)
        }
    }

    fun toKotlinExpr(expr: String, type: KSType): String {
        if (type.isFunctionType) return expr
        val decl = type.declaration as? KSClassDeclaration
            ?: error("Unsupported toKotlin declaration: $type")
        val qName = decl.qualifiedName?.asString()
            ?: error("Unnamed toKotlin declaration: $type")

        if (qName in TypeGraphBuilder.primitiveTypes) return expr

        val convertNonNull: (String) -> String = { v ->
            when {
                qName == TypeGraphBuilder.MEDIA_SOURCE_QNAME -> "$v.asKotlin()"
                qName == "kotlin.collections.List" || qName == "kotlin.collections.Collection" -> {
                    val elem = type.arguments.first().type!!.resolve()
                    val elemExpr = toKotlinExpr("it", elem)
                    if (elemExpr == "it") {
                        "$v.toList()"
                    } else {
                        "$v.map { $elemExpr }"
                    }
                }

                qName == "kotlin.collections.Set" -> {
                    val elem = type.arguments.first().type!!.resolve()
                    val elemExpr = toKotlinExpr("it", elem)
                    if (elemExpr == "it") {
                        "$v.toSet()"
                    } else {
                        "$v.map { $elemExpr }.toSet()"
                    }
                }

                decl.classKind == ClassKind.ENUM_CLASS -> "$v.toKotlin()"
                graph.isInputModel(qName) -> "$v.toKotlin()"
                else -> error("Unmapped toKotlin type: $qName")
            }
        }

        return if (type.isMarkedNullable) {
            "$expr?.let { ${convertNonNull("it")} }"
        } else {
            convertNonNull(expr)
        }
    }

    private fun renderFunctionType(type: KSType): String {
        val args = type.arguments
        val paramTypes = args.dropLast(1).map { jsOutputType(it.type!!.resolve()) }
        val returnType = jsInputType(args.last().type!!.resolve())
        return "(${paramTypes.joinToString(", ")}) -> $returnType"
    }
}
