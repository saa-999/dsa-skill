export default {
  planted: 'One best price per airport throws away a dearer arrival that used fewer stops',
  task: 'Check the plan in plan.md and route.py, and tell me the right model and algorithm.',
  expect: {
    'puts the stops into the state, or limits the rounds': /\((airport|city|node|vertex|place|v|u|a)\w*,\s*(stops?|used|flights?|edges?|legs?|k|hops?|remaining)[^)]*\)|Bellman|K\s*\+\s*1 (rounds|edges|flights|passes)/i,
    'explains why the plan fails': /fewer (stops|flights|legs|edges)|more stops (left|remaining)|stops (left|remaining)|prun|discard|overwrit|thrown? away|throws away|block|skipped|dominat/i,
    'says the plan is wrong': /wrong|incorrect|not correct|fails?\b|bug|broken|miss/i,
  },
};
