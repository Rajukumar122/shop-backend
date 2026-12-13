# Batch Dashboard (Frontend UI)

> Modern, responsive Web UI to manage, preview, schedule, and monitor all **Batch Service** jobs.

---

## 🚀 Two Easy Ways to Access the UI

### Option 1: Directly through Spring Boot (Zero Setup)
When you run the Spring Boot `batch-service`:
```powershell
cd "e:\Spring App\ECommerce Microservice Folder\batch-service"
.\mvnw.cmd spring-boot:run
```
Simply open your browser:  
👉 **`http://localhost:8085/`**  
*(Spring Boot automatically serves `batch-service/src/main/resources/static/index.html` at the root path)*

---

### Option 2: Standalone HTML (Live Server / Browser)
You can also open this standalone `batch-dashboard/index.html` file directly:
* Double-click `index.html` or open it with VS Code Live Server (`http://localhost:5500/`).
* It is configured to automatically communicate with the backend at `http://localhost:8085`.

---

## 🌟 Key Features in this Dashboard

1. **Query Job Creator with Live Dry-Run Preview**:
   * Type raw queries with standard positional parameters: `?1`, `?2`, `?3`...
   * Bind input values with one click (`{{today}}`, `{{yesterday}}`, `{{now}}`).
   * Select target schema (e.g. `order_schema`, `product_schema`) or external database.
   * Click **"Verify & Preview Query"** $\rightarrow$ compiles the SQL and runs non-committing `EXPLAIN` against the DB, returning real-time validity and the execution plan!
   * Click **"Save Query Job"** $\rightarrow$ stores raw query, inputs array, and compiled SQL.

2. **Bean Job Creator**:
   * Create remote webhook jobs pointing to any microservice endpoint (e.g. `http://localhost:8081/api/v1/product/sync-inventory`).
   * Or configure in-process Spring beans via reflection.

3. **Jobs Explorer**:
   * Instant search and type filter (`QUERY_JOB`, `BEAN_JOB`).
   * One-click **"Run Now"** (trigger execution immediately).
   * Status indicators and verification badges.

4. **Dynamic Cron Scheduler Modal**:
   * Configure cron expressions on-the-fly (`Every 5m`, `Every 1hr`, `Daily 2 AM`).
   * Instant Pause / Resume.

5. **Execution History & Live Step Metrics**:
   * Inspect any past or current execution run.
   * Detailed breakdown: Reads, Writes, Filters, Skips, and error stack trace inspection.

6. **External Multi-DB Registry**:
   * Register external PostgreSQL / MySQL databases.
   * Built-in **"Test Connection"** button with instant status feedback.
