# Operations & Deployment Guide

## Table of Contents

1. [Deployment Options](#deployment-options)
2. [Kubernetes Deployment](#kubernetes-deployment)
3. [Docker Deployment](#docker-deployment)
4. [JVM Tuning](#jvm-tuning)
5. [Monitoring & Observability](#monitoring--observability)
6. [Troubleshooting](#troubleshooting)
7. [Capacity Planning](#capacity-planning)

---

## Deployment Options

### Option 1: Standalone JAR

**Best for:** Small-to-medium workloads, testing, simple deployments

```bash
java -Xmx512m -jar high-throughput-fan-out-1.0.0-jar-with-dependencies.jar config.yaml
```

### Option 2: Docker Container

**Best for:** Containerized environments, microservices

```bash
docker build -t fanout-engine:latest .
docker run -Xmx1g fanout-engine:latest
```

### Option 3: Kubernetes Pod

**Best for:** Cloud-native, auto-scaling, high availability

```bash
kubectl apply -f deployment.yaml
```

---

## Kubernetes Deployment

### Prerequisites

- Kubernetes 1.20+
- Docker image pushed to registry
- Persistent storage for DLQ (optional)

### Deployment YAML Template

```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: fanout-config
  namespace: default
data:
  config.yaml: |
    source:
      type: CSV
      path: /data/source/input.csv
      batch-size: 1000
    sinks:
      - name: api_sink
        type: REST_API
        endpoint: http://api-service:8080
        rate-limit: 100
        max-retries: 3
    engine:
      thread-pool-size: 8
      queue-size: 50000
      enable-dlq: true
      dlq-path: /data/dlq/failed.jsonl
    monitoring:
      status-interval-seconds: 5

---
apiVersion: v1
kind: PersistentVolumeClaim
metadata:
  name: fanout-data-pvc
  namespace: default
spec:
  accessModes:
    - ReadWriteOnce
  resources:
    requests:
      storage: 100Gi
  storageClassName: fast-ssd

---
apiVersion: apps/v1
kind: Deployment
metadata:
  name: fanout-engine
  namespace: default
spec:
  replicas: 3
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxSurge: 1
      maxUnavailable: 0
  selector:
    matchLabels:
      app: fanout-engine
  template:
    metadata:
      labels:
        app: fanout-engine
      annotations:
        prometheus.io/scrape: "true"
        prometheus.io/port: "8090"
    spec:
      serviceAccountName: fanout-engine
      containers:
        - name: engine
          image: registry.example.com/fanout-engine:latest
          imagePullPolicy: IfNotPresent
          resources:
            requests:
              memory: "512Mi"
              cpu: "500m"
            limits:
              memory: "1Gi"
              cpu: "2000m"
          env:
            - name: JAVA_OPTS
              value: "-Xmx512m -Xms256m -XX:+UseG1GC"
          volumeMounts:
            - name: config
              mountPath: /etc/fanout
            - name: data
              mountPath: /data
          livenessProbe:
            exec:
              command:
                - /bin/sh
                - -c
                - test -f /tmp/health || exit 1
            initialDelaySeconds: 30
            periodSeconds: 10
          readinessProbe:
            exec:
              command:
                - /bin/sh
                - -c
                - test -f /tmp/ready || exit 1
            initialDelaySeconds: 5
            periodSeconds: 5
      volumes:
        - name: config
          configMap:
            name: fanout-config
        - name: data
          persistentVolumeClaim:
            claimName: fanout-data-pvc

---
apiVersion: v1
kind: Service
metadata:
  name: fanout-engine-service
spec:
  selector:
    app: fanout-engine
  ports:
    - protocol: TCP
      port: 8090
      targetPort: 8090
  type: ClusterIP

---
apiVersion: policy/v1
kind: PodDisruptionBudget
metadata:
  name: fanout-engine-pdb
spec:
  minAvailable: 2
  selector:
    matchLabels:
      app: fanout-engine
```

### Deploy

```bash
# Create namespace
kubectl create namespace fanout

# Deploy
kubectl apply -f deployment.yaml -n fanout

# Monitor
kubectl logs -f deployment/fanout-engine -n fanout

# Scale
kubectl scale deployment fanout-engine --replicas=5 -n fanout

# Check status
kubectl get pods -n fanout
kubectl describe pod <pod-name> -n fanout
```

---

## Docker Deployment

### Dockerfile

```dockerfile
FROM openjdk:21-slim

WORKDIR /app

# Copy application
COPY target/high-throughput-fan-out-1.0.0-jar-with-dependencies.jar app.jar
COPY config.yaml config.yaml

# Create data directory
RUN mkdir -p /data/dlq

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=5s --retries=3 \
  CMD test -f /tmp/health || exit 1

# JVM options
ENV JAVA_OPTS="-Xmx512m -Xms256m -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

EXPOSE 8090

ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar app.jar config.yaml"]
```

### Build & Run

```bash
# Build
docker build -t fanout-engine:latest .

# Run
docker run -it \
  -v $(pwd)/data:/data \
  -v $(pwd)/config.yaml:/app/config.yaml \
  -e JAVA_OPTS="-Xmx2g -Xms1g" \
  fanout-engine:latest

# Docker Compose
docker-compose up -d
```

### Docker Compose Example

```yaml
version: "3.8"

services:
  fanout_engine:
    image: fanout-engine:latest
    container_name: fanout_engine
    environment:
      JAVA_OPTS: "-Xmx2g -Xms1g -XX:+UseG1GC"
    volumes:
      - ./data:/data
      - ./config.yaml:/app/config.yaml
      - ./logs:/app/logs
    ports:
      - "8090:8090"
    healthcheck:
      test: ["CMD", "test", "-f", "/tmp/health"]
      interval: 30s
      timeout: 10s
      retries: 3
    restart: unless-stopped

  # Optional: Kafka for message queue sink
  kafka:
    image: confluentinc/cp-kafka:7.0.0
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
    depends_on:
      - zookeeper

  zookeeper:
    image: confluentinc/cp-zookeeper:7.0.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
```

---

## JVM Tuning

### For Small Deployments (512MB Heap)

```bash
java -Xmx512m -Xms256m \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -XX:+ParallelRefProcEnabled \
     -jar app.jar
```

### For Large Deployments (2GB+ Heap)

```bash
java -Xmx4g -Xms2g \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -XX:G1HeapRegionSize=16m \
     -XX:G1NewCollectionPercentThreshold=35 \
     -XX:G1MaxNewCollectionTimeMillis=50 \
     -XX:+ParallelRefProcEnabled \
     -XX:+UnlockDiagnosticVMOptions \
     -XX:G1SummarizeRSetStatsPeriod=86400 \
     -jar app.jar
```

### GC Logging

```bash
java -Xmx512m \
     -Xlog:gc*:file=gc-%t.log:time,level,tags:filecount=5,filesize=100M \
     -jar app.jar
```

### Performance Monitoring

```bash
# Watch GC activity
jstat -gccause -h10 <pid> 1s

# Monitor threads
jcmd <pid> Thread.print

# Heap dump on OOM
java -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/data/heapdump.hprof -jar app.jar
```

---

## Monitoring & Observability

### Logs

By default, logs go to:

- **Console**: Real-time monitoring
- **File**: `logs/fanout.log` (rolling)

### Log Levels

```yaml
monitoring:
  log-level: DEBUG  # Trace each record
  log-level: INFO   # Major events only
  log-level: WARN   # Warnings + errors
  log-level: ERROR  # Errors only
```

### Example Log Output

```
2026-02-16 14:23:45 [main] INFO FanOutEngine - Starting High-Throughput Fan-Out Engine
2026-02-16 14:23:46 [main] INFO ConfigLoader - Configuration loaded successfully
2026-02-16 14:23:46 [main] INFO FanOutOrchestrator - Initialized sink: rest_api_sink
2026-02-16 14:23:47 [worker-1] DEBUG BaseSink - Record 001 sent to sink rest_api_sink
2026-02-16 14:23:50 [scheduler] INFO Metrics - === FANOUT ENGINE STATUS ===
2026-02-16 14:23:50 [scheduler] INFO Metrics - Total Records Processed: 125,432
```

### Prometheus Metrics Export (Future Enhancement)

```yaml
# Metrics exposed at /metrics endpoint
fanout_records_processed_total
fanout_records_successful_total
fanout_records_failed_total
fanout_sink_record_count{sink="rest_api"}
fanout_processing_duration_seconds
```

---

## Troubleshooting

### Issue: Low Throughput

**Debug Steps:**

```bash
# 1. Check JVM threads
jcmd <pid> Thread.print | grep -i fanout

# 2. Check GC activity
jstat -gc -h5 <pid> 1000

# 3. Monitor sink latency
# Look for "sink X latency > 100ms" in logs

# 4. Check network connectivity
curl -v http://sink-endpoint/health
```

**Solutions:**

- Increase `-Xmx` heap
- Increase `thread-pool-size` in config
- Increase per-sink `rate-limit`
- Check sink service health

### Issue: OutOfMemory Error

**Immediate Fix:**

```bash
# Increase heap size
java -Xmx2g -jar app.jar

# Or reduce input queue size
# In config.yaml: engine.queue-size: 10000
```

**Root Cause Analysis:**

```bash
# Enable heap dump
java -XX:+HeapDumpOnOutOfMemoryError -Xmx512m -jar app.jar

# Analyze heap (use jhat or Eclipse MAT)
jhat heapdump.hprof
```

### Issue: High Failure Rate

**Check:**

```bash
# 1. Sink connectivity
nc -zv kafka-broker 9092
curl -I http://api-endpoint/health

# 2. Review DLQ
tail -f data/dlq/failed_records.jsonl
jq '.error_message' data/dlq/failed_records.jsonl | sort | uniq -c

# 3. Increase timeout and retries
# In config.yaml:
#   timeout-ms: 10000
#   max-retries: 5
```

### Issue: DLQ Growing Too Fast

**Analyze:**

```bash
# Count failures by sink
jq '.sink_name' data/dlq/failed_records.jsonl | sort | uniq -c

# Count unique error messages
jq '.error_message' data/dlq/failed_records.jsonl | sort | uniq -c

# Check recent errors
tail -100 data/dlq/failed_records.jsonl | jq '.error_message'
```

**Solutions:**

- Increase sink `rate-limit` slowly (don't overwhelm service)
- Scale sink service horizontally
- Increase `timeout-ms` for slow services
- Reduce `batch-size` in source config

---

## Capacity Planning

### Sizing Guide

#### Small Workload (< 1M records/day)

```
Instance: 2 cores, 1GB RAM
Config:
  thread-pool-size: 4
  queue-size: 10000
Performance: ~10-50K records/sec
```

#### Medium Workload (1M-100M records/day)

```
Instance: 8 cores, 4GB RAM
Config:
  thread-pool-size: 16
  queue-size: 50000
Performance: ~100-500K records/sec
```

#### Large Workload (> 100M records/day)

```
Instance: 32 cores, 16GB RAM
Config:
  thread-pool-size: 64
  queue-size: 200000
Performance: ~1-5M records/sec
```

### Disk Requirements

```
Source file: Varies by format
  CSV: ~1-5 GB per 100M records
  JSONL: ~2-10 GB per 100M records

DLQ Storage: 1-5% of records processed
  If 0.1% fail: 100M records → 100K records in DLQ
  Space needed: ~100-500 MB

Logs: ~100-500 MB per day (depends on log level)
```

### Network Bandwidth

```
Ingress: Source file read speed
  Local: Limited by disk I/O
  Remote: 1-10 Gbps

Egress: Sink network traffic
  REST API: 100-500 Mbps (100K r/s × 1-5KB payload)
  gRPC: 50-300 Mbps (compressed)
  Message Queue: Similar to REST
  DB: Varies (typically lower)

Plan: Ensure 10x capacity buffer
```

### Cost Estimation (AWS Example)

```
Small (10K r/s for 1 hour):
  EC2: t3.medium (2 core) × 1 = $0.04
  Data: 36M records = ~300 MB = $0.01
  Total: ~$0.05

Medium (100K r/s for 8 hours):
  EC2: c5.2xlarge (8 core) × 8 = $2.56
  Data: 2.88B records = ~30 GB = $0.30
  Total: ~$2.86

Large (1M r/s for 24 hours):
  EC2: c5.9xlarge (36 core) × 24 = $51.84
  Data: 86.4B records = ~1 TB = $9.30
  Total: ~$61.14
```

---

## Maintenance

### Daily Checks

```bash
# Monitor DLQ size
ls -lh data/dlq/

# Check for errors in logs
grep ERROR logs/fanout.log | tail -20

# Monitor system resources
top -c | grep java
```

### Weekly Maintenance

```bash
# Rotate old logs
gzip logs/fanout-*.log.*

# Analyze DLQ for patterns
jq -s 'group_by(.error_message) | map({error: .[0].error_message, count: length})' \
  data/dlq/failed_records.jsonl | sort -k3 -r

# Backup DLQ
cp data/dlq/failed_records.jsonl backups/dlq-$(date +%Y%m%d).jsonl
```

### Monthly Tasks

```bash
# Review and archive logs
tar -czf archives/logs-$(date +%Y%m).tar.gz logs/*.log

# Replay DLQ records if issues resolved
# (Implementation varies by sink type)

# Review metrics for performance trends
# Compare throughput, latency, error rates
```

---

## Conclusion

This deployment guide covers production-ready setups across multiple environments. Choose the deployment model that best fits your infrastructure and scale accordingly.
