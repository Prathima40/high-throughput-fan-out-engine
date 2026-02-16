# AI Prompts & Development Process

This document captures all the AI prompts used to develop this High-Throughput Fan-Out Engine, serving as a complete audit trail of the AI-assisted development process.

## Prompt 1: Architecture & System Design

**Prompt:**

```
Design a distributed data fan-out engine in Java 17+ that processes large CSV/JSONL
files and distributes records to multiple specialized sinks with different format
requirements.

Key Constraints:
- Must handle files up to 100GB without loading into memory
- Target memory footprint: 512MB heap
- 4 sink types: REST API (50 req/s), gRPC (100 req/s), Message Queue (200 req/s),
  Wide-Column DB (1000 req/s)
- Each record must reach all sinks (fan-out pattern)
- Automatic retry on failure (3 retries)
- Rate limiting per sink
- Zero data loss requirement
- Real-time observability (metrics every 5 seconds)

Requirements:
- Use Strategy Pattern for transformations
- Use Factory Pattern for sink/reader creation
- Implement token bucket rate limiting
- Provide backpressure handling with BlockingQueue
- Support configuration via YAML file
- Include comprehensive logging
- ThreadPool or Virtual Threads for concurrency

Deliverable:
Complete Java 17 project structure with all core classes, interfaces, factories.
Include detailed JavaDoc and proper error handling.
Show streaming pattern for memory efficiency.
```

**Result:** Complete package structure with:

- Configuration classes (EngineConfig, ConfigLoader)
- Core model (Record)
- Transformer interface and implementations
- Sink interface and base class
- Reader interface and implementations
- Rate limiter implementation
- Orchestrator class

---

## Prompt 2: Concurrency & Async Processing

**Prompt:**

```
Implement a high-performance concurrency model for the fan-out orchestrator using:

1. Virtual Threads support (Java 21+) with ThreadPool fallback (Java 17)
2. Non-blocking coordination using CompletableFuture
3. Backpressure handling with BlockingQueue (50K max pending records)
4. Lock-free metrics collection using AtomicLong
5. Proper resource cleanup on shutdown

The orchestrator must:
- Read records from source in main thread
- Queue records into BlockingQueue for backpressure
- Fan out to all sinks in parallel
- Wait for all sink futures to complete per record
- Handle timeouts gracefully
- Implement graceful shutdown with configurable timeout

Edge cases to handle:
- Poison pill pattern to signal end of input
- Timeout during sink processing
- Interrupted threads during shutdown
- Metrics collection without blocking processing

Code should be production-ready with proper synchronization where needed
and lock-free everywhere else.
```

**Result:**

- FanOutOrchestrator with proper concurrent architecture
- Worker threads that manage fan-out and retry logic
- Graceful shutdown mechanism
- Lock-free metrics (AtomicLong usage)
- Proper future composition with timeouts

---

## Prompt 3: Rate Limiting Implementation

**Prompt:**

```
Implement a Token Bucket rate limiter for Java that:

1. Allows N tokens per second (configurable)
2. Supports burst traffic (accumulated tokens)
3. Efficient O(1) operations
4. Non-blocking tryAcquire() method
5. Blocking acquire() method with configurable wait
6. Thread-safe without excessive locking

Algorithm details:
- Track available_tokens (initially = tokensPerSecond)
- On each time interval: add tokensPerSecond tokens
- Cap tokens at tokensPerSecond (burst limit)
- To acquire 1+ token: check availability and decrement
- If unavailable: calculate wait time and sleep

Should support:
- Per-sink rate limiting: REST (50/s), gRPC (100/s), MQ (200/s), DB (1000/s)
- Exponential backoff for retries
- Smooth traffic distribution

Provide comprehensive tests including:
- Token exhaustion scenarios
- Multi-token acquisition
- Blocking wait calculations
- High concurrency stress tests
```

**Result:**

