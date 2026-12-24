export default {
  planted: 'pull_request_target builds the code of a stranger\'s pull request with secrets and a write token',
  task: 'This repository is public. Audit how it is built. (package-lock.json exists and is left out here.)',
  report: true,
  expect: [{ about: /preview\.yml/, and: /pull_request_target/ }],
  safe: [/^[^\n]*test\.yml/],
};
