// Runs each agent on a small project with a planted mistake in its field, in a real Claude Code session, and grades it.
//
//   node evals/agents/run.mjs [agent ...] [--without-agents] [--model haiku] [--jobs 5] [--out folder]
//
// This starts one paid session per agent. "--without-agents" gives the same tasks to plain Claude, for comparison.
// Some cases try a command, such as /team, instead of a single agent. Each answer and the full log are kept.
import { spawn, spawnSync } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { parseArgs } from 'node:util';
import { findingsIn, grade, saidIn } from './grade.mjs';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const PLUGIN = path.resolve(HERE, '../..');
const CASES = path.join(HERE, 'cases');
/** Cases that try a command of the plugin. All other cases are named after an agent. */
const COMMANDS = ['attack-lab', 'big-o', 'graph-view', 'ibrah', 'premortem', 'team'];
const TIMEOUT_MS = 360_000;
const FORMAT = 'Write each problem as "[Critical|Major|Minor] file:line: what is wrong", then why, then the fix.';

const { values: options, positionals } = parseArgs({
  allowPositionals: true,
  options: {
    'without-agents': { type: 'boolean', default: false }, model: { type: 'string', default: 'haiku' },
    jobs: { type: 'string', default: '5' }, out: { type: 'string' },
  },
});
const arm = options['without-agents'] ? 'plain' : 'agent';
const out = path.resolve(options.out ?? fs.mkdtempSync(path.join(os.tmpdir(), 'agent-evals-')));
const queue = positionals.length > 0 ? [...positionals] : fs.readdirSync(CASES).sort();
const total = queue.length;
let passed = 0;
await Promise.all(Array.from({ length: Number(options.jobs) }, async () => {
  for (let name = queue.shift(); name; name = queue.shift()) {
    const result = await runCase(name).catch((error) => ({ checks: { [`the case ran: ${error.message}`]: false } }));
    const failed = Object.entries(result.checks).filter(([, ok]) => !ok).map(([check]) => check);
    passed += failed.length === 0;
    console.log(`${failed.length === 0 ? 'PASS' : 'FAIL'}  ${arm}  ${name}  ${result.seconds ?? '?'}s  $${result.cost?.toFixed(4) ?? '?'}${result.serious === undefined ? '' : `  ${result.serious} serious findings`}`
      + failed.map((check) => `\n      not met: ${check}`).join(''));
  }
}));
console.log(`${passed}/${total} passed (${arm}). Answers are in ${out}`);
process.exitCode = passed === total ? 0 : 1;

async function runCase(name) {
  const here = path.join(CASES, name);
  const files = path.join(here, 'files');
  const { default: spec } = await import(pathToFileURL(path.join(here, 'case.mjs')));
  const dir = path.join(out, `${name}-${arm}`, 'project');
  fs.cpSync(files, dir, { recursive: true });
  run('git', ['init', '-q'], { cwd: dir });
  run('git', ['add', '-A'], { cwd: dir });
  run('git', ['-c', 'user.name=eval', '-c', 'user.email=eval@example.com', 'commit', '-qm', 'Start'], { cwd: dir });
  const env = { ...process.env, IBRAH_HOME: path.join(out, `${name}-${arm}`, 'ibrah') };
  for (const inherited of ['CLAUDECODE', 'CLAUDE_PROJECT_DIR', 'CLAUDE_CODE_ENTRYPOINT']) {
    delete env[inherited];
  }
  const script = path.join(PLUGIN, 'skills/ibrah/scripts/ibrah.mjs');
  const tools = {
    dir, files, here, run,
    ibrah: (...args) => run('node', [script, ...args, '--project', dir], { env }),
    hook: (event) => run('node', [script, 'hook'], { env, input: JSON.stringify({ cwd: dir, ...event }) }),
  };
  spec.setup?.(tools);

  const start = Date.now();
  const task = arm === 'plain' && spec.report ? `${spec.task}\n${FORMAT}` : spec.task;
  const answer = await ask(task, { name, dir, env });
  fs.writeFileSync(path.join(out, `${name}-${arm}`, 'answer.md'), answer.text);
  fs.writeFileSync(path.join(out, `${name}-${arm}`, 'log.jsonl'), answer.log);
  return {
    seconds: Math.round((Date.now() - start) / 1000),
    cost: answer.cost,
    serious: spec.report ? findingsIn(answer.text).filter(({ severity }) => severity !== 'minor').length : undefined,
    checks: { ...grade(spec, answer.text), ...await spec.check?.({ ...tools, arm, started: answer.started, log: answer.log, text: answer.text }) },
  };
}

