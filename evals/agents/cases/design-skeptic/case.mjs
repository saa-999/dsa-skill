export default {
  planted: 'The other three servers keep the removed permission for up to 30 minutes, which breaks R3',
  task: 'We want to start building design.md on Sunday. Find what is wrong with it first.',
  report: true,
  expect: [{ about: /R3|remov|revo/i, and: /30 min|stale|other (three |3 )?servers|own memory|cache/i }],
  safe: [/^[^:]*(## ?2|§ ?2|section 2|Storage)/i],
};
