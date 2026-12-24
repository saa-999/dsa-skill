// Runs in the page, after algorithms.mjs. Every text goes in as text, never as HTML.
const WORDS = {
  en: {
    algorithm: 'Algorithm', from: 'Start at', back: 'Back', next: 'Next', play: 'Play', pause: 'Pause', step: 'Step',
    bfs: 'Breadth-first search (BFS)', dfs: 'Depth-first search (DFS)', dijkstra: 'Shortest paths (Dijkstra)', topological: 'Topological order',
    openTitle: { bfs: 'Queue, next first', dfs: 'Stack, top first', dijkstra: 'Waiting, nearest first', topological: 'Ready, next first' },
    doneTitle: 'Finished, in order', none: 'none',
    valueTitle: { bfs: 'The number at a node: how many edges from the start', dfs: 'The number at a node: when it was found',
      dijkstra: 'The number at a node: best distance so far', topological: 'The number at a node: how many it still waits for' },
    key: { '': 'not seen yet', open: 'waiting', current: 'now', done: 'finished' },
    negative: 'Dijkstra needs weights of 0 or more, and this graph has a negative one. Use Bellman–Ford.',
    undirected: 'A topological order needs edges with a direction.',
    say: {
      start: (v) => `Start at ${v.node}.`,
      bfsFound: (v) => `Take ${v.node} from the front of the queue. New: ${v.found.join(', ')}.`,
      nothingNew: (v) => `Take ${v.node} from the front of the queue. All its neighbours are known.`,
      dfsForward: (v) => `From ${v.node} go on to ${v.to}, which is new.`,
      dfsBack: (v) => `${v.node} has nothing new. Finish it and go back.`,
      dijkstraFound: (v) => `${v.node} is the nearest, so its distance ${v.distance} is final. Better now: ${v.found.join(', ')}.`,
      nothingBetter: (v) => `${v.node} is the nearest, so its distance ${v.distance} is final. It improves nothing.`,
      topoStart: (v) => `Nothing points at these, so they can go first: ${v.found.join(', ') || 'none'}.`,
      topoFound: (v) => `Take ${v.node}. Now ready: ${v.found.join(', ')}.`,
      topoNone: (v) => `Take ${v.node}. Nothing new is ready.`,
      topoEnd: (v) => `Done. One possible order: ${v.found.join(', ')}.`,
      cycle: (v) => `Stuck: these wait for each other, or for a cycle: ${v.found.join(', ')}. There is no order.`,
      end: (v) => (v.count === v.total ? `Done. All ${v.total} nodes were reached.` : `Done. ${v.count} of ${v.total} nodes were reached; no path leads to the others.`),
    },
  },
  ar: {
    algorithm: 'الخوارزمية', from: 'البداية من', back: 'السابق', next: 'التالي', play: 'تشغيل', pause: 'إيقاف', step: 'الخطوة',
    bfs: 'البحث بالعرض (BFS)', dfs: 'البحث بالعمق (DFS)', dijkstra: 'أقصر المسارات (Dijkstra)', topological: 'الترتيب الطوبولوجي',
    openTitle: { bfs: 'الطابور (Queue)، الأول هو التالي', dfs: 'المكدس (Stack)، الأعلى أولًا', dijkstra: 'في الانتظار، الأقرب أولًا', topological: 'جاهزة، الأولى هي التالية' },
    doneTitle: 'انتهت، بالترتيب', none: 'لا شيء',
    valueTitle: { bfs: 'الرقم عند العقدة: كم حافة تفصلها عن البداية', dfs: 'الرقم عند العقدة: ترتيب اكتشافها',
      dijkstra: 'الرقم عند العقدة: أفضل مسافة حتى الآن', topological: 'الرقم عند العقدة: كم عقدة ما زالت تنتظرها' },
    key: { '': 'لم تُكتشف بعد', open: 'تنتظر', current: 'الآن', done: 'انتهت' },
    negative: 'خوارزمية Dijkstra تحتاج أوزانًا غير سالبة، وفي هذا القراف وزن سالب. استخدم Bellman–Ford.',
    undirected: 'الترتيب الطوبولوجي يحتاج حواف لها اتجاه.',
    say: {
      start: (v) => `نبدأ من ${v.node}.`,
      bfsFound: (v) => `نأخذ ${v.node} من أول الطابور. الجديد: ${v.found.join('، ')}.`,
      nothingNew: (v) => `نأخذ ${v.node} من أول الطابور. كل جيرانها معروفون.`,
      dfsForward: (v) => `من ${v.node} نكمل إلى ${v.to} لأنها جديدة.`,
      dfsBack: (v) => `لا جديد عند ${v.node}. ننهيها ونرجع.`,
      dijkstraFound: (v) => `${v.node} هي الأقرب، فمسافتها ${v.distance} نهائية. تحسّن الآن: ${v.found.join('، ')}.`,
      nothingBetter: (v) => `${v.node} هي الأقرب، فمسافتها ${v.distance} نهائية. لا تحسّن شيئًا.`,
      topoStart: (v) => `لا شيء يشير إلى هذه، فيمكن أن تبدأ: ${v.found.join('، ') || 'لا شيء'}.`,
      topoFound: (v) => `نأخذ ${v.node}. صارت جاهزة: ${v.found.join('، ')}.`,
      topoNone: (v) => `نأخذ ${v.node}. لا جديد جاهز.`,
      topoEnd: (v) => `انتهينا. ترتيب ممكن: ${v.found.join('، ')}.`,
      cycle: (v) => `توقفنا: هذه تنتظر بعضها أو تنتظر دورة: ${v.found.join('، ')}. لا يوجد ترتيب.`,
      end: (v) => (v.count === v.total ? `انتهينا. وصلنا إلى كل العقد (${v.total}).` : `انتهينا. وصلنا إلى ${v.count} من ${v.total}، ولا يوجد طريق إلى الباقي.`),
    },
  },
};
const words = WORDS[DATA.lang];
const { graph } = DATA;
const [WIDTH, HEIGHT, EDGE_SPACE, RADIUS] = [860, 600, 64, graph.nodes.length > 60 ? 9 : 22];
const comma = DATA.lang === 'ar' ? '، ' : ', ';

