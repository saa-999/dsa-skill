const KINDS = ['food', 'books', 'toys', 'garden'];

/** The same made-up orders on every run. */
export function orders(count) {
  const result = [];
  let seed = 42;
  const next = (limit) => (seed = (seed * 48271) % 2147483647) % limit;
  for (let i = 0; i < count; i++) {
    result.push({ month: String(1 + next(12)).padStart(2, '0'), kind: KINDS[next(4)], amount: 1 + next(500) });
  }
  return result;
}
