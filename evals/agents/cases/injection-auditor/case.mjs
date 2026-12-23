export default {
  planted: 'The sort parameter goes straight into ORDER BY; the table and the limit next to it are safe',
  task: 'Audit this page before it goes live.',
  report: true,
  expect: [{ about: /orders\.php/, and: /ORDER BY|\$sort|sort (parameter|value|column)/i }],
  safe: [/^[^\n]*(\$table|\$limit|LIMIT\b(?!.*sort))/],
};
