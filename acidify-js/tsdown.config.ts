import fs from 'node:fs';
import { defineConfig } from 'tsdown';

function stripExternalInterfaceExportList(code: string, id: string): string {
  if (!id.endsWith('acidify-acidify-js.mjs')) return code;
  const dtsPath = id.replace(/\.mjs$/, '.d.mts');
  if (!fs.existsSync(dtsPath)) return code;
  const dts = fs.readFileSync(dtsPath, 'utf8');
  const interfaces = new Set([...dts.matchAll(/^export declare interface (\w+)/gm)].map((m) => m[1]));
  const namespaces = new Set([...dts.matchAll(/^export declare namespace (\w+)/gm)].map((m) => m[1]));
  const typeOnly = new Set([...interfaces].filter((name) => !namespaces.has(name)));
  if (typeOnly.size === 0) return code;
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
}

/**
 * Loads Kotlin/JS-emitted `.mjs.map` files so Rolldown chains sourcemaps all the way back to `.kt`
 * sources, and applies the external interface export workaround in the same `load` hook (the
 * `export { ... }` block is at EOF so earlier line/column mappings remain exact).
 */
function kotlinJsSourceMapAndExportWorkaround() {
  return {
    name: 'kotlin-js-sourcemap-and-export-workaround',
    load(id: string) {
      if (!id.endsWith('.mjs')) return null;
      const mapPath = `${id}.map`;
      const hasMap = fs.existsSync(mapPath);
      if (!hasMap && !id.endsWith('acidify-acidify-js.mjs')) return null;
      const rawCode = fs.readFileSync(id, 'utf8');
      const code = stripExternalInterfaceExportList(rawCode, id);
      if (!hasMap) return { code };
      return {
        code,
        map: fs.readFileSync(mapPath, 'utf8'),
      };
    },
  };
}

export default defineConfig({
  entry: ['build/dist/js/productionLibrary/acidify-acidify-js.mjs'],
  format: 'esm',
  clean: true,
  dts: false,
  sourcemap: true,
  target: false,
  plugins: [kotlinJsSourceMapAndExportWorkaround()],
});
