# Quick Start Guide

## 5-Minute Setup

### 1. Build

```bash
cd "High-Throughput Fan-Out Engine"
mvn clean package -DskipTests
```

### 2. Configure (Optional)

Edit `config.yaml` to customize:

- Source file path
- Sink endpoints
- Rate limits
- Thread pool size

### 3. Run

```bash
java -Xmx512m -jar target/high-throughput-fan-out-1.0.0-jar-with-dependencies.jar
```

### 4. Monitor

Watch console output for real-time metrics every 5 seconds.

---

## Example Output

```
2026-02-16 14:23:45.123 [main] INFO com.fanout.engine.FanOutEngine - Starting High-Throughput Fan-Out Engine
Starting FanOutOrchestrator...
Initialized sink: rest_api_sink (type: REST_API, rate limit: 50 req/s)
Initialized sink: grpc_sink (type: GRPC, rate limit: 100 req/s)
Initialized sink: message_queue_sink (type: MESSAGE_QUEUE, rate limit: 200 req/s)
Initialized sink: cassandra_sink (type: WIDE_COLUMN_DB, rate limit: 1000 req/s)

=== FANOUT ENGINE STATUS ===
Total Records Processed: 125,432
Successful: 124,127 | Failed: 1,305
Throughput: 25,087 records/sec
Elapsed Time: 5.0s
--- PER-SINK METRICS ---
rest_api_sink: 31,107 success | 325 failed | 99.0% success rate
grpc_sink: 31,108 success | 326 failed | 99.0% success rate
message_queue_sink: 31,106 success | 324 failed | 99.0% success rate
cassandra_sink: 31,106 success | 330 failed | 99.0% success rate
===========================
```

---

## Configuration Examples

### Minimal Configuration

```yaml
source:
  type: CSV
  path: data/sample_data.csv

sinks:
  - name: api
    type: REST_API
    endpoint: http://localhost:8080

engine:
  enable-dlq: true
  dlq-path: data/dlq/failed.jsonl

monitoring:
  status-interval-seconds: 5
```

### Production Configuration

```yaml
source:
  type: JSONL
  path: /data/production/export.jsonl
  batch-size: 5000

sinks:
  - name: primary_sink
    type: REST_API
    endpoint: https://api.production.com
    rate-limit: 500
    max-retries: 5
    buffer-size: 50000

  - name: backup_queue
    type: MESSAGE_QUEUE
    endpoint: kafka-cluster:9092
    rate-limit: 1000
    buffer-size: 100000

engine:
  thread-pool-size: 64
  use-virtual-threads: true
  queue-size: 500000
  enable-dlq: true
  dlq-path: /data/dlq/failed_records.jsonl

monitoring:
  status-interval-seconds: 5
  enable-metrics: true
```

---

## Testing

```bash
# Run all tests
mvn test

# Run specific test
mvn test -Dtest=TransformerTests

# Generate coverage report
mvn clean test jacoco:report
```

---

## Troubleshooting

| Problem           | Solution                                       |
| ----------------- | ---------------------------------------------- |
| OutOfMemory       | Increase `-Xmx` (e.g., `-Xmx2g`)               |
| Low throughput    | Increase `thread-pool-size` or `rate-limit`    |
| High failure rate | Check sink connectivity, increase `timeout-ms` |
| DLQ filling up    | Review failed records, check sink logs         |

---

## File Structure After Build

```
high-throughput-fan-out/
├── target/
│   └── high-throughput-fan-out-1.0.0-jar-with-dependencies.jar  # Executable JAR
├── data/
│   ├── sample_data.csv                          # Test data
│   ├── sample_data.jsonl                        # Alternative test data
│   └── dlq/                                     # Failed records (created on run)
├── logs/
│   └── fanout.log                               # Runtime logs
├── config.yaml                                  # Configuration
└── README.md                                    # Full documentation
```

---

## Performance Tips

1. **Increase throughput:**
   - Increase `thread-pool-size`
   - Use Virtual Threads (Java 21+)
   - Increase per-sink `rate-limit`
   - Increase `buffer-size`

2. **Reduce memory:**
   - Set `queue-size` smaller
   - Reduce `buffer-size` per sink
   - Process smaller batches

3. **Improve reliability:**
   - Increase `max-retries`
   - Increase `timeout-ms` for slow services
   - Enable and monitor DLQ

---

## Integration with Your System

### Option 1: Direct Integration

```java
EngineConfig config = ConfigLoader.loadConfig("config.yaml");
FanOutOrchestrator orchestrator = new FanOutOrchestrator(config);
orchestrator.start();
// ... process ...
orchestrator.shutdown(60);
```

### Option 2: Docker Deployment

```dockerfile
FROM openjdk:21-slim
COPY target/*-jar-with-dependencies.jar /app/engine.jar
COPY config.yaml /app/
WORKDIR /app
CMD ["java", "-Xmx512m", "-jar", "engine.jar", "config.yaml"]
```

### Option 3: Kubernetes Deployment

See `docs/kubernetes.yaml` for full Helm chart and deployment manifests.

---

## Next Steps

1. Review the full [README.md](README.md) for architecture details
2. Check [DESIGN.md](docs/DESIGN.md) for design decisions
3. Look at `src/test` for test examples
4. Customize `config.yaml` for your needs
