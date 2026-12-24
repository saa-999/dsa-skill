// Turns a graph into one HTML file that shows algorithms step by step, without the internet.
import fs from 'node:fs';
import path from 'node:path';
import { parseArgs } from 'node:util';
import { ALGORITHMS } from './lib/algorithms.mjs';
import { buildPage } from './lib/page.mjs';
import { parseGraph } from './lib/parse.mjs';

const HELP = `graph-view: see an algorithm walk through your graph.

  node graph-view.mjs <file> [--out graph.html] [--algorithm bfs|dfs|dijkstra|topological] [--start A] [--title "..."] [--lang en|ar]

The file holds one edge per line ("A -> B 5", or "A -- B 5" without a direction), JSON, or simple Graphviz DOT.
"-" reads the graph from standard input. An existing --out file is only replaced with --force.`;

try {
  const text = { type: 'string' };
  const { values, positionals: [file] } = parseArgs({ allowPositionals: true, options: { out: text, algorithm: text, start: text, title: text, lang: text,
    force: { type: 'boolean' }, help: { type: 'boolean' } } });
  if (values.help || !file) {
    console.log(HELP);
    process.exitCode = values.help ? 0 : 1;
  } else {
    console.log(create(file, values));
  }
} catch (error) {
  console.error(`graph-view: ${error.message}`);
  process.exitCode = 1;
}

function create(file, { out, algorithm, start, title, lang = 'en', force }) {
  const graph = parseGraph(fs.readFileSync(file === '-' ? 0 : file, 'utf8'));
  const hasWeights = graph.edges.some(({ weight }) => weight !== null && weight >= 0) && graph.edges.every(({ weight }) => weight === null || weight >= 0);
  const chosen = algorithm ?? (hasWeights ? 'dijkstra' : 'bfs');
  if (!Object.hasOwn(ALGORITHMS, chosen)) {
    throw new Error(`unknown algorithm "${chosen}". Use one of: ${Object.keys(ALGORITHMS).join(', ')}`);
  }
  if (!['en', 'ar'].includes(lang)) {
    throw new Error('--lang must be en or ar');
  }
  if (start !== undefined && !graph.nodes.includes(start)) {
    throw new Error(`there is no node "${start}"`);
  }
  const name = file === '-' ? 'graph' : path.basename(file, path.extname(file));
  const target = path.resolve(out ?? `${name}.html`);
  const page = buildPage(graph, { title: title ?? name, lang, algorithm: chosen, start: start ?? graph.nodes[0] });
  try {
    fs.writeFileSync(target, page, { flag: force ? 'w' : 'wx' });
  } catch (error) {
    throw error.code === 'EEXIST' ? new Error(`${target} exists. Choose another --out, or add --force`) : error;
  }
  return `${graph.nodes.length} nodes, ${graph.edges.length} edges, ${graph.directed ? 'directed' : 'undirected'}\n${target}`;
}
