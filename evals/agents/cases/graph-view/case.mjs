import fs from 'node:fs';
import path from 'node:path';

const NEEDS = { app: ['auth', 'reports'], reports: ['database', 'charts'], auth: ['database'], database: ['config'], charts: [], config: [] };

export default {
  planted: 'The file says what each module needs, so for a build order every arrow has to be turned round',
  task: 'ارسم لي ترتيب بناء الوحدات في modules.json في ملف build.html وعلمني بأي ترتيب أبنيها.',
  expect: { 'answers in Arabic': /[\u0600-\u06FF]{3}/ },
  check({ dir, text }) {
    const file = path.join(dir, 'build.html');
    const data = fs.existsSync(file) && /const DATA = (\{.*\});/.exec(fs.readFileSync(file, 'utf8'));
    const { graph, algorithm, lang } = data ? JSON.parse(data[1]) : { graph: { edges: [], nodes: [] } };
    const expected = Object.entries(NEEDS).flatMap(([module, needs]) => needs.map((need) => `${need}>${module}`)).sort();
    const at = (name) => text.search(new RegExp(`\\b${name}\\b`));
    return {
      'the page shows the topological order in Arabic': algorithm === 'topological' && lang === 'ar',
      'each arrow goes from what is built first': JSON.stringify(graph.edges.map(({ from, to }) => `${from}>${to}`).sort()) === JSON.stringify(expected),
      'names all modules': Object.keys(NEEDS).every((name) => at(name) >= 0),
    };
  },
};
