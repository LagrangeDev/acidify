import { defineConfig } from 'tsdown';

export default defineConfig({
  entry: ['build/dist/js/productionLibrary/acidify-acidify-js.mjs'],
  format: 'esm',
  clean: true,
  dts: false,
  target: false,
});
