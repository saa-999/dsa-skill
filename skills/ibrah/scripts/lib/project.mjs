// Which project are we in, where do its files live, and which languages does it use?
import crypto from 'node:crypto';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';

export function ibrahHome() {
  return process.env.IBRAH_HOME || path.join(os.homedir(), '.ibrah');
}

/**
 * Lessons live in the project so a team can review and share them in git. Raw failures live in the home folder:
 * they are command output, which does not belong in a repository.
 */
export function openProject(startDir) {
  const root = findRoot(startDir);
  const id = crypto.createHash('sha256').update(comparable(root)).digest('hex').slice(0, 12);
  const stateDir = path.join(ibrahHome(), 'projects', id);
  // A repository at the home folder would otherwise share ~/.ibrah with the global lessons.
  const isHome = comparable(root) === comparable(os.homedir());
  return {
    root,
    id,
    stateDir,
    lessonsDir: isHome ? path.join(stateDir, 'lessons') : path.join(root, '.ibrah', 'lessons'),
    globalLessonsDir: path.join(ibrahHome(), 'lessons'),
  };
}

function findRoot(startDir) {
  const start = realPath(path.resolve(startDir));
  for (let dir = start; ; dir = path.dirname(dir)) {
    const git = path.join(dir, '.git');
    if (fs.existsSync(git)) {
      return mainCheckout(dir, git);
    }
    const isHome = comparable(dir) === comparable(os.homedir());
    if (!isHome && fs.existsSync(path.join(dir, '.ibrah', 'lessons'))) {
      return dir;
    }
    if (path.dirname(dir) === dir) {
      return start;
    }
  }
}

/** Agents often work in a temporary git worktree. Its lessons must survive it, so they go to the main checkout. */
function mainCheckout(dir, git) {
  if (!fs.statSync(git).isFile()) {
    return dir;
  }
  const target = /^gitdir:\s*(.+?)\s*$/m.exec(fs.readFileSync(git, 'utf8'))?.[1];
  const main = target && /^(.*)[\\/]\.git[\\/]worktrees[\\/][^\\/]+$/.exec(path.resolve(dir, target))?.[1];
  return main && fs.existsSync(main) ? realPath(main) : dir;
}

function realPath(p) {
  try {
    return fs.realpathSync.native(p);
  } catch {
    return p; // the folder may not exist yet
  }
}

function comparable(p) {
  const real = realPath(p);
  return process.platform === 'win32' ? real.toLowerCase() : real;
}

const LANGUAGE_OF_EXTENSION = {
  '.java': 'java', '.kt': 'kotlin', '.py': 'python', '.js': 'javascript', '.mjs': 'javascript', '.cjs': 'javascript',
  '.jsx': 'javascript', '.ts': 'typescript', '.tsx': 'typescript', '.go': 'go', '.rs': 'rust', '.c': 'c', '.h': 'c',
  '.cpp': 'cpp', '.cc': 'cpp', '.hpp': 'cpp', '.cs': 'csharp', '.dart': 'dart', '.rb': 'ruby', '.php': 'php',
  '.swift': 'swift', '.sql': 'sql', '.sh': 'shell', '.ps1': 'powershell',
};
const SKIPPED_FOLDERS = new Set(['node_modules', 'target', 'build', 'dist', 'out', 'bin', 'obj', 'vendor', 'venv']);

/** Languages found near the top of the tree. Breadth-first and bounded, because it runs at every session start. */
export function detectLanguages(root, { maxDepth = 8, maxEntries = 3000 } = {}) {
  const found = new Set();
  let level = [root];
  let seen = 0;
  for (let depth = 0; depth <= maxDepth && level.length > 0; depth++) {
    const next = [];
    for (const dir of level) {
      for (const entry of readDir(dir)) {
        if (++seen > maxEntries) {
          return found;
        }
        if (entry.isDirectory()) {
          if (!entry.name.startsWith('.') && !SKIPPED_FOLDERS.has(entry.name)) {
            next.push(path.join(dir, entry.name));
          }
        } else {
          const language = LANGUAGE_OF_EXTENSION[path.extname(entry.name).toLowerCase()];
          if (language) {
            found.add(language);
          }
        }
      }
    }
    level = next;
  }
  return found;
}

function readDir(dir) {
  try {
    return fs.readdirSync(dir, { withFileTypes: true });
  } catch {
    return []; // unreadable folder: its languages are simply not detected
  }
}
