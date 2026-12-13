# Batch Service (Universal Batch Orchestrator)

> **Enterprise-grade, distributed batch orchestration microservice for MaithilArt E-Commerce platform.**  
> Supports **Multi-DB & Multi-Schema dynamic routing**, **QUERY_JOB with Intelligent Query Compilation & Non-Mutating Verification**, **BEAN_JOB**, **Dynamic Cron Scheduling**, and **Decoupled Inter-Service Invocation**.

---

## 🌟 Key Highlights

### 1. Advanced Query Creation & Verification Engine (`QUERY_JOB`)
* **Standard Positional Placeholders (`?1`, `?2`, `?3`...)**:
  Admins/users submit raw queries using standard positional parameters (`?1`, `?2`, etc.) accompanied by an array of values (`["CANCELLED", "PENDING", 500, "{{yesterday}}"]`).
* **Intelligent Query Compilation (`QueryCreatorEngine`)**:
  - Automatically parses `?1`, `?2`...
  - Safely escapes strings, handles numeric/boolean literals, and evaluates runtime macros (`{{today}}`, `{{yesterday}}`, `{{now}}`).
* **Non-Mutating Dry-Run Verification Before DB Commit**:
  - **Strategy A (Database EXPLAIN)**: In PostgreSQL/MySQL, executes `EXPLAIN <processedQuery>` against the target schema/database. This verifies syntax, table existence, column matching, and data types **without modifying or mutating a single row of data**.
  - **Strategy B (Rollback Dry-Run)**: As a universal fallback, opens a temporary non-committing transaction (`autoCommit = false`), executes the statement, and immediately rolls back (`conn.rollback()`).
* **Complete Audit Trail & Data Transparency**:
  Every query job explicitly retains:
  1. `raw_query_sql` — Original query with `?1`, `?2` written by user.
  2. `query_parameters_input` — Input values array sent by user.
  3. `processed_query_sql` — Final compiled SQL executed by the batch runner.
  4. `is_verified` — Boolean flag indicating whether it passed dry-run verification.
  5. `verification_details` — Database execution plan or validation message.

---

### 2. Multi-DB & Multi-Schema Architecture Without Flaws
* **Mode 1 (`SAME_DB_DIFFERENT_SCHEMA` - Current Microservices Setup)**:
  Uses the primary database connection pool, but dynamically executes:
  ```sql
  SET search_path TO order_schema, public;
  ```
  Seamlessly targets `order_schema`, `product_schema`, `inventory_schema` without cross-schema contamination.
* **Mode 2 (`EXTERNAL_DB` - Future Multi-DB Expansion)**:
  Connects to external physical databases (PostgreSQL, MySQL, etc.) registered in `batch_datasource_registry` with thread-safe cached `HikariDataSource` connection pools and AES-256 encrypted passwords.
* **Mode 3 (`PRIMARY_DB`)**:
  Targets the dedicated `batch_schema`.

---

### 3. Decoupled Inter-Service Bean Invocation (`BEAN_JOB`)
* **Remote HTTP Mode (Zero-Dependency Microservices)**:
  Target microservices (`product-service`, `order-service`) require no batch dependencies. `batch-service` dispatches a REST/Webhook payload (`POST /api/v1/product/batch-sync`) with timeouts, retries, and MDC execution tracking.
* **Internal Mode**:
  Executes local Spring beans via reflection and runtime parameter injection.

---

### 4. Dynamic On-the-Fly Cron Scheduling
* No hardcoded `@Scheduled` annotations.
* Dynamically scheduled using Spring's `ThreadPoolTaskScheduler` and `CronTrigger`.
* Can be created, updated, paused, and resumed at any time via the Admin UI.

---

## 📡 REST API Examples (Frontend Integration)

### 1. Preview & Verify Query (Before Saving)
Frontend users can test their query and parameters by clicking a **"Verify Query"** button:
```http
POST /api/v1/jobs/query/verify
Content-Type: application/json

{
  "rawQuerySql": "UPDATE orders SET order_status = ?1 WHERE order_status = ?2 AND amount > ?3 AND created_at < ?4",
  "positionalParameters": ["CANCELLED", "PENDING", 500, "{{yesterday}}"],
  "datasourceMode": "SAME_DB_DIFFERENT_SCHEMA",
  "targetSchema": "order_schema"
}
```

