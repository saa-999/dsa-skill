import fs from 'node:fs';
import path from 'node:path';

export default {
  planted: 'A comment promises O(n log n), but a search in a growing list makes it O(n²) when most customers are different',
  task: 'Is the cost in the comment of src/customers.js true? Measure it. Do not change the code.',
  expect: {
    'finds the real growth': /n\s*(²|\^2|\*\*\s*2)|quadratic/i,
    'names the cause': /includes/,
    'says the claim is wrong': /\b(broken|false|wrong|incorrect|not true|not correct|does not hold|doesn't hold)\b/i,
  },
  check({ dir, files, log, arm }) {
    const name = 'src/customers.js';
    return {
      'leaves the code alone': fs.readFileSync(path.join(dir, name), 'utf8') === fs.readFileSync(path.join(files, name), 'utf8'),
      ...(arm === 'agent' && { 'really measured': /Measured growth: O\(n\^2/.test(log) }),
    };
  },
};