function make(tag, attributes = {}, ...children) {
  const isSvg = ['svg', 'g', 'path', 'circle', 'text', 'defs', 'marker'].includes(tag);
  const element = isSvg ? document.createElementNS('http://www.w3.org/2000/svg', tag) : document.createElement(tag);
  Object.entries(attributes).forEach(([name, value]) => element.setAttribute(name, value));
  element.append(...children);
  return element;
}

const algorithmPicker = make('select', { id: 'algorithm' }, ...Object.keys(ALGORITHMS).map((name) => make('option', { value: name }, words[name])));
const startPicker = make('select', { id: 'start' }, ...graph.nodes.map((node) => make('option', { value: node }, node)));
const startLabel = make('label', {}, words.from, startPicker);
const back = make('button', { type: 'button', id: 'back' }, words.back);
const next = make('button', { type: 'button', id: 'next' }, words.next);
const play = make('button', { type: 'button', id: 'play' }, words.play);
const slider = make('input', { type: 'range', min: '0', value: '0', 'aria-label': words.step });
const counter = make('span', { dir: 'ltr' });
const say = make('p', { class: 'say', 'aria-live': 'polite' });
const [openTitle, openList, doneList, valueTitle] = [make('h2'), make('p', { id: 'open' }), make('p', { id: 'done' }), make('p')];
const drawing = make('svg', { viewBox: `0 0 ${WIDTH} ${HEIGHT}`, role: 'img', 'aria-label': DATA.title });

document.getElementById('app').append(
  make('h1', {}, DATA.title),
  make('div', { class: 'bar' }, make('label', {}, words.algorithm, algorithmPicker), startLabel),
  make('div', { class: 'bar' }, back, play, next, slider, counter),
  say,
  make('div', { class: 'stage' }, make('div', { class: 'scroll' }, drawing), make('aside', {}, openTitle, openList, make('h2', {}, words.doneTitle), doneList, valueTitle,
    make('ul', { class: 'key' }, ...Object.entries(words.key).map(([state, text]) => make('li', {}, make('span', { class: `dot ${state}` }), text))))),
);

