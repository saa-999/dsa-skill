// Running the user's program with growing input sizes, within a fixed amount of time.
import { spawnSync } from 'node:child_process';

const MINIMUM_POINTS = 8;

/** Runs the command once. Returns {cost, counted}, or null when it took longer than the limit. */
export function runOnce(command, n, limitMs) {
  const [program, ...args] = command.map((part) => part.replaceAll('{n}', String(n)));
  const start = process.hrtime.bigint();
  const result = spawnSync(program, args, { encoding: 'utf8', timeout: limitMs, killSignal: 'SIGKILL', maxBuffer: 64 * 1024 * 1024 });
  const elapsed = Number(process.hrtime.bigint() - start) / 1e6;
  if (result.error?.code === 'ETIMEDOUT') {
    return null;
  }
  if (result.error || result.status !== 0) {
    throw new Error(`the program failed for n = ${n}: ${(result.error?.message ?? (result.stderr || result.stdout)).trim().slice(0, 500)}`);
  }
  const printed = /^\s*cost\s*[=:]\s*(\d+(?:\.\d+)?)\s*$/m.exec(result.stdout);
  return printed ? { cost: Number(printed[1]), counted: true } : { cost: elapsed, counted: false };
}

/**
 * Doubles n until one run reaches the limit, then fills the gaps between the largest sizes, where the growth shows.
 * With time, the fastest of several runs counts: other programs can only make a run slower.
 */
export function measure(command, { start = 16, max = 2 ** 24, limitMs = 2000, repeat = 3, budgetMs = 45_000, now = Date.now, run = runOnce }) {
  const deadline = now() + budgetMs;
  const points = [];
  let counted;
  const at = (n) => {
    let best = null;
    for (let i = 0; i < (counted ? 1 : repeat); i++) {
      const result = run(command, n, limitMs * 2);
      if (!result) {
        return best !== null;
      }
      if (counted !== undefined && counted !== result.counted) {
        throw new Error('the program printed "cost=" for some sizes and not for others');
      }
      counted = result.counted;
      best = best === null ? result.cost : Math.min(best, result.cost);
    }
    points.push({ n, cost: Math.max(best, 1e-9) });
    points.sort((x, y) => x.n - y.n);
    return best <= limitMs || counted;
  };
  let tooLarge = max + 1;
  for (let n = start; n <= max && now() < deadline; n *= 2) {
    const began = now();
    if (!at(n)) {
      tooLarge = n;
      break;
    }
    if (now() - began > limitMs * repeat) {
      tooLarge = n * 2;
      break;
    }
  }
  while (points.length > 0 && points.length < MINIMUM_POINTS && now() < deadline) {
    // Between the two largest sizes that work, or between the largest and the first that does not.
    const top = points.slice(-4).map(({ n }) => n);
    if (tooLarge <= max && tooLarge > top.at(-1)) {
      top.push(tooLarge);
    }
    const gaps = top.slice(1).map((n, i) => ({ from: top[i], to: n })).filter(({ from, to }) => to - from > 1);
    if (gaps.length === 0) {
      break;
    }
    const widest = gaps.reduce((x, y) => (y.to / y.from >= x.to / x.from ? y : x));
    const middle = Math.floor((widest.from + widest.to) / 2);
    const before = points.length;
    at(middle);
    if (points.length === before) {
      tooLarge = middle;
    }
  }
  return { points, counted: counted ?? false };
}
