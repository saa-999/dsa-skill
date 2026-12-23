import { median, remember } from './lib/window.js';
import { orders } from './lib/orders.js';

const MONTHS = ['01', '02', '03', '04', '05', '06', '07', '08', '09', '10', '11', '12'];
const KINDS = ['food', 'books', 'toys', 'garden'];

const all = orders(20000);

const table = [];
for (const month of MONTHS) {
  for (const kind of KINDS) {
    let sum = 0;
    for (const order of all) {
      if (order.month === month && order.kind === kind) {
        sum += order.amount;
      }
    }
    table.push(`${month} ${kind} ${sum}`);
  }
}

let seen = [];
let peaks = 0;
for (const order of all) {
  if (seen.length >= 25 && order.amount > 1.9 * median(seen.slice(-25))) {
    peaks++;
  }
  seen = remember(seen, order.amount);
}

console.log(table.join('\n'));
console.log(`peaks ${peaks}`);