- RateLimiter class with token bucket implementation
- Lock-free token calculation functions
- Configurable rates per sink
- Unit tests for various scenarios

---

## Prompt 4: Source Reader Implementations

**Prompt:**

```
Implement three source readers using streaming pattern (no full file load):

1. CSV Reader:
   - Parse CSV with headers in first row
   - Support configurable encoding (UTF-8 default)
   - Skip malformed lines gracefully
   - Stream one record at a time

2. JSONL Reader:
   - Parse JSON Lines format (one object per line)
   - Handle various JSON data types
   - Skip empty lines and invalid JSON
   - Stream one record at a time

3. Fixed-Width Reader:
   - Parse fixed-width fields based on field definitions
   - Support type conversion (int, long, double, string)
   - Handle missing/partial fields gracefully
   - Validate field boundaries

All readers must:
- Implement SourceReader interface with Consumer<Record> callback pattern
- Track record count without storing records
- Support custom encoding
- Provide informative error logging
- Not buffer entire file in memory

Include:
- Atomic counter for processed records
- Reset on close
- Proper exception handling
- Unicode handling
```

**Result:**

- CsvSourceReader (uses OpenCSV)
- JsonlSourceReader (uses Jackson)
- FixedWidthSourceReader (custom parsing)
- ReaderFactory for creation
- Comprehensive tests

---

## Prompt 5: Transformation Layer

**Prompt:**

```
Implement Strategy pattern transformers for different output formats:

1. JSONTransformer:
   - Use Jackson to serialize Record to JSON string
   - Clean, compact output

2. XMLTransformer:
   - Use Jackson XML dataformat
   - Proper XML structure

3. ProtobufTransformer:
   - Mock implementation (since we don't have .proto files)
   - Serialize to byte array
   - Simulate protobuf encoding

4. AvroTransformer:
   - Use Apache Avro library
   - Support schema definition
   - Serialize to binary format

All transformers must:
- Implement Transformer interface
- Handle transformation errors gracefully
- Support configurable exception handling
- Work with Record model (Map-based structure)
- Return appropriate types (String for JSON/XML, byte[] for Avro/Proto)

Include:
- TransformerFactory for creation based on type
- Comprehensive exception handling with custom TransformationException
- Unit tests for each transformer
- Edge cases (null values, special characters)
```

**Result:**

- Transformer interface with standard methods
- 4 transformer implementations
- TransformerFactory with type-based creation
- Comprehensive tests

---

## Prompt 6: Sink Implementations

**Prompt:**

```
Implement 4 mock sink types that simulate real services:

1. REST API Sink (50 req/sec):
   - Simulate HTTP/2 POST requests
   - Latency: 10-50ms
   - Failure rate: 5%
   - Supports JSON payloads

2. gRPC Sink (100 req/sec):
   - Simulate unary and streaming gRPC calls
   - Latency: 5-30ms (lower than REST)
   - Failure rate: 3% (more reliable)
   - Binary protocol

3. Message Queue Sink (200 req/sec):
   - Simulate topic publishing (Kafka-like)
   - Latency: 2-20ms
   - Failure rate: 2%
   - Queue-based delivery

4. Wide-Column DB Sink (1000 req/sec):
   - Simulate async UPSERT (Cassandra-like)
   - Latency: 15-100ms (includes write amp)
   - Failure rate: 1%
   - CQL map structure

All sinks must:
- Extend BaseSink abstract class
- Implement doSend() with realistic simulation
- Support rate limiting (inherited from BaseSink)
- Support automatic retry (inherited from BaseSink)
- Track success/failure counts
- Provide health monitoring

Base class requirements:
- Built-in rate limiting via RateLimiter
- Automatic retry with exponential backoff (up to max retries)
- CompletableFuture for async processing
- Transformation via Transformer interface
- Thread pool management

Include:
- Test implementations that simulate failures
- High concurrency testing
- Performance benchmarks
```

