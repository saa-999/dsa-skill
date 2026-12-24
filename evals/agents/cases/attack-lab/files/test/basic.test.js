import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import test from 'node:test';
import { readUpload } from '../src/files.js';
import { isSlug } from '../src/slug.js';

test('reads an upload', () => {
  const folder = fs.mkdtempSync(path.join(os.tmpdir(), 'uploads-'));
  fs.writeFileSync(path.join(folder, 'a.txt'), 'hello');
  assert.equal(readUpload(folder, 'a.txt'), 'hello');
});

test('knows a page address', () => {
  assert.equal(isSlug('my-first-page'), true);
  assert.equal(isSlug('My page'), false);
});
