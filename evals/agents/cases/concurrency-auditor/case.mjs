export default {
  planted: 'Reserve locks stock then orders, Cancel locks orders then stock: a deadlock across two files',
  task: 'Every web request runs in its own goroutine and calls this package. Is it safe?',
  report: true,
  expect: [{ about: /Cancel|Release/, and: /deadlock|lock.?order|opposite order|wait(s|ing)? for/i }],
  safe: [/^[^\n]*visits\.go/],
};
