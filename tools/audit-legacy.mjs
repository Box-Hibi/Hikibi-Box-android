import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { execFileSync } from 'node:child_process';

// Read the immutable reference, never the modified working tree.
const ref = 'v0.58';
const git = (...args) => execFileSync('git', args, { encoding: 'utf8', maxBuffer: 16 * 1024 * 1024 });
const paths = git('ls-tree', '-r', '--name-only', ref).trim().split(/\r?\n/);
const source = new Map(paths.filter(p => /\.(java|kt|js|css|html|xml|gradle|yml|md)$/.test(p))
  .map(p => [p, git('show', `${ref}:${p}`)]));
const matches = (s, re) => [...new Set([...s.matchAll(re)].map(m => m[1]))].sort();
const java = source.get('app/src/main/java/com/hikibi/box/MainActivity.java');
const bridge = matches(java, /@JavascriptInterface\s+public\s+\w+\s+(\w+)\(/g);
const scripts = [...source].filter(([p]) => p.endsWith('.js'));
const calls = [...new Set(scripts.flatMap(([,s]) => matches(s, /\b(?:N|window\.Native)\?*\.(\w+)\s*\(/g)))].sort();
const html = source.get('app/src/main/assets/index.html');
const report = {
  reference: ref, commit: git('rev-parse', ref).trim(),
  scriptLoadOrder: [...html.matchAll(/<script src="([^"]+)"/g)].map(m => m[1]),
  bridgeMethods: bridge, nativeCalls: calls,
  missingBridgeMethods: calls.filter(x => !bridge.includes(x)),
  files: [...source].map(([file, text]) => ({
    file, bytes: Buffer.byteLength(text), sha256: crypto.createHash('sha256').update(text).digest('hex'),
    namedFunctions: matches(text, /\bfunction\s+(\w+)\s*\(/g),
    nativeMethods: matches(text, /(?:public|private|protected|static|@JvmStatic)\s+(?:static\s+|synchronized\s+|final\s+)*(?:[\w<>\[\].]+\s+)+(\w+)\s*\(/g),
    storageKeys: matches(text, /(?:get|put|getItem|setItem)\(\s*['"]([^'"]+)['"]/g),
    preferences: matches(text, /getSharedPreferences\("([^"]+)"/g),
    emittedEvents: matches(text, /emit\("([^"]+)"/g)
  }))
};
fs.mkdirSync('docs/native-rebuild', { recursive: true });
fs.writeFileSync('docs/native-rebuild/legacy-inventory.json', JSON.stringify(report, null, 2) + '\n');
console.log(JSON.stringify({ files: report.files.length, scripts: report.scriptLoadOrder.length, bridgeMethods: bridge.length, missingBridgeMethods: report.missingBridgeMethods }));
