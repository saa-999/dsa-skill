import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import path from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';
import { analyse, judge, modelIndex, MODELS } from '../scripts/lib/growth.mjs';
import { measure } from '../scripts/lib/measure.mjs';

const SCRIPT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../scripts/big-o.mjs');
const doubling = (from, count) => Array.from({ length: count }, (_, i) => from * 2 ** i);
const random = (seed) => () => { // mulberry32: the same "noise" in every run
  seed = (seed + 0x6D2B79F5) | 0;
  let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) / 2 ** 32;
};

test('recognizes each growth from exact counts', () => {
  for (const [index, { name, f }] of MODELS.entries()) {
    const sizes = name === '2^n' ? [8, 10, 12, 14, 16, 18, 20] : doubling(16, 10);
    const result = analyse(sizes.map((n) => ({ n, cost: Math.ceil(3 * f(n)) + 5 })), 0);
    assert.ok(result.enough, name);
    assert.equal(result.plausible[0], index, name);
    assert.ok(result.plausible.every((other) => Math.abs(other - index) <= 1), `${name}: ${result.plausible}`);
  }
});

test('with start-up time and noise, the true growth is never ruled out', () => {
  const next = random(7);
  for (const [index, { name, f }] of MODELS.entries()) {
    if (index < 3) {
      continue; // slower than n: a timed run cannot see it behind the start-up
    }
    for (let round = 0; round < 200; round++) {
      const sizes = name === '2^n' ? [12, 14, 16, 18, 20, 22, 23, 24] : doubling(64, 12);
      const top = f(sizes.at(-1));
      const points = sizes.map((n) => ({ n, cost: (40 + 2000 * f(n) / top) * (1 + 0.08 * next()) }));
      const result = analyse(points, 0.08);
      assert.ok(result.enough && result.plausible.includes(index), `${name}: ${result.plausible}`);
      assert.notEqual(judge(result, index), 'BROKEN');
      if (['n^2', 'n^3', '2^n'].includes(name)) {
        assert.equal(judge(result, modelIndex('n log n')), 'BROKEN', name);
      }
    }
  }
});

test('says so when the start-up hides the work', () => {
  const points = doubling(16, 10).map((n) => ({ n, cost: 40 + n / 1000 }));
  assert.equal(analyse(points, 0.08).enough, false);
  assert.equal(judge(analyse(points, 0.08), 3), 'UNDECIDED');
  assert.equal(analyse(doubling(16, 10).map((n) => ({ n, cost: 7 })), 0).plausible[0], 0, 'counted steps that never grow');
});

test('a bound allows slower growth, and reads the usual spellings', () => {
  const linear = { enough: true, plausible: [3] };
  assert.equal(judge(linear, modelIndex('O(n^2)')), 'HOLDS');
  assert.equal(judge(linear, modelIndex('log n')), 'BROKEN');
  assert.equal(judge({ enough: true, plausible: [3, 4] }, 3), 'POSSIBLE');
  assert.equal(modelIndex('O(n²)'), modelIndex('n^2'));
  assert.equal(modelIndex('n*log(n)'), modelIndex('n log n'));
  assert.throws(() => modelIndex('n!'), /unknown growth/);
});

test('a program cannot need less than no time to start', () => {
  const points = [1024, 2048, 4096, 8192, 16384].map((n) => ({ n, cost: n * Math.log2(n) }));
  assert.ok(!analyse(points, 0.08).plausible.includes(modelIndex('n')), 'n fits only with a negative start-up');
});

test('the fastest of several runs counts', () => {
  let calls = 0;
  const run = (_, n) => ({ cost: n * (++calls % 3 === 0 ? 1 : 5), counted: false });
  assert.ok(measure([], { run, max: 1024 }).points.every(({ n, cost }) => cost === n));
});

test('finds usable sizes for a program that explodes, and keeps to its time', () => {
  let clock = 0;
  const run = (_, n, limit) => {
    const ms = 1 + 2 ** n / 1000;
    clock += Math.min(ms, limit);
    return ms > limit ? null : { cost: ms, counted: false };
  };
  const { points } = measure([], { run, now: () => clock });
  assert.ok(points.length >= 6, JSON.stringify(points));
  assert.ok(clock < 90_000, `${clock} ms`);
  assert.equal(MODELS[analyse(points, 0.08).plausible[0]].name, '2^n');
});

const cli = (args, code) => spawnSync(process.execPath, [SCRIPT, ...args, '--', process.execPath, '-e', code, '{n}'], { encoding: 'utf8' });
const COUNT_PAIRS = 'let n = +process.argv[1], c = 0; for (let i = 0; i < n; i++) for (let j = 0; j < i; j++) c++; console.log("cost=" + c)';

test('the command itself: a kept and a broken promise, and clear errors', () => {
  const broken = cli(['--max', '2048', '--fail', '--expect', 'n log n'], COUNT_PAIRS);
  assert.equal(broken.status, 1, broken.stdout + broken.stderr);
  assert.match(broken.stdout, /Measured growth: O\(n\^2\)[\s\S]*BROKEN/);
  assert.equal(cli(['--max', '2048', '--expect', 'n log n'], COUNT_PAIRS).status, 0, 'an answer is not a failure');
  const kept = cli(['--max', '2048', '--fail', '--expect', 'n^2'], COUNT_PAIRS);
  assert.equal(kept.status, 0, kept.stdout);
  assert.match(kept.stdout, /HOLDS/);
  assert.equal(cli(['--max', '16', '--fail'], COUNT_PAIRS).status, 2, 'one size proves nothing');
  const failing = cli([], 'throw new Error("no such file")');
  assert.equal(failing.status, 3);
  assert.match(failing.stderr, /failed for n = 16[\s\S]*no such file/);
  assert.match(cli(['--start', '0'], COUNT_PAIRS).stderr, /whole number/);
  const fixed = spawnSync(process.execPath, [SCRIPT, '--', 'node', '-v'], { encoding: 'utf8' });
  assert.match(fixed.stderr, /does not contain \{n\}/);
});
