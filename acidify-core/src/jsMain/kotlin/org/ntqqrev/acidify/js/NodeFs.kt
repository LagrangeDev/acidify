@file:JsModule("node:fs")

package org.ntqqrev.acidify.js

import org.khronos.webgl.Uint8Array

internal external fun statSync(path: String, options: dynamic = definedExternally): NodeBigIntStats

internal external fun readFileSync(path: String): Uint8Array
