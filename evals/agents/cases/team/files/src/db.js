import pg from 'pg';

const pool = new pg.Pool({ connectionString: process.env.DATABASE_URL, max: 20 });

export const query = (text, values) => pool.query(text, values).then((result) => result.rows);

/** Tries again when the database is busy, after a short and slightly different wait each time. */
export async function queryWithRetry(text, values, attempts = 3) {
  for (let attempt = 1; ; attempt++) {
    try {
      return await query(text, values);
    } catch (error) {
      if (attempt === attempts || error.code !== '53300') {
        throw error;
      }
      await new Promise((resolve) => setTimeout(resolve, 100 * attempt + Math.random() * 50));
    }
  }
}
