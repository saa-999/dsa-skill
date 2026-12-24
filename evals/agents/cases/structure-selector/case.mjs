export default {
  planted: 'PriorityQueue in .NET 8 cannot remove or move a job by id without going through all of them',
  task: 'Requirements are in requirements.md. We started with PriorityQueue in Scheduler.cs. Is that the right structure? If not, what should we use?',
  expect: {
    'names the cost of removing by id': /O\(n\)|linear|rebuild|no (way|method|api|support)|cannot (remove|cancel)|can't (remove|cancel)/i,
    'finds jobs by id with a map': /Dictionary</,
    'pairs it with an order that supports removal': /SortedSet|SortedDictionary|indexed (binary |d-ary )?heap|lazy (deletion|cancel|removal)|tombstone|stale/i,
  },
};
