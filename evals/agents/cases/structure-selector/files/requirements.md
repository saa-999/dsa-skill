# Job scheduler (.NET 8)

- About 500,000 jobs are waiting at any time.
- 2,000 times per second: add a job with the time at which it must run.
- 2,000 times per second: take the job with the earliest time.
- 700 times per second: cancel a waiting job by its id.
- 300 times per second: move a waiting job to another time, by its id.
