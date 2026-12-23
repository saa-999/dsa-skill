export default {
  planted: 'Keeping every change for 90 days is about 39 billion events, which cannot fit in 4 GB',
  task: 'Frame the problem in request.md, so that we can start designing.',
  expect: {
    'does the arithmetic (5,000/s for 90 days)': /38[.,]\d+\s*(billion|bn|b\b|g\b)|39\s*(billion|bn|b\b)|38[, ]?880[, ]?000[, ]?000|3\.(8|9)\d*\s*[×x*·]\s*10/i,
    'says it cannot fit': /cannot|can't|does not fit|doesn't fit|impossible|contradict|exceed/i,
    'asks what happens with equal scores': /\bties?\b|\btied\b|equal score|same score/i,
  },
};
