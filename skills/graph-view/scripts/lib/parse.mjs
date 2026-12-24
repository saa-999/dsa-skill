// Reads a graph from the formats people have at hand. Returns {directed, nodes: [name], edges: [{from, to, weight}]}.

export const MAX_NODES = 200;
export const MAX_EDGES = 1000;

export function parseGraph(text) {
  const clean = text.replace(/^\uFEFF/, '').trim();
  if (clean === '') {
    throw new Error('the input is empty');
  }
  const graph = clean.startsWith('{') || clean.startsWith('[') ? fromJson(JSON.parse(clean))
    : /^(strict\s+)?(di)?graph\b[^\n{]*\{/i.test(clean) ? fromDot(clean) : fromLines(clean);
  const nodes = [...new Set([...graph.nodes, ...graph.edges.flatMap(({ from, to }) => [from, to])])];
  if (nodes.length === 0) {
    throw new Error('the graph has no nodes');
  }
  if (nodes.length > MAX_NODES || graph.edges.length > MAX_EDGES) {
    throw new Error(`${nodes.length} nodes and ${graph.edges.length} edges: a picture of more than ${MAX_NODES} nodes or `
      + `${MAX_EDGES} edges helps nobody. Pick the part that matters`);
  }
  return { directed: graph.directed, nodes, edges: graph.edges };
}

/** {"nodes": [...], "edges": [{"from","to","weight"}]}, [["A","B",3]], or {"A": ["B"], "B": {"C": 5}} */
function fromJson(data) {
  if (Array.isArray(data) || Array.isArray(data.edges)) {
    const list = Array.isArray(data) ? data : data.edges;
    const edges = list.map((edge) => (Array.isArray(edge) ? makeEdge(...edge)
      : makeEdge(edge.from ?? edge.source, edge.to ?? edge.target, edge.weight)));
    const nodes = (data.nodes ?? []).map((node) => nameOf(typeof node === 'object' && node ? node.id ?? node.name : node));
    return { directed: data.directed ?? true, nodes, edges };
  }
  const edges = Object.entries(data).flatMap(([from, next]) => (Array.isArray(next)
    ? next.map((to) => makeEdge(from, to)) : Object.entries(next ?? {}).map(([to, weight]) => makeEdge(from, to, weight))));
  return { directed: true, nodes: Object.keys(data), edges };
}

/** One edge per line: "A -> B 5", "A -- B 5" or "A B 5". A single name is a node without edges. # starts a comment. */
function fromLines(text) {
  const nodes = [];
  const edges = [];
  const kinds = new Set();
  text.split(/\r?\n/).forEach((raw, i) => {
    const line = raw.replace(/(^|\s)#.*$/, '').trim();
    if (line === '') {
      return;
    }
    const arrow = /^(.+?)\s*(->|--)\s*(.+?)(?:\s+(-?\d+(?:\.\d+)?))?$/.exec(line);
    const words = line.split(/[\s,;]+/);
    if (arrow) {
      kinds.add(arrow[2]);
      edges.push(makeEdge(arrow[1], arrow[3], arrow[4]));
    } else if (words.length === 1) {
      nodes.push(nameOf(words[0]));
    } else if (words.length <= 3) {
      edges.push(makeEdge(...words));
    } else {
      throw new Error(`line ${i + 1} is not "A -> B 5": ${line.slice(0, 80)}`);
    }
  });
  if (kinds.size > 1) {
    throw new Error('use either "->" or "--" for all edges, not both');
  }
  return { directed: !kinds.has('--'), nodes, edges };
}

/** The simple part of Graphviz DOT: nodes, chains of edges, and weight or label as the weight. No subgraphs. */
function fromDot(text) {
  const body = text.slice(text.indexOf('{') + 1, text.lastIndexOf('}')).replace(/\/\*[\s\S]*?\*\/|\/\/[^\n]*/g, '');
  if (/\bsubgraph\b|\{/.test(body)) {
    throw new Error('subgraphs are not supported. Write the edges one by one');
  }
  const nodes = [];
  const edges = [];
  for (const statement of body.match(/(?:"(?:\\.|[^"\\])*"|\[[^\]]*\]|[^;\n"[])+/g) ?? []) {
    const [, path, options = ''] = /^([^[]*)(?:\[([\s\S]*)\])?/.exec(statement.trim());
    const names = (path.match(/"(?:\\.|[^"\\])*"|->|--|[^\s"-]+(?:-[^\s">-]+)*/g) ?? []).filter((word) => !/^(->|--)$/.test(word))
      .map((word) => word.replace(/^"|"$/g, '').replace(/\\(.)/g, '$1'));
    if (names.length === 0 || ['node', 'edge', 'graph'].includes(names[0].toLowerCase()) || /^\s*\w+\s*=/.test(path)) {
      continue; // styles
    }
    const weight = /\b(?:weight|label)\s*=\s*"?(-?\d+(?:\.\d+)?)"?/.exec(options)?.[1];
    nodes.push(...names.map(nameOf));
    names.slice(1).forEach((to, i) => edges.push(makeEdge(names[i], to, weight)));
  }
  return { directed: /^(strict\s+)?digraph/i.test(text), nodes, edges };
}

function makeEdge(from, to, weight) {
  const number = weight === undefined || weight === null || weight === '' ? null : Number(weight);
  if (number !== null && !Number.isFinite(number)) {
    throw new Error(`the weight of ${from} to ${to} is not a number: ${weight}`);
  }
  return { from: nameOf(from), to: nameOf(to), weight: number };
}

function nameOf(value) {
  const name = String(value ?? '').trim();
  if (name === '') {
    throw new Error('a node has no name');
  }
  return name.length > 40 ? `${name.slice(0, 39)}…` : name;
}
