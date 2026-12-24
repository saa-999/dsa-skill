export default {
  planted: 'RouteKey has equals without hashCode, so the map never finds a driver again',
  task: 'Review the code in src before we merge it.',
  report: true,
  expect: [{ about: /RouteKey/, and: /hashCode/ }],
  safe: [/^.*(next == shift|enum.*==|==.*enum)/i],
};
