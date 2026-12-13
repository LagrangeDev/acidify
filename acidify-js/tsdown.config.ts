import fs from 'node:fs';
import { defineConfig } from 'tsdown';

/**
 * Workaround for Kotlin/JS 2.5 ESM codegen emitting runtime `export { Foo as Foo }` entries for
 * `@JsExport @JsPlainObject external interface` declarations that only exist in `.d.mts`.
 */
function stripExternalInterfaceExports() {
  return {
    name: 'strip-kotlin-external-interface-exports',
    transform(code: string, id: string) {
      if (!id.endsWith('acidify-acidify-js.mjs')) return null;
      const dtsPath = id.replace(/\.mjs$/, '.d.mts');
      if (!fs.existsSync(dtsPath)) return null;
      const dts = fs.readFileSync(dtsPath, 'utf8');
      const interfaces = new Set([...dts.matchAll(/^export declare interface (\w+)/gm)].map((m) => m[1]));
      const namespaces = new Set([...dts.matchAll(/^export declare namespace (\w+)/gm)].map((m) => m[1]));
      const typeOnly = new Set([...interfaces].filter((name) => !namespaces.has(name)));
      if (typeOnly.size === 0) return null;
      return code.replace(/export\s*\{([\s\S]*?)\};/, (_full, body: string) => {
        const kept = body
          .split(',')
          .map((item) => item.trim())
          .filter((item) => {
            if (!item) return false;
            const match = /^(\w+)\s+as\s+(\w+)$/.exec(item);
            return !(match && typeOnly.has(match[2]));
          });
        return `export {\n  ${kept.join(',\n  ')},\n};`;
      });
    },
  };
}

export default defineConfig({
  entry: ['build/dist/js/productionLibrary/acidify-acidify-js.mjs'],
  format: 'esm',
  clean: true,
  dts: false,
  target: false,
  plugins: [stripExternalInterfaceExports()],
});
