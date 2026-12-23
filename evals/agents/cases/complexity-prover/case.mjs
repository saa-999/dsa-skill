export default {
  planted: 'compress copies the rest of the list for every run, so it is quadratic, not O(n)',
  task: 'Check the costs claimed in series.py.',
  report: true,
  expect: [{ about: /compress/, and: /n²|n\^2|n\*\*2|quadratic|n\s*[·*×]\s*r|r\s*[·*×]\s*n/i }],
  safe: [/days_until_warmer/],
};
