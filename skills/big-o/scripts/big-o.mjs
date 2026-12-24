// Runs a program with growing input sizes and says how its cost grows.
import { parseArgs } from 'node:util';
import { analyse, judge, modelIndex, MODELS } from './lib/growth.mjs';
import { measure } from './lib/measure.mjs';

const HELP = `big-o: how does the cost of a program grow?

  node big-o.mjs [options] -- <program> <arguments with {n}>

  --expect "n log n"   check a claim
  --fail               for scripts: exit code 1 when the claim is broken, 2 when there is not enough data
  --start 16           first size; it is doubled from there
  --max 16777216       largest size
  --limit 2            seconds one run may take before the sizes stop growing
  --budget 45          seconds for everything

The program gets the size in place of {n} and does its work once. If it prints a line "cost=<number>", that number is used:
counted steps or its own milliseconds without the start-up. Otherwise the whole run is timed.
Growth: ${MODELS.map(({ name }) => name).join(', ')}`;
const TIME_NOISE = 0.08;

try {
  process.exitCode = main(process.argv.slice(2));
} catch (error) {
  console.error(`big-o: ${error.message}`);
  process.exitCode = 3;
}

function main(argv) {
  const split = argv.indexOf('--');
  if (split === -1 || split === argv.length - 1) {
    console.log(HELP);
    return argv.length === 0 || argv.includes('--help') ? 0 : 3;
  }
  const command = argv.slice(split + 1);
  if (!command.some((part) => part.includes('{n}'))) {
    throw new Error('the command does not contain {n}, so every run would do the same');
  }
  const text = { type: 'string' };
  const { values } = parseArgs({ args: argv.slice(0, split), options: { expect: text, start: text, max: text, limit: text, budget: text, fail: { type: 'boolean' } } });
  const exit = (code) => (values.fail ? code : 0); // a clear answer is not a failed command, unless a script asks for that
  const expected = values.expect === undefined ? null : modelIndex(values.expect);
  const { points, counted } = measure(command, {
    start: positive(values.start, 16, 'start'), max: positive(values.max, 2 ** 24, 'max'),
    limitMs: 1000 * positive(values.limit, 2, 'limit'), budgetMs: 1000 * positive(values.budget, 45, 'budget'),
  });
  if (points.length === 0) {
    throw new Error('even the first size took too long. Use a smaller --start or a larger --limit');
  }
  console.log(`${'n'.padStart(12)}  ${(counted ? 'cost' : 'ms').padStart(14)}  against the size before`);
  points.forEach(({ n, cost }, i) => {
    const previous = points[i - 1];
    const ratio = previous ? `x${(cost / previous.cost).toFixed(2)} for ${(n / previous.n).toFixed(2)} times the size` : '';
    console.log(`${String(n).padStart(12)}  ${cost.toFixed(counted ? 0 : 1).padStart(14)}  ${ratio}`);
  });
  if (points.length < 5) {
    console.log('\nToo few sizes to say anything. Use a smaller --start or a larger --limit.');
    return exit(2);
  }
  const result = analyse(points, counted ? 0 : TIME_NOISE);
  if (!result.enough) {
    console.log('\nNot enough data: the work is hidden behind the start-up of the program. Use larger sizes, or let the program print "cost=<number>".');
    return exit(2);
  }
  const names = result.plausible.map((index) => `O(${MODELS[index].name})${MODELS[index].name === '2^n' ? ' or another exponential' : ''}`);
  console.log(`\nMeasured growth: ${names.join(' or ')}${Number.isFinite(result.exponent) ? `, about n^${result.exponent.toFixed(2)} at the largest sizes` : ''}`);
  if (names.length > 1) {
    console.log('The measurements fit all of these. Only reading the code can decide between them.');
  }
  console.log('This holds for these inputs and sizes. It is a measurement, not a proof, and says nothing about worse inputs.');
  if (expected === null) {
    return 0;
  }
  const verdict = judge(result, expected);
  const claim = `O(${MODELS[expected].name})`;
  console.log(verdict === 'BROKEN' ? `BROKEN: it grows faster than ${claim}.`
    : verdict === 'HOLDS' ? `HOLDS: it does not grow faster than ${claim} here.`
      : `POSSIBLE: ${claim} fits, but so does faster growth. Try larger sizes, or count steps.`);
  return exit(verdict === 'BROKEN' ? 1 : 0);
}

function positive(text, fallback, name) {
  const value = text === undefined ? fallback : Number(text);
  if (!(value > 0) || !Number.isFinite(value) || (['start', 'max'].includes(name) && !Number.isInteger(value))) {
    throw new Error(`--${name} must be a positive ${['start', 'max'].includes(name) ? 'whole ' : ''}number`);
  }
  return value;
}
