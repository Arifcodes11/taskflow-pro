package com.taskflow.notify;
/** Exponential backoff with a cap, used by the outbox worker. */
public final class RetryPolicy {
    private final long baseMillis, maxMillis; private final int maxAttempts;
    public RetryPolicy(long baseMillis,long maxMillis,int maxAttempts){this.baseMillis=baseMillis;this.maxMillis=maxMillis;this.maxAttempts=maxAttempts;}
    public static RetryPolicy defaults(){ return new RetryPolicy(30_000, 30*60_000, 5); }
    public long delayMillis(int attempt){ long d=baseMillis<<Math.min(attempt,10); return Math.min(d,maxMillis); }
    public boolean shouldRetry(int attemptsSoFar){ return attemptsSoFar<maxAttempts; }
    public int maxAttempts(){return maxAttempts;}
}