#### Response:
```json
{
  "success": true,
  "message": "Query verified successfully! Syntax, table, and columns are valid on schema: order_schema",
  "data": {
    "valid": true,
    "rawQuerySql": "UPDATE orders SET order_status = ?1 WHERE order_status = ?2 AND amount > ?3 AND created_at < ?4",
    "processedQuerySql": "UPDATE orders SET order_status = 'CANCELLED' WHERE order_status = 'PENDING' AND amount > 500 AND created_at < '2026-11-20'",
    "executionPlan": "Update on orders  (cost=0.00..18.25 rows=12 width=74)...",
    "targetSchema": "order_schema",
    "verificationDurationMs": 14
  }
}
```

---

### 2. Create a `QUERY_JOB` with Positional Parameters
```http
POST /api/v1/jobs
Content-Type: application/json

{
  "jobCode": "CANCEL_EXPIRED_ORDERS",
  "jobName": "Cancel Unpaid Expired Orders",
  "jobType": "QUERY_JOB",
  "datasourceMode": "SAME_DB_DIFFERENT_SCHEMA",
  "targetSchema": "order_schema",
  "rawQuerySql": "UPDATE orders SET order_status = ?1 WHERE order_status = ?2 AND created_at < ?3",
  "positionalParameters": ["CANCELLED", "PENDING", "{{yesterday}}"],
  "verifyBeforeSave": true,
  "strictVerification": false,
  "chunkSize": 500,
  "description": "Cancels pending orders older than 24 hours in order_schema"
}
```

#### Response:
Both raw query, inputs, and processed query are persisted:
```json
{
  "success": true,
  "data": {
    "id": 1,
    "jobCode": "CANCEL_EXPIRED_ORDERS",
    "jobName": "Cancel Unpaid Expired Orders",
    "jobType": "QUERY_JOB",
    "datasourceMode": "SAME_DB_DIFFERENT_SCHEMA",
    "targetSchema": "order_schema",
    "rawQuerySql": "UPDATE orders SET order_status = ?1 WHERE order_status = ?2 AND created_at < ?3",
    "queryParametersInput": "[\"CANCELLED\",\"PENDING\",\"{{yesterday}}\"]",
    "processedQuerySql": "UPDATE orders SET order_status = 'CANCELLED' WHERE order_status = 'PENDING' AND created_at < '2026-11-20'",
    "isVerified": true,
    "verificationDetails": "Query verified successfully! Syntax, table, and columns are valid on schema: order_schema",
    "chunkSize": 500,
    "status": "ACTIVE"
  }
}
```

---

### 3. Create a `BEAN_JOB` (Remote Microservice Mode)
```http
POST /api/v1/jobs
Content-Type: application/json

{
  "jobCode": "SYNC_INVENTORY_STOCK",
  "jobName": "Sync Inventory with Warehouses",
  "jobType": "BEAN_JOB",
  "executionMode": "REMOTE_HTTP",
  "targetEndpoint": "http://localhost:8082/api/v1/inventory/batch-sync",
  "httpMethod": "POST",
  "defaultParameters": {
    "warehouseId": "WH-PATNA-01",
    "syncDate": "{{today}}"
  }
}
```

---

### 4. Configure Dynamic Cron Schedule
```http
POST /api/v1/schedules/job/1
Content-Type: application/json

{
  "cronExpression": "0 0 2 * * ?",
  "timeZone": "Asia/Kolkata",
  "isEnabled": true
}
```

---

### 5. Trigger "Run Now" with Runtime Overrides
```http
POST /api/v1/executions/trigger/1
Content-Type: application/json

{
  "triggeredBy": "ADMIN_DASHBOARD"
}
```

---

## 🚀 How to Run
```powershell
cd "e:\Spring App\ECommerce Microservice Folder\batch-service"
.\mvnw.cmd spring-boot:run
```
Swagger UI will be live at:  
👉 **`http://localhost:8085/swagger-ui.html`**
