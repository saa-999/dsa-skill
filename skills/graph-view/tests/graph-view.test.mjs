import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';
import { ALGORITHMS, bfs, dfs, dijkstra, layout, topological } from '../scripts/lib/algorithms.mjs';
import { buildPage } from '../scripts/lib/page.mjs';
import { MAX_NODES, parseGraph } from '../scripts/lib/parse.mjs';

const SCRIPT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../scripts/graph-view.mjs');
const EDGES = [{ from: 'A', to: 'B', weight: 5 }, { from: 'B', to: 'C', weight: 2 }];

test('reads the same graph from every format', () => {
  const expected = { directed: true, nodes: ['A', 'B', 'C'], edges: EDGES };
  for (const text of ['A -> B 5\nB -> C 2', 'A,B,5\r\nB,C,2 # comment', '\uFEFFA B 5\n\nB C 2', '[["A","B",5],["B","C","2"]]',
    '{"edges":[{"from":"A","to":"B","weight":5},{"source":"B","target":"C","weight":2}]}', '{"A":{"B":5},"B":{"C":2},"C":[]}',
    'digraph G { rankdir=LR; node [shape=circle]; A -> B [label="5"]; B -> C [weight=2, color=red] }']) {
    assert.deepEqual(parseGraph(text), expected, text);
  }
  assert.equal(parseGraph('A -- B').directed, false);
  assert.deepEqual(parseGraph('graph { "New York" -- b-1 -- c }').edges.map(({ from, to }) => [from, to]), [['New York', 'b-1'], ['b-1', 'c']]);
  assert.deepEqual(parseGraph('Old Town -> New Town 3\nLonely').nodes, ['Lonely', 'Old Town', 'New Town']);
});

test('says what is wrong with a bad graph', () => {
  assert.throws(() => parseGraph(' '), /empty/);
  assert.throws(() => parseGraph('A -> B\nA -- C'), /not both/);
  assert.throws(() => parseGraph('A B five'), /not a number: five/);
  assert.throws(() => parseGraph('one two three four'), /line 1/);
  assert.throws(() => parseGraph('digraph { subgraph x { a } }'), /subgraphs/);
  assert.throws(() => parseGraph('[["A"]]'), /no name/);
  assert.throws(() => parseGraph(Array.from({ length: MAX_NODES + 1 }, (_, i) => `n${i}`).join('\n')), /helps nobody/);
});

/** Small random graphs with loops, twins and separate parts, and the answers computed another way. */
test('the steps end in the right answer', () => {
  let seed = 5;
  const random = (n) => (seed = (seed * 48271) % 2147483647) % n;
  let cycles = 0;
  for (let round = 0; round < 400; round++) {
    const nodes = 'ABCDEFG'.slice(0, 1 + random(7)).split('');
    const edges = Array.from({ length: random(12) }, () => ({ from: nodes[random(nodes.length)], to: nodes[random(nodes.length)], weight: random(6) }));
    const graph = { directed: random(2) === 0, nodes, edges };
    const walk = (cost) => { // Bellman-Ford
      const best = { A: 0 };
      nodes.forEach(() => edges.forEach(({ from, to, weight }) => (graph.directed ? [[from, to]] : [[from, to], [to, from]]).forEach(([a, b]) => {
        if (a in best && !(best[b] <= best[a] + cost(weight))) {
          best[b] = best[a] + cost(weight);
        }
      })));
      return best;
    };
    assert.deepEqual(bfs(graph, 'A').at(-1).label, walk(() => 1));
    const last = dijkstra(graph, 'A').at(-1);
    assert.deepEqual(last.label, walk((weight) => weight));
    assert.deepEqual([...dfs(graph, 'A').at(-1).done].sort(), Object.keys(last.label).sort());
    assert.equal(last.edges.length, last.done.length - 1, 'a tree');
    for (const run of [bfs, dfs, dijkstra]) {
      run(graph, 'A').forEach(({ open, done }) => assert.equal(new Set([...open, ...done]).size, open.length + done.length, 'waiting or finished, not both'));
    }
    if (graph.directed) {
      const end = topological(graph).at(-1);
      const reach = nodes.map((node) => { // can it come back to itself?
        const seen = new Set();
        const go = (at) => edges.filter(({ from }) => from === at).forEach(({ to }) => { if (!seen.has(to)) { seen.add(to); go(to); } });
        go(node);
        return seen.has(node);
      });
      cycles += reach.includes(true);
      assert.equal(end.say, reach.includes(true) ? 'cycle' : 'topoEnd');
      if (end.say === 'topoEnd') {
        assert.equal(end.done.length, nodes.length);
        edges.forEach(({ from, to }) => assert.ok(end.done.indexOf(from) < end.done.indexOf(to)));
      }
    }
    const places = Object.values(layout(graph));
    assert.ok(places.every(({ x, y }) => x >= 0 && x <= 1 && y >= 0 && y <= 1), 'inside the picture');
    places.forEach((p, i) => places.slice(i + 1).forEach((q) => assert.ok(Math.hypot(p.x - q.x, p.y - q.y) > 0.02, 'apart')));
  }
  assert.ok(cycles > 20 && cycles < 180, `both kinds were tried: ${cycles}`);
  assert.throws(() => dijkstra({ directed: true, nodes: ['A', 'B'], edges: [{ from: 'A', to: 'B', weight: -1 }] }, 'A'), /negative/);
  assert.throws(() => topological({ directed: false, nodes: ['A'], edges: [] }), /undirected/);
});

test('the page needs nothing from outside, and a node name cannot become code', () => {
  const evil = '</script><img src=x onerror=alert(1)>';
  const page = buildPage(parseGraph(JSON.stringify([[evil, 'B']])), { title: `${evil}"`, lang: 'ar', algorithm: 'bfs', start: 'B' });
  assert.equal(page.match(/<\/script>/g).length, 1);
  assert.ok(!page.includes('<img'));
  assert.match(page, /dir="rtl"/);
  assert.match(page, /default-src 'none'; script-src 'sha256-/);
  assert.doesNotMatch(page.replaceAll('http://www.w3.org/2000/svg', ''), /https?:\/\/|\bimport\b.*from|innerHTML/);
  assert.equal(Object.keys(ALGORITHMS).filter((name) => !page.includes(`${name}: '`)).length, 0, 'each algorithm has a name');
});

test('the command writes a file, and does not replace one unasked', (t) => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'graph-view-'));
  t.after(() => fs.rmSync(dir, { recursive: true, force: true }));
  const run = (...args) => spawnSync(process.execPath, [SCRIPT, ...args], { cwd: dir, encoding: 'utf8', input: 'A -> B 1' });
  fs.writeFileSync(path.join(dir, 'roads.txt'), 'A -> B 1');
  assert.match(run('roads.txt').stdout, /2 nodes, 1 edges, directed/);
  assert.match(fs.readFileSync(path.join(dir, 'roads.html'), 'utf8'), /"algorithm":"dijkstra"/);
  assert.match(run('roads.txt').stderr, /exists/);
  assert.equal(run('roads.txt', '--force').status, 0);
  assert.equal(run('-', '--out', 'x.html').status, 0);
  assert.match(run('roads.txt', '--start', 'Z', '--force').stderr, /no node "Z"/);
  assert.match(run('roads.txt', '--algorithm', 'magic').stderr, /unknown algorithm/);
  assert.match(run('missing.txt').stderr, /ENOENT/);
});
