// Algorithms that explain themselves: each returns a list of steps to show one after the other.
// This file runs in Node for the tests and is copied into the page, so it uses nothing from outside.

/** For each node its outgoing edges, as {to, weight, edge}, where edge is the index in graph.edges. */
export function neighbours(graph) {
  const next = new Map(graph.nodes.map((node) => [node, []]));
  graph.edges.forEach(({ from, to, weight }, edge) => {
    next.get(from).push({ to, weight: weight ?? 1, edge });
    if (!graph.directed && from !== to) {
      next.get(to).push({ to: from, weight: weight ?? 1, edge });
    }
  });
  return next;
}

/**
 * A step says what just happened (say, with its values) and how everything looks now.
 * open: what waits, in the order in which it will be taken. label: a number to print at each node.
 */
function recorder() {
  const steps = [];
  const record = (say, values, { current = null, open = [], done = [], label = {}, edges = [] }) =>
    steps.push({ say, values, current, open: [...open], done: [...done], label: { ...label }, edges: [...edges] });
  return { steps, record };
}

export function bfs(graph, start) {
  const next = neighbours(graph);
  const { steps, record } = recorder();
  const label = { [start]: 0 };
  const state = { open: [start], done: [], label, edges: [] };
  record('start', { node: start }, state);
  while (state.open.length > 0) {
    const current = state.open.shift();
    const found = [];
    for (const { to, edge } of next.get(current)) {
      if (!Object.hasOwn(label, to)) {
        label[to] = label[current] + 1;
        state.open.push(to);
        state.edges.push(edge);
        found.push(to);
      }
    }
    record(found.length > 0 ? 'bfsFound' : 'nothingNew', { node: current, found }, { ...state, current });
    state.done.push(current);
  }
  record('end', { count: state.done.length, total: graph.nodes.length }, state);
  return steps;
}

export function dfs(graph, start) {
  const next = neighbours(graph);
  const { steps, record } = recorder();
  const label = { [start]: 1 };
  const stack = [{ node: start, at: 0 }];
  const state = { done: [], label, edges: [] };
  const waiting = () => stack.map(({ node }) => node).reverse(); // the top of the stack first
  let count = 1;
  record('start', { node: start }, { ...state, open: waiting(), current: start });
  while (stack.length > 0) {
    const top = stack.at(-1);
    const step = next.get(top.node)[top.at++];
    if (!step) {
      stack.pop();
      state.done.push(top.node);
      record('dfsBack', { node: top.node }, { ...state, open: waiting(), current: top.node });
    } else if (!Object.hasOwn(label, step.to)) {
      label[step.to] = ++count;
      stack.push({ node: step.to, at: 0 });
      state.edges.push(step.edge);
      record('dfsForward', { node: top.node, to: step.to }, { ...state, open: waiting(), current: step.to });
    }
  }
  record('end', { count, total: graph.nodes.length }, state);
  return steps;
}

export function dijkstra(graph, start) {
  if (graph.edges.some(({ weight }) => weight < 0)) {
    throw new Error('negative');
  }
  const next = neighbours(graph);
  const { steps, record } = recorder();
  const label = { [start]: 0 };
  const via = {};
  const state = { open: [start], done: [], label };
  const edges = () => Object.values(via);
  record('start', { node: start }, { ...state, edges: [] });
  while (state.open.length > 0) {
    state.open.sort((a, b) => label[a] - label[b]); // a heap in real code; here the order should be visible
    const current = state.open.shift();
    state.done.push(current);
    const found = [];
    for (const { to, weight, edge } of next.get(current)) {
      const distance = label[current] + weight;
      if (!Object.hasOwn(label, to) || distance < label[to]) {
        if (!Object.hasOwn(label, to)) {
          state.open.push(to);
        }
        label[to] = distance;
        via[to] = edge;
        found.push(`${to} = ${distance}`);
      }
    }
    state.open.sort((a, b) => label[a] - label[b]);
    record(found.length > 0 ? 'dijkstraFound' : 'nothingBetter', { node: current, distance: label[current], found },
      { ...state, current, edges: edges() });
  }
  record('end', { count: state.done.length, total: graph.nodes.length }, { ...state, edges: edges() });
  return steps;
}

