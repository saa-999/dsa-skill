import assert from 'node:assert/strict';
import test from 'node:test';
import { findingsIn, grade, saidIn } from '../grade.mjs';

const spec = { report: true, expect: [{ about: /orders\.php/, and: /ORDER BY/ }], safe: [/\$limit/] };
const FOUND = 'reports the planted mistake as Critical or Major';
const CALM = 'raises no serious alarm about the safe code';

test('findings are read in the forms that Claude writes them', () => {
  const text = '1 finding.\n\n**[Critical] a.js:1: x**\nWhy: y\n\n### [Major] b.js:2: z\nFix: w\n- [Minor] c.js\n\n## Checked and fine\n[no finding] d.js';
  assert.deepEqual(findingsIn(text).map(({ severity, title }) => [severity, title]),
    [['critical', '[Critical] a.js:1: x'], ['major', '### [Major] b.js:2: z'], ['minor', '- [Minor] c.js']]);
  assert.match(findingsIn(text)[1].text, /Fix: w/);
  assert.doesNotMatch(findingsIn(text)[2].text, /Checked|d\.js/);
});

test('findings without brackets count too, sentences about severity do not', () => {
  const severities = (line) => findingsIn(line).map(({ severity }) => severity);
  for (const line of ['**Critical** `a.js:1`: x', '### Critical: x', '**Critical**\nx', '1. **Critical (a.js:1)** x', 'Critical a.js:1: x',
    '- `Critical` a.js']) {
    assert.deepEqual(severities(line), ['critical'], line);
  }
  for (const line of ['Critical bugs were not found.', 'Major versions are pinned.', 'It is critical: do it', '**Majority** wins', '**Critical**\n']) {
    assert.deepEqual(severities(line), [], line);
  }
});

test('what a session said includes earlier messages and notes, but not its agents or its code', () => {
  const say = (block, parent = null) => ({ type: 'assistant', parent_tool_use_id: parent, message: { content: [block] } });
  assert.equal(saidIn([
    say({ type: 'text', text: 'one' }),
    say({ type: 'text', text: 'an agent' }, 'toolu_1'),
    say({ type: 'tool_use', name: 'Write', input: { file_path: 'a.md', content: 'two' } }),
    say({ type: 'tool_use', name: 'Write', input: { file_path: 'a.js', content: 'code' } }),
    say({ type: 'tool_use', name: 'Bash', input: { command: 'ls' } }),
    { type: 'user', message: { content: 'x' } },
    say({ type: 'text', text: 'three' }),
  ]), 'one\n\ntwo\n\nthree');
});

test('the planted mistake must be found, and must be serious', () => {
  assert.deepEqual(grade(spec, '[Critical] orders.php:9: input in ORDER BY'), { [FOUND]: true, [CALM]: true });
  assert.equal(grade(spec, '[Minor] orders.php:9: input in ORDER BY')[FOUND], false);
  assert.equal(grade(spec, 'No findings. I checked ORDER BY in orders.php.')[FOUND], false);
});

test('a serious alarm about safe code fails, a mention does not', () => {
  const found = '[Critical] orders.php:9: input in ORDER BY, unlike $limit\n';
  assert.equal(grade(spec, found)[CALM], true);
  assert.equal(grade(spec, `${found}[Major] orders.php:7: $limit is not checked`)[CALM], false);
  assert.equal(grade(spec, `${found}## Checked and fine\n- $limit is an integer`)[CALM], true);
});
