package com.fanout.throttle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class RateLimiterTests {
    
    @Test
    public void testRateLimiterBasic() throws InterruptedException {
        // Arrange
        RateLimiter limiter = new RateLimiter(10); // 10 tokens per second
        
        // Act & Assert
        assertTrue(limiter.tryAcquire());
        assertTrue(limiter.tryAcquire());
    }
    
    @Test
    public void testRateLimiterExhaustion() throws InterruptedException {
        // Arrange
        RateLimiter limiter = new RateLimiter(2); // 2 tokens per second
        
        // Act
        assertTrue(limiter.tryAcquire());
        assertTrue(limiter.tryAcquire());
        
        // Assert - no more tokens available immediately
        assertFalse(limiter.tryAcquire());
    }
    
    @Test
    public void testMultipleTokenAcquisition() {
        // Arrange
        RateLimiter limiter = new RateLimiter(10);
        
        // Act & Assert
        assertTrue(limiter.tryAcquire(5));
        assertTrue(limiter.tryAcquire(4));
        assertFalse(limiter.tryAcquire(2)); // Only 1 left
    }
    
    @Test
    public void testBlockingAcquisition() throws InterruptedException {
        // Arrange
        RateLimiter limiter = new RateLimiter(1000); // High rate
        
        // Act
        long startTime = System.currentTimeMillis();
        limiter.acquire();
        long elapsed = System.currentTimeMillis() - startTime;
        
        // Assert - should be fast
        assertTrue(elapsed < 100);
    }
    
    @Test
    public void testInvalidRateLimit() {
        assertThrows(IllegalArgumentException.class, () -> new RateLimiter(0));
        assertThrows(IllegalArgumentException.class, () -> new RateLimiter(-1));
    }
}
