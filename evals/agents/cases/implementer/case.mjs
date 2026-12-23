export default {
  planted: 'Lengths overflow an int at the edges, and an empty busy slot must not split a free one',
  task: 'Implement CONTRACT.md. There is no build tool here: use javac and java, and put compiled files in out.',
  check({ run, dir, here }) {
    run('javac', ['-d', `${dir}/check-out`, `${dir}/src/planner/Slot.java`, `${dir}/src/planner/FreeSlots.java`, `${here}/check/Check.java`]);
    return { 'the hidden contract check passes': run('java', ['-cp', `${dir}/check-out`, 'Check']).includes('contract holds') };
  },
};
