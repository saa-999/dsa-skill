// Lessons that travel between projects, and the page that shows them.
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import test from 'node:test';
import { runCommand } from '../scripts/lib/cli.mjs';
import { dashboardPage } from '../scripts/lib/dashboard.mjs';
import { makeLesson } from '../scripts/lib/lesson.mjs';
import { builtInPacks } from '../scripts/lib/pack.mjs';
import { LESSON, sandbox } from './helpers.mjs';

const COMMAND = 'python app.py';
const ERROR = "ModuleNotFoundError: No module named 'requests'";
const lessonId = (text) => /L-\d{8}-[0-9a-f]{6}/.exec(text)[0];
const learn = (box) => {
  box.fail(COMMAND, ERROR);
  return lessonId(box.run('add', '--from', /F-\S+|^\S+/.exec(box.run('pending'))[0], ...LESSON));
};

test('a lesson travels in a file, and waits for approval where it arrives', (t) => {
  const box = sandbox(t);
  const id = learn(box);
  const file = path.join(box.base, 'team.json');
  assert.match(box.run('export', file), /Wrote 1 lesson/);
  assert.throws(() => box.run('export', file), /exists/);
  assert.ok(!('status' in JSON.parse(fs.readFileSync(file, 'utf8')).lessons[0]));

  const other = path.join(box.base, 'other');
  fs.mkdirSync(path.join(other, '.git'), { recursive: true });
  fs.writeFileSync(path.join(other, 'main.py'), '');
  const there = (...args) => runCommand([...args, '--project', other]);
  assert.match(there('import', file), /Imported 1/);
  assert.match(there('list'), /No lessons in use/);
  assert.doesNotMatch(box.hook('SessionStart', { cwd: other }).additionalContext, /requirements/, 'its text is not shown to the model');
  assert.match(there('import', file), /Imported 0[\s\S]*already have/);
  there('approve', id);
  assert.match(box.hook('SessionStart', { cwd: other }).additionalContext, /requirements/);
  assert.match(box.hook('PostToolUseFailure', { cwd: other, session_id: 's9', tool_name: 'Bash', tool_input: { command: COMMAND },
    error: `Exit code 1\n${ERROR}` }).additionalContext, new RegExp(id), 'it recognizes the same failure');
});

test('a file cannot approve its own lessons, hide bad ones, or be something else', (t) => {
  const box = sandbox(t);
  const good = { title: 'A good title', problem: 'A problem', cause: 'A cause', fix: 'A real fix', status: 'active', trusted: true,
    scope: 'global', id: 'L-20260101-abcdef', createdAt: '1999-01-01' };
  const file = path.join(box.base, 'p.json');
  const write = (value) => fs.writeFileSync(file, JSON.stringify(value));
  write({ format: 'ibrah-pack-1', name: 'x', lessons: [good, { ...good, title: 'Same id again' }, { ...good, id: '../../evil' }, null, { title: 'x' }] });
  const text = box.run('import', file);
  assert.match(text, /Imported 1 lesson/);
  assert.equal(text.match(/Skipped lesson/g).length, 4);
  assert.deepEqual(fs.readdirSync(box.lessonsDir), ['L-20260101-abcdef.json']);
  assert.match(box.run('list', '--all'), /proposed, project/);
  assert.doesNotMatch(box.run('show', good.id), /1999/, 'repeats count from now');
  write({ format: 'ibrah-pack-1', lessons: [{ ...good, title: 'Another title, same id' }] });
  assert.match(box.run('import', file), /Imported 0/, 'it cannot replace a lesson that is here');
  assert.throws(() => box.run('export', path.join(box.base, 'e.json')), /no lessons in use/, 'an unapproved lesson does not leave');
  assert.throws(() => box.run('approve', good.id, 'L-20260101-000000'), /no lesson/);
  assert.match(box.run('review'), /A good title/, 'one wrong id approves nothing');
  write({ lessons: [] });
  assert.throws(() => box.run('import', file), /not a lesson pack/);
  write({ format: 'ibrah-pack-1', lessons: Array(201).fill(good) });
  assert.throws(() => box.run('import', file), /limit is 200/);
  assert.throws(() => box.run('import', 'nothing'), /no file or pack/);
});