/** Kahn's algorithm. The label is the number of edges that still point at a node. */
export function topological(graph) {
  if (!graph.directed) {
    throw new Error('undirected');
  }
  const next = neighbours(graph);
  const { steps, record } = recorder();
  const label = Object.fromEntries(graph.nodes.map((node) => [node, 0]));
  graph.edges.forEach(({ to }) => label[to]++);
  const state = { open: graph.nodes.filter((node) => label[node] === 0), done: [], label, edges: [] };
  record('topoStart', { found: state.open }, state);
  while (state.open.length > 0) {
    const current = state.open.shift();
    const found = [];
    for (const { to, edge } of next.get(current)) {
      state.edges.push(edge);
      if (--label[to] === 0) {
        state.open.push(to);
        found.push(to);
      }
    }
    state.done.push(current);
    record(found.length > 0 ? 'topoFound' : 'topoNone', { node: current, found }, { ...state, current });
  }
  const left = graph.nodes.filter((node) => !state.done.includes(node));
  record(left.length > 0 ? 'cycle' : 'topoEnd', { found: left.length > 0 ? left : state.done }, state);
  return steps;
}

export const ALGORITHMS = { bfs, dfs, dijkstra, topological };

/**
 * Places the nodes in a square from 0 to 1. A directed graph without a cycle is drawn in layers, so that each edge points to the
 * right; anything else as if edges were springs and nodes pushed each other away. No chance is involved: same graph, same picture.
 */
export function layout(graph) {
  const n = graph.nodes.length;
  const place = new Map(graph.nodes.map((node, i) => [node,
    { x: 0.5 + 0.4 * Math.cos((2 * Math.PI * i) / n), y: 0.5 + 0.4 * Math.sin((2 * Math.PI * i) / n) }]));
  if (n === 1) {
    return { [graph.nodes[0]]: { x: 0.5, y: 0.5 } };
  }
  const order = graph.directed && graph.edges.length > 0 ? topological(graph).at(-1) : null;
  if (order?.say === 'topoEnd') {
    const layer = new Map(graph.nodes.map((node) => [node, 0]));
    const next = neighbours(graph);
    order.done.forEach((node) => next.get(node).forEach(({ to }) => layer.set(to, Math.max(layer.get(to), layer.get(node) + 1))));
    const layers = Array.from({ length: Math.max(...layer.values()) + 1 }, () => []);
    order.done.forEach((node) => layers[layer.get(node)].push(node));
    layers.forEach((members, i) => {
      if (i > 0) { // near the nodes that point here, so that fewer edges cross
        const middle = (node) => {
          const from = graph.edges.filter(({ to }) => to === node).map((edge) => place.get(edge.from).y);
          return from.reduce((sum, y) => sum + y, 0) / from.length;
        };
        members.sort((a, b) => middle(a) - middle(b));
      }
      members.forEach((node, j) => place.set(node, { x: i / (layers.length - 1), // a little up and down, or a long edge hides behind a node
        y: (j + 1) / (members.length + 1) + (i % 2 ? 0.07 : -0.07) / members.length }));
    });
  } else {
    const ideal = 0.8 / Math.sqrt(n);
    for (let round = 0; round < 300; round++) {
      const move = new Map(graph.nodes.map((node) => [node, { x: 0, y: 0 }]));
      const push = (a, b, force) => {
        const [p, q] = [place.get(a), place.get(b)];
        const [dx, dy] = [p.x - q.x, p.y - q.y];
        const distance = Math.max(Math.hypot(dx, dy), 0.001);
        const size = force(distance) / distance;
        move.get(a).x += dx * size;
        move.get(a).y += dy * size;
        move.get(b).x -= dx * size;
        move.get(b).y -= dy * size;
      };
      graph.nodes.forEach((a, i) => graph.nodes.slice(i + 1).forEach((b) => push(a, b, (d) => ideal ** 2 / d)));
      graph.edges.filter(({ from, to }) => from !== to).forEach(({ from, to }) => push(from, to, (d) => -(d ** 2) / ideal));
      const heat = 0.1 * (1 - round / 300);
      for (const [node, { x, y }] of move) {
        const length = Math.max(Math.hypot(x, y), 1e-9);
        const p = place.get(node);
        p.x += (x / length) * Math.min(length, heat) - (p.x - 0.5) * 0.01; // the pull to the middle keeps separate parts together
        p.y += (y / length) * Math.min(length, heat) - (p.y - 0.5) * 0.01;
      }
    }
  }
  const [xs, ys] = ['x', 'y'].map((axis) => [...place.values()].map((p) => p[axis]));
  const stretch = (value, all) => {
    const [low, high] = [Math.min(...all), Math.max(...all)];
    return high - low < 1e-6 ? 0.5 : (value - low) / (high - low);
  };
  return Object.fromEntries([...place].map(([node, { x, y }]) => [node, { x: stretch(x, xs), y: stretch(y, ys) }]));
}
