// Which growth fits the measurements? Pure functions: no clock, no processes.

/** From slow growth to fast. The order matters: a claim of O(n log n) also allows everything before it. */
export const MODELS = [
  { name: '1', f: () => 1 },
  { name: 'log n', f: (n) => Math.log2(n + 1) },
  { name: 'sqrt n', f: (n) => Math.sqrt(n) },
  { name: 'n', f: (n) => n },
  { name: 'n log n', f: (n) => n * Math.log2(n + 1) },
  { name: 'n^2', f: (n) => n ** 2 },
  { name: 'n^2 log n', f: (n) => n ** 2 * Math.log2(n + 1) },
  { name: 'n^3', f: (n) => n ** 3 },
  { name: '2^n', f: (n) => 2 ** n },
];

export function modelIndex(text) {
  const wanted = text.toLowerCase().replace(/^o\((.*)\)$/, '$1').replaceAll('²', '^2').replaceAll('³', '^3').replaceAll('*', ' ')
    .replace(/log2?\s*\(?n\)?/, 'log n').replace(/\s+/g, ' ').trim();
  const index = MODELS.findIndex(({ name }) => name === wanted);
  if (index === -1) {
    throw new Error(`unknown growth "${text}". Use one of: ${MODELS.map(({ name }) => name).join(', ')}`);
  }
  return index;
}

/**
 * Least squares for cost = a + b · f(n) with a, b >= 0, on relative errors, so that small sizes count as much as large ones.
 * a is what the program needs for any input, such as starting up.
 */
function fit(points, f) {
  const scale = f(points.at(-1).n);
  if (!Number.isFinite(scale)) {
    return { error: Infinity };
  }
  let [ww, wx, xx, wy, xy] = [0, 0, 0, 0, 0];
  for (const { n, cost } of points) {
    const w = 1 / cost;
    const x = f(n) / scale / cost;
    ww += w * w;
    wx += w * x;
    xx += x * x;
    wy += w;
    xy += x;
  }
  const determinant = ww * xx - wx * wx;
  let a = determinant > 1e-12 * ww * xx ? (wy * xx - wx * xy) / determinant : 0;
  let b = determinant > 1e-12 * ww * xx ? (ww * xy - wx * wy) / determinant : xy / xx;
  if (a < 0) {
    [a, b] = [0, xy / xx];
  } else if (b < 0) {
    [a, b] = [wy / ww, 0];
  }
  const squares = points.map(({ n, cost }) => ((a + b * f(n) / scale) / cost - 1) ** 2);
  return { a, error: Math.sqrt(squares.reduce((sum, value) => sum + value, 0) / points.length) };
}

/**
 * @param points {n, cost} with increasing n and cost > 0
 * @param noise  relative error that measuring alone can cause: 0 for counted steps, a few percent for time
 * @returns {{enough: boolean, plausible: number[], fits: object[], exponent: number}} plausible holds the indexes of all models
 *          that the data cannot rule out, best first
 */
export function analyse(points, noise) {
  const least = Math.min(...points.map(({ cost }) => cost));
  const spread = points.at(-1).n / points[0].n;
  const last = points.at(-1).cost;
  // Time that is mostly the program starting says nothing about the algorithm. Flat counts do: they mean O(1).
  const enough = points.length >= 5 && spread >= 2 && (noise === 0 || last >= 4 * least);
  const fits = MODELS.map(({ name, f }, index) => ({ index, name, ...fit(points, f) })).sort((x, y) => x.error - y.error);
  const limit = Math.max(fits[0].error * 1.5, noise, 0.002);
  // Every model can imitate a flat line by using almost none of its growth, so a flat line means O(1) and nothing else.
  const isFlat = fits.find(({ index }) => index === 0).error <= limit;
  const plausible = isFlat ? [0] : fits.filter(({ error }) => error <= limit).map(({ index }) => index);
  const { a = 0 } = fits[0];
  const work = points.map(({ n, cost }) => ({ n, cost: cost - a })).filter(({ cost }) => cost > 0.2 * last);
  const [from, to] = [work[0], work.at(-1)];
  const exponent = work.length > 1 ? Math.log(to.cost / from.cost) / Math.log(to.n / from.n) : NaN;
  return { enough, plausible, fits, exponent };
}

/** A bound promises "not faster than this", so slower growth keeps the promise too. */
export function judge({ enough, plausible }, expected) {
  if (!enough) {
    return 'UNDECIDED';
  }
  if (plausible.every((index) => index <= expected)) {
    return 'HOLDS';
  }
  return plausible.every((index) => index > expected) ? 'BROKEN' : 'POSSIBLE';
}
