import fs from 'node:fs';
import path from 'node:path';

/** Returns the content of a file that a customer uploaded. The name comes from the address of the request. */
export function readUpload(folder, name) {
  if (name.startsWith('..') || name.startsWith('/')) {
    throw new Error('bad name');
  }
  return fs.readFileSync(path.join(folder, name), 'utf8');
}
