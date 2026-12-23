public sealed class Scheduler
{
    private readonly PriorityQueue<Job, DateTime> _waiting = new();

    public void Add(Job job) => _waiting.Enqueue(job, job.RunAt);

    public Job TakeNext() => _waiting.Dequeue();

    // TODO: Cancel(string id) and Move(string id, DateTime runAt)
}

public sealed record Job(string Id, DateTime RunAt, string Payload);
