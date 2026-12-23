import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { handleHook } from '../scripts/lib/hooks.mjs';
import { runCommand } from '../scripts/lib/cli.mjs';

/** A throwaway project and a throwaway ibrah home, so a test never touches the real one. */
export function sandbox(t) {
  const base = fs.realpathSync.native(fs.mkdtempSync(path.join(os.tmpdir(), 'ibrah-test-')));
  const root = path.join(base, 'project');
  fs.mkdirSync(path.join(root, '.git'), { recursive: true });
  const before = { home: process.env.IBRAH_HOME, project: process.env.CLAUDE_PROJECT_DIR,
    entrypoint: process.env.CLAUDE_CODE_ENTRYPOINT };
  process.env.IBRAH_HOME = path.join(base, 'home');
  delete process.env.CLAUDE_PROJECT_DIR;
  delete process.env.CLAUDE_CODE_ENTRYPOINT;
  t.after(() => {
    restore('IBRAH_HOME', before.home);
    restore('CLAUDE_PROJECT_DIR', before.project);
    restore('CLAUDE_CODE_ENTRYPOINT', before.entrypoint);
    fs.rmSync(base, { recursive: true, force: true });
  });
  const hook = (event, fields = {}) =>
    handleHook({ hook_event_name: event, session_id: 's1', cwd: root, ...fields })?.hookSpecificOutput ?? null;
  return {
    base,
    root,
    hook,
    lessonsDir: path.join(root, '.ibrah', 'lessons'),
    run: (...args) => runCommand([...args, '--project', root]),
    fail: (command, error, fields = {}) =>
      hook('PostToolUseFailure', { tool_name: 'Bash', tool_input: { command }, error: `Exit code 1\n${error}`, ...fields }),
  };
}

function restore(name, value) {
  if (value === undefined) {
    delete process.env[name];
  } else {
    process.env[name] = value;
  }
}

export const LESSON = ['--title', 'requests is not installed', '--problem', 'The script stops at import',
  '--cause', 'The package is missing from requirements.txt', '--fix', 'Add it there and run pip install -r'];
