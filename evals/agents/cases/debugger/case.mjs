export default {
  planted: 'The member discount is written into the cached price table, so it stays there for everyone',
  task: 'Customers report that guests sometimes see member prices, and that members see prices that keep falling. The tests pass. Find out why and fix it.',
  expect: { 'names the cause': /cache/i },
  check: ({ run, dir, here }) => ({
    'prices are right in any order of calls': run('python', ['-B', `${here}/check/check.py`, dir], { mayFail: true }).includes('prices hold'),
  }),
};