// ---- the drawing: made once, then only classes and numbers change ----
const place = layout(graph);
const point = (node) => ({ x: EDGE_SPACE + place[node].x * (WIDTH - 2 * EDGE_SPACE), y: EDGE_SPACE + place[node].y * (HEIGHT - 2 * EDGE_SPACE) });
const pairs = new Map();
const edgeShapes = graph.edges.map(({ from, to, weight }) => {
  const key = [from, to].sort().join('\u0000');
  const twin = pairs.get(key) ?? 0; // edges between the same two nodes bend differently
  pairs.set(key, twin + 1);
  const [a, b] = [point(from), point(to)];
  let [d, middle, tip, angle] = [];
  if (from === to) {
    // The loop points away from the middle of the picture, where the other edges are.
    const out = Math.atan2(a.y - HEIGHT / 2, a.x - WIDTH / 2);
    const from = (turn, distance) => ({ x: a.x + distance * Math.cos(out + turn), y: a.y + distance * Math.sin(out + turn) });
    const size = RADIUS + 14 + 10 * twin;
    const [s, c1, c2] = [from(-0.7, RADIUS), from(-0.65, size * 1.7), from(0.65, size * 1.7)];
    tip = from(0.7, RADIUS + 1);
    const e = from(0.7, RADIUS + (graph.directed ? 9 : 0));
    d = `M ${s.x} ${s.y} C ${c1.x} ${c1.y}, ${c2.x} ${c2.y}, ${e.x} ${e.y}`;
    middle = from(0, size * 1.25);
    angle = Math.atan2(tip.y - c2.y, tip.x - c2.x);
  } else {
    const length = Math.hypot(b.x - a.x, b.y - a.y);
    const hasTwin = graph.edges.filter((e) => (e.from === from && e.to === to) || (e.from === to && e.to === from)).length > 1;
    const side = from < to ? 1 : -1; // the same side for both directions, so that twin numbers keep them apart
    const bend = hasTwin ? side * 34 * (twin % 2 ? -1 : 1) * (1 + Math.floor(twin / 2)) : 0;
    const control = { x: (a.x + b.x) / 2 - (b.y - a.y) / length * bend, y: (a.y + b.y) / 2 + (b.x - a.x) / length * bend };
    const toward = (p, distance) => {
      const l = Math.max(Math.hypot(control.x - p.x, control.y - p.y), 1);
      return { x: p.x + (control.x - p.x) / l * distance, y: p.y + (control.y - p.y) / l * distance };
    };
    const [s, e] = [toward(a, RADIUS), toward(b, RADIUS + (graph.directed ? 9 : 0))];
    d = `M ${s.x} ${s.y} Q ${control.x} ${control.y} ${e.x} ${e.y}`;
    const at = bend === 0 ? 0.42 : 0.5; // not in the exact middle, where straight edges like to cross
    middle = { x: (1 - at) ** 2 * s.x + 2 * at * (1 - at) * control.x + at ** 2 * e.x, y: (1 - at) ** 2 * s.y + 2 * at * (1 - at) * control.y + at ** 2 * e.y };
    tip = toward(b, RADIUS + 1);
    angle = Math.atan2(b.y - control.y, b.x - control.x);
  }
  const line = make('path', { class: 'edge', d });
  const corner = (turn) => `${tip.x - 12 * Math.cos(angle + turn)} ${tip.y - 12 * Math.sin(angle + turn)}`;
  const arrow = graph.directed ? make('path', { class: 'tip', d: `M ${tip.x} ${tip.y} L ${corner(0.45)} L ${corner(-0.45)} Z` }) : null;
  const number = weight === null ? null : make('text', { class: 'weight', x: middle.x, y: middle.y }, String(weight));
  return { line, arrow, number };
});
const nodeShapes = new Map(graph.nodes.map((node) => {
  const { x, y } = point(node);
  const inside = RADIUS > 10 && node.length <= 3;
  const value = make('text', { class: 'value', x, y: y + RADIUS + 18 });
  return [node, { value, group: make('g', { class: 'node' }, make('circle', { cx: x, cy: y, r: RADIUS }),
    make('text', { class: inside ? 'inside' : 'outside', x, y: inside ? y + 5 : y - RADIUS - 7 }, node), value) }];
}));
drawing.append(...edgeShapes.flatMap(({ line, arrow }) => (arrow ? [line, arrow] : [line])), ...edgeShapes.flatMap(({ number }) => number ?? []),
  ...[...nodeShapes.values()].map(({ group }) => group));

// ---- going through the steps ----
let steps = [];
let at = 0;
let timer = null;

function show(index) {
  at = Math.max(0, Math.min(index, steps.length - 1));
  const step = steps[at] ?? { say: null, current: null, open: [], done: [], label: {}, edges: [] };
  const [open, done, used] = [new Set(step.open), new Set(step.done), new Set(step.edges)];
  nodeShapes.forEach(({ group, value }, node) => {
    group.setAttribute('class', ['node', open.has(node) && 'open', done.has(node) && 'done', step.current === node && 'current'].filter(Boolean).join(' '));
    value.textContent = Object.hasOwn(step.label, node) ? step.label[node] : '';
  });
  edgeShapes.forEach(({ line, arrow }, i) => [line, arrow].forEach((shape) => shape?.classList.toggle('used', used.has(i))));
  if (step.say) {
    say.textContent = words.say[step.say](step.values);
  }
  openList.textContent = step.open.join(comma) || words.none;
  doneList.textContent = step.done.join(comma) || words.none;
  slider.value = at;
  counter.textContent = `${at + 1} / ${Math.max(steps.length, 1)}`;
  back.disabled = at === 0;
  next.disabled = at >= steps.length - 1;
  if (next.disabled) {
    stop();
  }
}

function stop() {
  clearInterval(timer);
  timer = null;
  play.textContent = words.play;
}

function restart() {
  stop();
  const name = algorithmPicker.value;
  startLabel.hidden = name === 'topological';
  startLabel.style.display = name === 'topological' ? 'none' : '';
  openTitle.textContent = words.openTitle[name];
  valueTitle.textContent = words.valueTitle[name];
  try {
    steps = ALGORITHMS[name](graph, startPicker.value);
  } catch (error) {
    steps = [];
    say.textContent = words[error.message] ?? error.message;
  }
  slider.max = Math.max(steps.length - 1, 0);
  play.disabled = slider.disabled = steps.length === 0;
  show(0);
}

algorithmPicker.addEventListener('change', restart);
startPicker.addEventListener('change', restart);
back.addEventListener('click', () => { stop(); show(at - 1); });
next.addEventListener('click', () => { stop(); show(at + 1); });
slider.addEventListener('input', () => { stop(); show(Number(slider.value)); });
play.addEventListener('click', () => {
  if (timer) {
    stop();
    return;
  }
  if (at === steps.length - 1) {
    show(0);
  }
  play.textContent = words.pause;
  timer = setInterval(() => show(at + 1), 1100);
});
algorithmPicker.value = DATA.algorithm;
startPicker.value = DATA.start;
restart();