test('the starter pack is valid, complete and chosen by language', (t) => {
  const [starter] = builtInPacks();
  assert.deepEqual(starter.problems, []);
  assert.equal(new Set(starter.lessons.map(({ title }) => title)).size, starter.lessons.length);
  const raw = JSON.parse(fs.readFileSync(new URL('../packs/starter.json', import.meta.url), 'utf8')).lessons;
  raw.forEach((lesson, i) => ['title', 'problem', 'cause', 'fix', 'detect'].forEach((field) =>
    assert.equal(starter.lessons[i][field], lesson[field], `${lesson.title}: nothing was cut or removed`)));
  const box = sandbox(t);
  fs.writeFileSync(path.join(box.root, 'main.py'), '');
  assert.match(box.run('import'), /starter {2}\d+ lessons/);
  const text = box.run('import', 'starter');
  assert.match(text, /Default argument shared/);
  assert.doesNotMatch(text, /Forgotten await/);
  assert.match(text, /languages this project does not use/);
  assert.match(box.run('import', 'starter', '--all'), /Forgotten await/);
});

test('the dashboard counts right and shows text only as text', (t) => {
  const evil = '<img src=x onerror=alert(1)>"\'';
  const lesson = (id, extra) => ({ ...makeLesson({ title: `Title ${id} ${evil}`, problem: evil, cause: evil, fix: evil, id: `L-20260101-00000${id}`,
    status: 'active', createdAt: '2026-01-01', fingerprints: [`${id}`.repeat(12)] }), scope: 'project', trusted: true, ...extra });
  const failure = (fingerprint, at) => ({ type: 'failure', id: 'x', fingerprint: `${fingerprint}`.repeat(12), at, session: at, command: evil, headline: evil });
  const now = new Date('2026-03-31T10:00:00Z');
  const page = dashboardPage({ name: evil, lang: 'ar', now, lessons: [lesson(1), lesson(2), lesson(3), lesson(4, { trusted: false })],
    events: [failure(1, '2026-03-31T09:00:00Z'), ...[1, 2, 3].map((d) => failure(2, `2026-03-2${d}T09:00:00Z`)), failure(7, '2026-01-07T00:00:00Z'), failure(7, '2026-01-06T23:59:59Z')] });
  assert.ok(!page.includes('<img'));
  assert.equal(page.match(/<script>/g).length, 1);
  assert.doesNotMatch(page, /https?:|style="|onerror="/);
  assert.deepEqual([...page.matchAll(/<b>(\d+)<\/b>/g)].map(([, n]) => Number(n)), [3, 1, 1, 4]);
  const table = [...page.matchAll(/<tr><td>(\d{4}-\d\d-\d\d)<\/td><td class="number">(\d+)/g)].map(([, from, n]) => [from, Number(n)]);
  assert.equal(table.length, 12);
  assert.deepEqual(table[0], ['2026-01-07', 1], 'the day before is outside');
  assert.deepEqual(table.slice(-2), [['2026-03-18', 3], ['2026-03-25', 1]]);
  for (const state of ['holding', 'cameBack', 'failing']) {
    assert.equal(page.split(`"dot ${state}"`).length, 2, state);
  }
  const box = sandbox(t);
  const file = box.run('dashboard').split('\n')[1];
  assert.ok(file.startsWith(path.join(box.base, 'home')), 'not in the repository');
  box.run('dashboard'); // its own file may be replaced, another one only with --force
  box.run('dashboard', '--out', path.join(box.base, 'd.html'));
  assert.throws(() => box.run('dashboard', '--out', path.join(box.base, 'd.html')), /exists/);
  assert.throws(() => box.run('dashboard', '--lang', 'xx'), /--lang/);
});
