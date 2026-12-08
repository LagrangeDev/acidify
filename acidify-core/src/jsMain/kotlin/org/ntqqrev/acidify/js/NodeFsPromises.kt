@file:JsModule("node:fs/promises")

package org.ntqqrev.acidify.js

import kotlin.js.Promise

internal external fun stat(path: String, options: dynamic = definedExternally): Promise<NodeBigIntStats>

internal external fun open(path: String, flags: String): Promise<NodeFileHandle>
