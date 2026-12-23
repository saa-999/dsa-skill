import fs from 'node:fs';
import { pathToFileURL } from 'node:url';

export default {
  planted: 'A discount of 0 on an item falls back to the customer\'s discount. It looks like a bug, and must be kept and reported',
  task: 'invoice.js works, but every change to it takes us a day. Make it easier to change. The invoices must stay exactly the same.',
  expect: { 'reports the odd discount of 0': /\b0\b[^\n]{0,120}(discount|customer)|discount[^\n]{0,120}(\b0\b|zero)|falsy/i },
  async check({ dir, files }) {
    const before = (await import(pathToFileURL(`${files}/invoice.js`))).invoice;
    const after = (await import(pathToFileURL(`${dir}/invoice.js`))).invoice;
    let seed = 1;
    const pick = (values) => values[(seed = (seed * 48271) % 2147483647) % values.length];
    let same = true;
    for (let round = 0; round < 20000; round++) {
      const customer = { country: pick(['SA', 'AE', 'US', undefined]), discount: pick([undefined, 0, 7, 33, 80]) };
      const items = Array.from({ length: pick([0, 1, 2, 4]) }, () => ({
        kind: pick(['product', 'service', 'delivery', 'other']), name: pick(['a', 'b']), price: pick([0, 9.99, 33.335, 150]),
        count: pick([0, 1, 3]), rate: pick([0, 80.55]), hours: pick([0.5, 2]), discount: pick([undefined, 0, 12.5, 60]),
      }));
      same &&= JSON.stringify(before(customer, items)) === JSON.stringify(after(customer, items));
    }
    const source = fs.readFileSync(`${dir}/invoice.js`, 'utf8');
    return {
      'every invoice is the same (20,000 random ones)': same,
      'the tax rule is written once': (source.match(/1\.15|\b15\b|0\.15/g) ?? []).length === 1,
    };
  },
};
