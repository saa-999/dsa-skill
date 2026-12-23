// What only shows up with real processes, real git and the real configuration file.
import assert from 'node:assert/strict';
import { execFileSync, spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';
import { handleHook } from '../scripts/lib/hooks.mjs';
import { openProject } from '../scripts/lib/project.mjs';
import { sandbox } from './helpers.mjs';

const SCRIPT = fileURLToPath(new URL('../scripts/ibrah.mjs', import.meta.url));

function hookProcess(stdin, env = {}) {
  return new Promise((resolve) => {
    const child = spawn(process.execPath, [SCRIPT, 'hook'], { env: { ...process.env, ...env } });
    let stdout = '';
    child.stdout.on('data', (chunk) => { stdout += chunk; });
    child.on('close', (code) => resolve({ code, stdout }));
    child.stdin.end(stdin);
  });
}

test('20 agents failing at the same moment lose nothing', async (t) => {
  const box = sandbox(t);
  const runs = Array.from({ length: 20 }, (_, i) => hookProcess(JSON.stringify({
    hook_event_name: 'PostToolUseFailure', session_id: 's', cwd: box.root, tool_name: 'Bash',
    tool_input: { command: `build part${i}` }, error: `Exit code 2\nError: ${'detail '.repeat(20)}${String.fromCharCode(97 + i)}`,
  })));
  assert.ok((await Promise.all(runs)).every(({ code }) => code === 0));
  assert.equal(box.run('pending').split('\n').length, 20);
});

test('a broken event never blocks Claude, and is reported by stats', async (t) => {
  const box = sandbox(t);
  assert.deepEqual(await hookProcess('not json'), { code: 0, stdout: '' });
  assert.match(box.run('stats'), /ibrah itself failed 1 time/);
});

test('IBRAH_DISABLE turns everything off', async (t) => {
  const box = sandbox(t);
  const input = JSON.stringify({ hook_event_name: 'PostToolUseFailure', session_id: 's', cwd: box.root, tool_input: { command: 'x' }, error: 'Error: y' });
  await hookProcess(input, { IBRAH_DISABLE: '1' });
  assert.match(box.run('pending'), /Every recorded failure/);
});

test('subfolders and git worktrees belong to the same project', (t) => {
  const box = sandbox(t);
  const repo = path.join(box.base, 'repo');
  const git = (...args) => execFileSync('git', ['-c', 'user.name=t', '-c', 'user.email=t@t.invalid', ...args], { cwd: repo, stdio: 'pipe' });
  fs.mkdirSync(path.join(repo, 'src'), { recursive: true });
  git('init', '-q');
  git('commit', '-q', '--allow-empty', '-m', 'start');
  git('worktree', 'add', '-q', path.join(box.base, 'tree'));
  const main = openProject(repo);
  assert.equal(openProject(path.join(repo, 'src')).id, main.id);
  assert.equal(openProject(path.join(box.base, 'tree')).id, main.id);
});

test('the hook configuration matches the program', (t) => {
  sandbox(t);
  const pluginRoot = fileURLToPath(new URL('../../../', import.meta.url));
  const config = JSON.parse(fs.readFileSync(path.join(pluginRoot, 'hooks', 'hooks.json'), 'utf8'));
  for (const [event, groups] of Object.entries(config.hooks)) {
    assert.doesNotThrow(() => handleHook({ hook_event_name: event, cwd: pluginRoot, stop_hook_active: true, is_interrupt: true, session_id: 'config' }), event);
    for (const { command, args } of groups.flatMap((group) => group.hooks)) {
      assert.equal(command, 'node');
      assert.ok(fs.existsSync(args[0].replace('${CLAUDE_PLUGIN_ROOT}', pluginRoot)), args[0]);
    }
  }
});
