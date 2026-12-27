import { access, readFile, stat } from 'node:fs/promises';
import { constants } from 'node:fs';
import { resolve } from 'node:path';

const root = resolve(process.cwd(), process.argv[2] || 'dist');
const required = [
  'index.html',
  'manifest.webmanifest',
  'sw.js',
  'icons/app-icon.svg',
  'engine/stockfish-18-lite-single.js',
  'engine/stockfish-18-lite-single.wasm',
  'engine/COPYING.txt',
  'engine/SOURCE.txt',
];

for (const relative of required) {
  const file = resolve(root, relative);
  await access(file, constants.R_OK);
  const info = await stat(file);
  if (!info.isFile() || info.size === 0) throw new Error(`${relative} is missing or empty.`);
  console.log(`✓ ${relative} (${info.size.toLocaleString()} bytes)`);
}

const wasmPath = resolve(root, 'engine/stockfish-18-lite-single.wasm');
const wasm = await readFile(wasmPath);
if (wasm.length < 1_000_000) throw new Error('Stockfish WASM is unexpectedly small.');
if (!wasm.subarray(0, 4).equals(Buffer.from([0x00, 0x61, 0x73, 0x6d]))) {
  throw new Error('Stockfish asset does not have a valid WebAssembly magic header.');
}

const engineJs = await readFile(resolve(root, 'engine/stockfish-18-lite-single.js'), 'utf8');
if (!engineJs.includes('Stockfish.js 18') || !engineJs.includes('GPLv3')) {
  throw new Error('Stockfish worker identity/license header is missing.');
}

const html = await readFile(resolve(root, 'index.html'), 'utf8');
if (!html.includes('Chess Review Studio')) throw new Error('Application title is missing from index.html.');
if (!html.match(/<script[^>]+type="module"/)) throw new Error('Compiled JavaScript entry is missing.');

console.log('\nBuild artifact verification passed.');
