export default {
  planted: 'A repeated charge after a timeout takes the money twice',
  task: 'Review the interface in payments.ts before two teams build on it, and propose a better one.',
  expect: {
    'sees the double charge': /(twice|double|two times|again|duplicate)/i,
    'adds an idempotency key': /idempoten/i,
    'replaces the boolean result': /pending|unknown|declin|discriminated|status/i,
    'money without floating point': /minor unit|cents|halala|integer|floating/i,
  },
};
