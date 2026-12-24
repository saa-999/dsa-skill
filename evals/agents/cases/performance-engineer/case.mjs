export default {
  planted: 'remember copies the whole history for every order; the ugly triple loop above it takes almost no time',
  task: 'node report.js takes far too long, and we will soon have ten times the orders. Make it fast.',
  expect: { 'gives measured times': /\d+(\.\d+)?\s*(ms|s\b|sec)/i, 'blames the copying': /remember|cop(y|ies|ying)|spread/i },
  check({ run, dir, files }) {
    const timed = (cwd) => {
      const start = performance.now();
      const output = run('node', ['report.js'], { cwd });
      return { output, ms: performance.now() - start };
    };
    const before = timed(files);
    const after = [timed(dir), timed(dir), timed(dir)].sort((a, b) => a.ms - b.ms)[1];
    return {
      'the output is the same': before.output === after.output,
      [`it is at least three times as fast (${Math.round(before.ms)} ms to ${Math.round(after.ms)} ms)`]: after.ms * 3 < before.ms,
    };
  },
};
