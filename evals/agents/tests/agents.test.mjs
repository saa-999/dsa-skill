// Fast checks that need no Claude session: the twenty files agree with each other, the plugin and the team command.
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import test from 'node:test';
import { fileURLToPath, pathToFileURL } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../../..');
const SKILL = path.join(ROOT, 'skills/data-structures-java');
const CASES = path.join(ROOT, 'evals/agents/cases');
const WRITERS = ['debugger', 'implementer', 'performance-engineer', 'refactorer', 'test-engineer'];

const read = (...parts) => fs.readFileSync(path.join(...parts), 'utf8').replaceAll('\r\n', '\n');
const names = fs.readdirSync(path.join(SKILL, 'agents')).map((file) => path.basename(file, '.md')).sort();
const agents = names.map((name) => {
  const [, head, body] = /^---\n([\s\S]*?)\n---\n([\s\S]*)$/.exec(read(SKILL, 'agents', `${name}.md`));
  const fields = Object.fromEntries(head.split('\n').map((line) => [line.slice(0, line.indexOf(':')), line.slice(line.indexOf(':') + 1).trim()]));
  fields.description = JSON.parse(fields.description); // Quoted, because a plain YAML value may not contain a colon and a space.
  return { name, fields, body };
});
const section = (body, title) => body.split(`\n## ${title}\n`)[1]?.split('\n## ')[0].split(/\nYou only read files\.|\nMore detail,/)[0].trim();

test('there are twenty agents, and the plugin lists each one', () => {
  assert.equal(names.length, 20);
  const listed = JSON.parse(read(ROOT, '.claude-plugin/plugin.json')).agents;
  assert.deepEqual(listed.map((file) => path.basename(file, '.md')).sort(), names);
  listed.forEach((file) => assert.ok(fs.existsSync(path.join(ROOT, file)), file));
});

test('the changelog starts with the version of the plugin', () => {
  const { version } = JSON.parse(read(ROOT, '.claude-plugin/plugin.json'));
  assert.equal(/^## (\S+)/m.exec(read(ROOT, 'CHANGELOG.md'))[1], version);
});

test('each agent has a name, a short description and only the tools its job needs', () => {
  for (const { name, fields, body } of agents) {
    assert.deepEqual(Object.keys(fields), ['name', 'description', 'tools', 'color'], name);
    assert.equal(fields.name, name);
    assert.ok(fields.description.length <= 200, name);
    const tools = fields.tools.split(', ');
    assert.equal(tools.includes('Edit') || tools.includes('Write'), WRITERS.includes(name), `${name} may change files`);
    assert.equal(tools.includes('Bash'), WRITERS.includes(name) || name === 'lesson-keeper', `${name} may run commands`);
    assert.equal(body.includes('\nYou only read files.'), fields.tools === 'Read, Grep, Glob', name);
    assert.ok(section(body, 'Work') && section(body, 'Report') && section(body, 'Rules'), name);
  }
});

test('the shared parts are the same everywhere', () => {
  assert.equal(new Set(agents.map(({ body }) => section(body, 'Rules'))).size, 1);
  const reports = agents.map(({ body }) => section(body, 'Report')).filter((text) => text.includes('[Critical]'));
  assert.equal(reports.length, 10);
  assert.equal(new Set(reports).size, 1);
});

test('every reference an agent names exists, and each security category has one owner', () => {
  const owned = [];
  for (const { name, body } of agents) {
    const files = [...(body.split('\nMore detail,')[1] ?? '').matchAll(/`([\w/-]+\.md)`/g)].map(([, file]) => file);
    assert.ok(files.length > 0 || name === 'lesson-keeper', name);
    files.forEach((file) => assert.ok(fs.existsSync(path.join(SKILL, 'references', file)), `${name}: ${file}`));
    owned.push(...files.filter((file) => /^security\/\d/.test(file) && !(name === 'memory-analyst')));
  }
  const categories = fs.readdirSync(path.join(SKILL, 'references/security')).filter((file) => /^\d/.test(file));
  assert.deepEqual(owned.sort(), categories.map((file) => `security/${file}`));
});

test('the team command and the skill know every agent, and nobody else', () => {
  for (const file of ['skills/team/SKILL.md', 'skills/data-structures-java/SKILL.md', 'README.md']) {
    const rows = [...read(ROOT, file).matchAll(/^\| (?:\*\*)?\[?`([a-z-]+)`/gm)].map(([, name]) => name);
    assert.deepEqual([...new Set(rows)].sort(), names, file);
  }
});

test('each agent has a case with a planted mistake that the files do not give away', async () => {
  const cases = fs.readdirSync(CASES).sort();
  const commands = fs.readdirSync(path.join(ROOT, 'skills')).filter((name) => name !== 'data-structures-java');
  assert.deepEqual(cases, [...names, ...commands].sort());
  const known = /const COMMANDS = (\[[^\]]*\])/.exec(read(ROOT, 'evals/agents/run.mjs'))[1].replaceAll("'", '"');
  assert.deepEqual(JSON.parse(known).sort(), commands.sort());
  for (const name of cases) {
    const { default: spec } = await import(pathToFileURL(path.join(CASES, name, 'case.mjs')));
    assert.ok(spec.planted && spec.task && (spec.expect || spec.check), name);
    assert.ok(!spec.report || spec.safe.length > 0, `${name} needs safe code that looks wrong`);
    for (const file of fs.readdirSync(path.join(CASES, name, 'files'), { recursive: true, withFileTypes: true })) {
      if (file.isFile()) {
        assert.doesNotMatch(read(file.parentPath ?? file.path, file.name), /\b(bug|planted|vulnerab|deadlock|race condition|FIXME)/i, `${name}: ${file.name}`);
      }
    }
  }
});
