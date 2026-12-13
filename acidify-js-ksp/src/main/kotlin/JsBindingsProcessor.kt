package org.ntqqrev.acidify.js.ksp

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSType

private const val ANNOTATION_FQN = "org.ntqqrev.acidify.js.GenerateJsBindings"

class JsBindingsProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {
    private var processed = false

    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (processed) return emptyList()

        val annotated = resolver.getSymbolsWithAnnotation(ANNOTATION_FQN).toList()
        if (annotated.isEmpty()) return emptyList()

        val target = annotated.first()
        val annotation = target.annotations.firstOrNull {
            it.annotationType.resolve().declaration.qualifiedName?.asString() == ANNOTATION_FQN
        } ?: return emptyList()

        val clientType = annotation.arguments
            .firstOrNull { it.name?.asString() == "client" }
            ?.value as? KSType
        val clientDecl = clientType?.declaration as? KSClassDeclaration
        if (clientDecl == null) {
            logger.error("@GenerateJsBindings requires a valid 'client' class", target)
            return emptyList()
        }

        @Suppress("UNCHECKED_CAST")
        val extraApiDecls = (annotation.arguments
            .firstOrNull { it.name?.asString() == "extraApis" }
            ?.value as? List<KSType>)
            .orEmpty()
            .mapNotNull { it.declaration as? KSClassDeclaration }

        @Suppress("UNCHECKED_CAST")
        val extraOutputDecls = (annotation.arguments
            .firstOrNull { it.name?.asString() == "extraOutputTypes" }
            ?.value as? List<KSType>)
            .orEmpty()
            .mapNotNull { it.declaration as? KSClassDeclaration }

        @Suppress("UNCHECKED_CAST")
        val extraInputDecls = (annotation.arguments
            .firstOrNull { it.name?.asString() == "extraInputTypes" }
            ?.value as? List<KSType>)
            .orEmpty()
            .mapNotNull { it.declaration as? KSClassDeclaration }

        val targetPackage = (target as? KSClassDeclaration)?.packageName?.asString()
            ?: "org.ntqqrev.acidify.js"

        val graph = TypeGraphBuilder.build(
            targetPackage = targetPackage,
            clientDecl = clientDecl,
            extraApiDecls = extraApiDecls,
            extraOutputDecls = extraOutputDecls,
            extraInputDecls = extraInputDecls,
            logger = logger,
        )

        val originatingFiles = listOfNotNull((target as? KSDeclaration)?.containingFile).toTypedArray()
        val dependencies = Dependencies(aggregating = true, *originatingFiles)
        val mapper = TypeMapper(graph)

        ModelGenerator(graph, mapper, codeGenerator).generate(dependencies)
        ApiGenerator(graph, mapper, codeGenerator).generate(dependencies)

        logger.info(
            "acidify-js-ksp generated bindings for ${graph.apis.size} APIs, " +
                "${graph.enums.size} enums, ${graph.outputTypes.size} output models, " +
                "${graph.inputTypes.size} input models",
        )

        processed = true
        return emptyList()
    }
}
