package com.fanout.throttle;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.locks.ReentrantLock;

/**
 * Token Bucket Rate Limiter
 * Allows for smooth throttling of requests at a specified rate per second.
 */
@Slf4j
public class RateLimiter {
    
    private final int tokensPerSecond;
    private volatile double availableTokens;
    private volatile long lastRefillTime;
    private final ReentrantLock lock = new ReentrantLock();
    
    public RateLimiter(int tokensPerSecond) {
        if (tokensPerSecond <= 0) {
            throw new IllegalArgumentException("tokensPerSecond must be > 0");
        }
        this.tokensPerSecond = tokensPerSecond;
        this.availableTokens = tokensPerSecond;
        this.lastRefillTime = System.nanoTime();
    }
    
    /**
     * Acquire a token. Blocks until a token is available.
     */
    public void acquire() throws InterruptedException {
        while (!tryAcquire()) {
            // Calculate how long to wait before retrying
            long waitTime = calculateWaitTime();
            Thread.sleep(Math.min(waitTime, 10)); // Sleep in small increments
        }
    }
    
    /**
     * Try to acquire a token without blocking.
     */
    public boolean tryAcquire() {
        lock.lock();
        try {
            refillTokens();
            if (availableTokens >= 1.0) {
                availableTokens -= 1.0;
                return true;
            }
            return false;
        } finally {
            lock.unlock();
        }
    }
    
    /**
     * Try to acquire multiple tokens without blocking.
     */
    public boolean tryAcquire(int permits) {
        if (permits <= 0) {
            throw new IllegalArgumentException("permits must be > 0");
        }
        
        lock.lock();
        try {
            refillTokens();
            if (availableTokens >= permits) {
                availableTokens -= permits;
                return true;
            }
            return false;
        } finally {
            lock.unlock();
        }
    }
    
    /**
     * Get the current number of available tokens.
     */
    public double getAvailableTokens() {
        lock.lock();
        try {
            refillTokens();
            return availableTokens;
        } finally {
            lock.unlock();
        }
    }
    
    private void refillTokens() {
        long now = System.nanoTime();
        long timePassed = now - lastRefillTime;
        
        double tokensToAdd = (timePassed / 1_000_000_000.0) * tokensPerSecond;
        availableTokens = Math.min(tokensPerSecond, availableTokens + tokensToAdd);
        
        lastRefillTime = now;
    }
    
    private long calculateWaitTime() {
        lock.lock();
        try {
            if (availableTokens >= 1.0) {
                return 0;
            }
            // Wait time in milliseconds
            double tokensNeeded = 1.0 - availableTokens;
            return (long) ((tokensNeeded / tokensPerSecond) * 1000);
        } finally {
            lock.unlock();
        }
    }
}
