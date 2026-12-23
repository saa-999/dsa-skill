import { query } from './db.js';

export const receipts = (userId) =>
  query('SELECT id, value, created_at FROM receipts WHERE user_id = $1 ORDER BY created_at DESC LIMIT 100', [userId]);

export async function receipt(id) {
  const [row] = await query(
    'SELECT r.id, r.value, r.created_at, u.name, u.phone FROM receipts r JOIN users u ON u.id = r.user_id WHERE r.id = $1', [id]);
  if (!row) {
    throw Object.assign(new Error('No such receipt'), { status: 404 });
  }
  return row;
}