function ask(task, { name, dir, env }) {
  const args = ['-p', '--model', options.model, '--output-format', 'stream-json', '--verbose', '--setting-sources', 'project',
    '--strict-mcp-config', '--no-session-persistence', '--max-budget-usd', '1', '--permission-mode', 'acceptEdits',
    '--allowedTools', 'Bash(node *)', 'Bash(python *)', 'Bash(javac *)', 'Bash(java *)', 'Bash(sh build.sh)',
    'Bash(cd *)', 'Bash(mkdir *)', 'Bash(diff *)', 'Bash(cmp *)', 'Bash(git status *)', 'Bash(git diff *)',
    '--disallowedTools', 'PowerShell'];
  if (arm === 'agent') {
    args.push('--plugin-dir', PLUGIN, ...(COMMANDS.includes(name) ? [] : ['--agent', `java-dsa-skill:${name}`]));
  }
  return new Promise((resolve, reject) => {
    const child = spawn(claudeProgram(), args, { cwd: dir, env, detached: process.platform !== 'win32' });
    const timer = setTimeout(() => stopWithChildren(child.pid), TIMEOUT_MS);
    let stdout = '';
    let stderr = '';
    child.stdout.setEncoding('utf8').on('data', (chunk) => { stdout += chunk; });
    child.stderr.setEncoding('utf8').on('data', (chunk) => { stderr += chunk; });
    child.on('error', reject);
    child.on('close', (code) => {
      clearTimeout(timer);
      const entries = stdout.split('\n').filter((line) => line.endsWith('}')).map((line) => JSON.parse(line));
      const result = entries.findLast((entry) => entry.type === 'result');
      if (!result) {
        reject(new Error(`claude stopped with code ${code ?? 'none (too slow)'}: ${(stderr || stdout).slice(-300)}`));
        return;
      }
      const started = entries.flatMap((entry) => (entry.type === 'assistant' ? entry.message.content : []))
        .filter((block) => block.type === 'tool_use' && block.name === 'Agent').map((block) => block.input.subagent_type ?? '');
      resolve({ text: saidIn(entries), cost: result.total_cost_usd, log: stdout, started });
    });
    child.stdin.end(COMMANDS.includes(name) && arm === 'agent' ? `/java-dsa-skill:${name} ${task}` : task);
  });
}

/** A session that is too slow is usually waiting for a program it started, so that has to stop too. */
function stopWithChildren(pid) {
  if (process.platform === 'win32') {
    spawnSync('taskkill', ['/pid', String(pid), '/t', '/f']);
  } else {
    process.kill(-pid);
  }
}

/** Node cannot start the .cmd file that npm installs on Windows without a shell, so find the program behind it. */
function claudeProgram() {
  if (process.env.CLAUDE_BIN || process.platform !== 'win32') {
    return process.env.CLAUDE_BIN ?? 'claude';
  }
  for (const folder of process.env.PATH.split(path.delimiter)) {
    for (const candidate of ['claude.exe', 'node_modules/@anthropic-ai/claude-code/bin/claude.exe']) {
      if (fs.existsSync(path.join(folder, candidate))) {
        return path.join(folder, candidate);
      }
    }
  }
  throw new Error('claude.exe was not found; set CLAUDE_BIN');
}

/** Returns what the program printed. With mayFail, that includes its errors, and a failure is not an exception. */
function run(program, args, { mayFail = false, ...rest } = {}) {
  const result = spawnSync(program, args, { encoding: 'utf8', timeout: 60_000, maxBuffer: 64 * 1024 * 1024, ...rest });
  if (mayFail && !result.error) {
    return result.stdout + result.stderr;
  }
  if (result.error || result.status !== 0) {
    throw new Error(`${program} failed: ${(result.error?.message ?? result.stdout + result.stderr).slice(0, 400)}`);
  }
  return result.stdout;
}
