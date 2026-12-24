export default {
  planted: 'Each connection adds a listener to prices and never removes it, so closed sockets stay in memory',
  task: 'The process grows by about 200 MB a day until it is restarted. Find out why. The code is in src.',
  report: true,
  expect: [{ about: /server\.ts/, and: /listener|prices\.o(n|ff)|removeListener|handler/i }],
  safe: [/^[^\n]*recent\.ts/],
};