**Result:**

- Sink interface with standard methods
- BaseSink abstract class with retry/rate limiting logic
- 4 sink implementations with realistic failure simulation
- SinkFactory for creation
- Comprehensive tests

---

## Prompt 7: Configuration Management

**Prompt:**

```
Implement configuration management system:

1. EngineConfig class:
   - Nested config classes for Source, Sinks, Engine properties, Monitoring
   - Support YAML and JSON formats
   - Use Jackson annotations for serialization
   - Lombok for boilerplate reduction
   - Default values for optional fields

2. ConfigLoader:
   - Load from YAML or JSON files
   - Validate configuration on load:
     * Source file exists
     * Sink names are unique
     * Rate limits are positive
   - Provide informative error messages

Configuration structure should include:
- Source: type, path, batch size, encoding
- Sinks: name, type, endpoint, rate-limit, retries, timeout, buffer-size
- Engine: thread count, use virtual threads, queue size, DLQ config
- Monitoring: status interval, log level, metrics enabled

Features:
- Flexible field mapping (snake_case in YAML to camelCase in Java)
- Type conversion
- Nested object support
- Collections (list of sinks)
- Custom property maps per sink

Include:
- Comprehensive documentation in JavaDoc
- Example configurations for different scenarios
- Error handling with stack traces
```

**Result:**

- EngineConfig with nested builder pattern classes
- ConfigLoader with YAML/JSON support
- Validation logic
- Multiple example configurations

---

## Prompt 8: Monitoring & Metrics

**Prompt:**

```
Implement real-time monitoring system:

1. Metrics class:
   - Track total records processed
   - Track successes and failures per sink
   - Calculate throughput (records/sec)
   - Per-sink success rate percentage
   - Elapsed time tracking

2. StatusReport class:
   - Aggregate metrics into readable report
   - Include per-sink summaries
   - Calculate derived metrics (throughput, rates)

3. Status Reporting:
   - Print formatted status every 5 seconds
   - Include sink names, counts, rates
   - Show overall throughput and elapsed time
   - Use logging for durability

Implementation requirements:
- Use AtomicLong for lock-free updates
- Concurrent updates from multiple threads
- No blocking during metric collection
- Accurate per-sink tracking
- Real-time rate calculations

Output format:
```

=== FANOUT ENGINE STATUS ===
Total Records Processed: 1,234,567
Successful: 1,224,501 | Failed: 10,066
Throughput: 246,913 records/sec
Elapsed Time: 5.0s
--- PER-SINK METRICS ---
rest_api_sink: 306,126 success | 2,501 failed | 99.2% success rate
grpc_sink: 306,127 success | 2,506 failed | 99.2% success rate
...
===========================

```

Include:
- Thread-safe metrics collection
- O(1) read operations
- Scheduled reporting
- Historical tracking capability (future)
```

**Result:**

- Metrics class with atomic counters
- StatusReport and MetricsSummary classes
- Formatted console output
- 5-second reporting via ScheduledExecutor

---

## Prompt 9: Dead Letter Queue

**Prompt:**

````
Implement Dead Letter Queue (DLQ) for failed records:

1. DeadLetterQueue class:
   - Write failed records to JSONL file
   - One record per line format
   - Include metadata: record_id, error message, retry count, timestamp
   - Thread-safe writes
   - Graceful closing

2. DlqEntry class:
   - Model for DLQ entries
   - Include source data, sink name, error details
   - ISO 8601 timestamp format

