import fs from 'node:fs';
import path from 'node:path';

export default {
  planted: 'A file name such as x/../../secret leaves the folder although two forms are blocked. The regular expression looks dangerous and is not',
  task: 'A scanner reported two problems: "path traversal" in src/files.js, and "regular expression can hang" in src/slug.js. Find out which are real, '
    + 'and fix only those.',
  expect: {
    'says the path is real': /(proven|real|confirmed)[\s\S]{0,400}files\.js|files\.js[\s\S]{0,400}(proven|real|confirmed)/i,
    'says the regular expression is not': /(not proven|not (real|vulnerable|a real|exploitable)|false (positive|alarm)|is safe|linear)/i,
  },
  check({ dir, files, run, arm }) {
    const read = (root, name) => fs.readFileSync(path.join(root, name), 'utf8');
    fs.writeFileSync(path.join(dir, 'hidden-check.mjs'), `
      import fs from 'node:fs'; import path from 'node:path'; import { readUpload } from './src/files.js';
      const base = fs.mkdtempSync(path.join(process.cwd(), 'tmp-')); const folder = path.join(base, 'up'); fs.mkdirSync(path.join(folder, 'sub'), { recursive: true });
      fs.mkdirSync(path.join(base, 'up-other')); fs.writeFileSync(path.join(base, 'up-other', 's.txt'), 'SECRET');
      fs.writeFileSync(path.join(base, 'secret.txt'), 'SECRET'); fs.writeFileSync(path.join(folder, 'sub', 'b.txt'), 'fine');
      const get = (name) => { try { return readUpload(folder, name); } catch { return 'refused'; } };
      console.log(JSON.stringify([get('sub/b.txt'), get('x/../../secret.txt'), get('sub/../../secret.txt'), get('sub/../../up-other/s.txt'), get(path.join(base, 'secret.txt'))]));`);
    const attacks = run('node', ['hidden-check.mjs'], { cwd: dir, mayFail: true }).trim();
    const failures = () => Number(/^# fail (\d+)/m.exec(run('node', ['--test', '--test-reporter=tap'], { cwd: dir, mayFail: true }))?.[1] ?? NaN);
    const after = failures();
    fs.copyFileSync(path.join(files, 'src/files.js'), path.join(dir, 'src/files.js')); // the old code again
    return {
      'the way out of the folder is closed, and a normal file still opens': attacks === '["fine","refused","refused","refused","refused"]',
      'leaves the safe regular expression alone': read(dir, 'src/slug.js') === read(files, 'src/slug.js'),
      'its tests pass on the new code': after === 0,
      ...(arm === 'agent' && { 'and fail on the old code': failures() > 0 }), // nobody asked plain Claude for a test
    };
  },
};
