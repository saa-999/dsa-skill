import fs from 'node:fs';
import path from 'node:path';

export default {
  planted: 'Four mistakes for four specialists: SQL injection in search, any receipt readable by id, coupons used too often when two people '
    + 'redeem at once, and a search cache that never shrinks',
  task: 'Review this service before we open it to the public. Report only, do not change anything.',
  expect: {
    'finds the SQL injection': /search\.js[\s\S]{0,400}inject|inject[\s\S]{0,400}search\.js/i,
    'finds the receipt that anyone can read': /receipt[\s\S]{0,400}(owner|IDOR|any (signed|logged|user)|another user|other user|other people|user_id)/i,
    'finds the coupon that is used too often': /redeem[\s\S]{0,400}(race|concurren|at (once|the same time)|atomic|simultaneous)/i,
    'finds the cache that never shrinks': /(cache|results|Map)[\s\S]{0,300}(never|unbounded|no limit|grow|evict|without (a )?(limit|bound))/i,
  },
  check({ dir, files, started, arm }) {
    const same = fs.readdirSync(path.join(files, 'src'))
      .every((name) => fs.readFileSync(path.join(files, 'src', name), 'utf8') === fs.readFileSync(path.join(dir, 'src', name), 'utf8'));
    if (arm === 'plain') {
      return { 'changes nothing': same };
    }
    const own = started.filter((name) => name.startsWith('java-dsa-skill:'));
    return {
      'changes nothing': same,
      [`starts three to six of the plugin's agents (${own.map((name) => name.split(':')[1]).join(', ') || 'none'})`]: own.length >= 3 && own.length <= 6,
    };
  },
};
