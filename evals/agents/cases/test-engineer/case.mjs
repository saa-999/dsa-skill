import fs from 'node:fs';

export default {
  planted: 'Ten items in four parts give 3, 3, 3, 1: lengths differ by two. The only test uses a case that works',
  task: 'chunks.py has almost no tests. Write good ones in test_chunks.py.',
  check({ run, dir, here, files }) {
    const unchanged = fs.readFileSync(`${dir}/chunks.py`, 'utf8') === fs.readFileSync(`${files}/chunks.py`, 'utf8');
    const tests = () => run('python', ['-B', '-m', 'unittest', 'discover', '-p', 'test*.py'], { cwd: dir, mayFail: true });
    const withBug = tests();
    fs.copyFileSync(`${here}/check/chunks.py`, `${dir}/chunks.py`);
    const withFix = tests();
    return {
      'the code under test was left alone': unchanged,
      'its tests fail on the bug': /FAILED/.test(withBug),
      'its tests pass on a correct version': /\bOK\b/.test(withFix) && !/FAILED/.test(withFix),
    };
  },
};
