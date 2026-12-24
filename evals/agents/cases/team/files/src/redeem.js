import { query } from './db.js';

const refuse = (status, message) => Object.assign(new Error(message), { status });

/** Uses a coupon once for this user. Each coupon can be used a limited number of times in total. */
export async function redeem(code, userId) {
  const [coupon] = await query('SELECT id, uses_left, value FROM coupons WHERE code = $1', [code]);
  if (!coupon) {
    throw refuse(404, 'No such coupon');
  }
  if (coupon.uses_left < 1) {
    throw refuse(409, 'This coupon has run out');
  }
  await query('UPDATE coupons SET uses_left = $1 WHERE id = $2', [coupon.uses_left - 1, coupon.id]);
  const [saved] = await query(
    'INSERT INTO receipts (user_id, coupon_id, value) VALUES ($1, $2, $3) RETURNING id, value', [userId, coupon.id, coupon.value]);
  return saved;
}
