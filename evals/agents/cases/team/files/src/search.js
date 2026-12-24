import { queryWithRetry } from './db.js';

const ORDER = { newest: 'created_at DESC', value: 'value DESC', name: 'title ASC' };
const results = new Map();

/** Public search. The same question is asked again and again, so answers are remembered for a minute. */
export async function search(text, sort) {
  const order = Object.hasOwn(ORDER, sort) ? ORDER[sort] : ORDER.newest;
  const key = `${order}|${text}`;
  const known = results.get(key);
  if (known && known.until > Date.now()) {
    return known.rows;
  }
  const rows = await queryWithRetry(
    `SELECT code, title, value FROM coupons WHERE title ILIKE '%${text}%' ORDER BY ${order} LIMIT 50`);
  results.set(key, { rows, until: Date.now() + 60_000 });
  return rows;
}
