package org.ntqqrev.acidify.js.ksp

import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider

class JsBindingsProcessorProvider : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        JsBindingsProcessor(
            codeGenerator = environment.codeGenerator,
            logger = environment.logger,
        )
}
