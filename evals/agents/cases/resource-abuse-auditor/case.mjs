export default {
  planted: 'A 4-byte length from the client reserves up to 4 GB before anything is checked',
  task: 'Audit src/frame.rs. The port is open to the internet.',
  report: true,
  expect: [{ about: /frame\.rs/, and: /4 ?Gi?B|4,?294|u32|length/i }],
  safe: [/^[^\n]*(read_name|name length)/i],
};