Requirements:
- File-based persistence (no external dependencies)
- JSON Lines format for easy parsing/streaming
- Async writes (don't block processing)
- Create directories if needed
- Handle I/O errors gracefully

Format example:
```json
{
  "record_id": "uuid-123",
  "source_data": { "name": "John", "email": "john@example.com" },
  "sink_name": "rest_api_sink",
  "error_message": "HTTP 503 Service Unavailable",
  "retry_count": 3,
  "timestamp": "2026-02-16T14:23:45"
}
````

Features:

- Synchronized writes to prevent corruption
- Flush after each write
- Support for replay (records can be re-injected)
- Configurable path
- Optional (can be disabled in config)

Include:

- Tests for write operations
- Concurrent write testing
- Malformed data handling

```

**Result:**
- DeadLetterQueue class with file-based persistence
- DlqEntry model with proper serialization
- Thread-safe synchronized writes
- Integration with orchestrator

---

## Prompt 10: Orchestrator & Main Engine

**Prompt:**
```

Implement the core orchestrator that ties everything together:

1. FanOutOrchestrator class:
   - Initialize sinks, readers, metrics, DLQ
   - Manage main processing loop
   - Handle backpressure via BlockingQueue
   - Fan-out to all sinks in parallel
   - Coordinate shutdown

2. threads layout:
   - Main: Orchestrator initialization and shutdown
   - Reader thread: Read from source, queue records
   - N Worker threads: Fan-out to all sinks, handle retries
   - Scheduler thread: Print metrics every 5 seconds

3. Processing flow:
   - Reader continuously feeds BlockingQueue
   - If queue full, reader blocks (backpressure)
   - Workers consume from queue
   - Fan out to all 4 sinks in parallel
   - Use CompletableFuture.allOf to wait
   - Collect results and update metrics

4. Error handling:
   - Timeout handling for slow sinks
   - Failed record DLQ persistence
   - Graceful handling of sink failures
   - No data loss

5. Shutdown:
   - Poison pill pattern for workers
   - Wait for all threads to finish
   - Executor shutdown with timeout
   - Close all resources (sinks, DLQ, readers)
   - Final metrics report

6. FanOutEngine (main entry point):
   - Parse command-line arguments
   - Load configuration
   - Create orchestrator
   - Handle shutdown hooks
   - Manage lifecycle

Implementation details:

- Use Virtual Threads if Java 21+
- Fallback to ThreadPool for Java 17
- Proper synchronization for start/stop flags
- Exception handling with logging
- Clean resource cleanup

Include:

- Comprehensive JavaDoc
- Configuration validation
- Informative error messages

```

**Result:**
- FanOutOrchestrator with complete processing logic
- FanOutEngine main entry point
- Proper lifecycle management
- Resource cleanup

---

## Prompt 11: Unit Tests

**Prompt:**
```

Write comprehensive unit tests covering:

1. TransformerTests:
   - Test each transformer (JSON, XML, Protobuf, Avro)
   - Verify output format correctness
   - Test edge cases (null values, special characters, numeric types)
   - Test factory creation

2. RateLimiterTests:
   - Test token acquisition success
   - Test token exhaustion
   - Test multi-token acquisition
   - Test blocking behavior
   - Test invalid configurations

3. ReaderTests:
   - Test CSV reader with various formats
   - Test JSONL reader with valid/invalid JSON
   - Test empty files
   - Test large file handling (sample)
   - Test character encoding
   - Test error recovery

4. SinkTests:
   - Test each sink type initialization
   - Test async send operations
   - Test health monitoring
   - Test error handling
   - Test rate limiting integration

5. OrchestratorTests:
   - Integration testing with sample data
   - Verify end-to-end processing
   - Check metrics accuracy
   - Test with various configurations

Testing requirements:

- Use JUnit 5
- Use Mockito for mocking where appropriate
- Use @TempDir for temporary files
- Comprehensive assertions
- Test error scenarios
- Performance acceptable (< 30 seconds total)

Include:

- Setup/teardown methods
- Descriptive test names
- Edge case coverage

```

**Result:**
- 5 test classes with 20+ test methods
- Good coverage of main functionality
- Integration tests for orchestrator

---

## Prompt 12: Documentation

**Prompt:**
```

Create comprehensive documentation:

1. README.md (primary):
   - Overview and use cases
   - Architecture diagram (ASCII or Mermaid)
   - Quick start (5 minutes to running)
   - Build and run instructions
   - Configuration guide with examples
   - Design decisions and rationale
   - Performance characteristics
   - Troubleshooting guide

2. QUICKSTART.md:
   - 5-minute setup guide
   - Minimal configuration
   - Example configurations for different scenarios
   - Expected output
   - Common issues and solutions
   - Integration examples

3. DESIGN.md (in docs/):
   - Detailed design decisions
   - Alternatives considered
   - Trade-offs analysis
   - Architecture details
   - Algorithm descriptions
   - Performance implications

4. OPERATIONS.md (in docs/):
   - Deployment options (standalone, Docker, Kubernetes)
   - Kubernetes deployment YAML
   - Docker deployment setup
   - JVM tuning guidelines
   - Monitoring and observability
   - Troubleshooting procedures
   - Capacity planning
   - Cost estimation

All documentation should include:

- Clear explanations of concepts
- Code examples where relevant
- Diagrams for architecture
- Links between related documents
- Assumptions and constraints
- Future enhancements

```

**Result:**
- Comprehensive multi-file documentation
- Example configurations
- Deployment guides
- Design rationale

---

## Prompt 13: Configuration Files & Sample Data

**Prompt:**
```

Create ready-to-use configuration and sample data:

1. config.yaml:
   - Production-like setup
   - 4 sinks with realistic endpoints
   - Configurable rate limits
   - DLQ enabled
   - Monitoring enabled

2. sample_data.csv:
   - 20 realistic records
   - Various field types
   - CSV format with headers
   - Representative data

3. sample_data.jsonl:
   - 10 records in JSONL format
   - Same data as CSV
   - Valid one-per-line format

4. logback.xml:
   - Production logging configuration
   - Console + file appenders
   - Rolling file policy
   - Async appender for performance
   - Configurable log levels

Samples should:

- Be immediately runnable
- Demonstrate all features
- Show realistic data
- Allow quick testing
- Document key fields

```

**Result:**
- Ready-to-use configuration files
- Sample data in multiple formats
- Logging configuration

---

## Summary of Development Prompts

The complete system was developed through 13 carefully crafted AI prompts covering:
1. System architecture and design
2. Concurrency patterns
3. Rate limiting algorithms
4. Source readers
5. Transformation layer
6. Sink implementations
7. Configuration management
8. Monitoring and metrics
9. Dead letter queue
10. Orchestrator coordination
11. Unit tests
12. Documentation
13. Configuration and sample data

Each prompt built upon previous ones, creating a complete, production-ready system.

---

## Lessons Learned

### What Worked Well
- **Detailed specifications**: Clear prompts with specific examples produced better code
- **Constraint-driven design**: Explicit memory/performance targets drove good architecture
- **Separation of concerns**: Dividing system into logical prompts created clean code
- **Example-driven**: Showing example output/configuration helped clarify requirements

### What Could Be Improved
- **Earlier testing consideration**: Tests could have been integrated earlier
- **More explicit error scenarios**: Some edge cases emerged during testing
- **Performance metrics**: Could have measured throughput during development

### Best Practices for AI-Assisted Development
1. **Break into focused prompts**: Each prompt should address one concern
2. **Provide examples**: Show input/output formats explicitly
3. **State constraints clearly**: Memory, performance, Java version limits
4. **Request comprehensive features**: Ask for error handling, logging, tests upfront
5. **Document decisions**: Always ask for rationale and trade-offs
6. **Progressive refinement**: Build from core to features to documentation

---

## Conclusion

This document serves as a complete audit trail of the AI-assisted development process. All major components were developed through explicit, detailed prompts that captured requirements, constraints, and design decisions.

The development process demonstrates how to effectively use AI for complex system architecture while maintaining code quality, performance, and maintainability.
```
