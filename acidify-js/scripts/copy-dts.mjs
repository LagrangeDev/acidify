import fs from 'node:fs';

fs.copyFileSync(
  'build/dist/js/productionLibrary/acidify-acidify-js.d.mts',
  'dist/acidify-acidify-js.d.ts',
);
console.log('Copied DTS to dist');
