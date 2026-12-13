# Shop Backend Mono-Repo

Spring Boot 3 / Java 21 microservices mono-repo for the Retail POS & Inventory Management System.

## Services
| Service | Default Port | Purpose |
| :--- | :--- | :--- |
| `api-gateway` | `8000` | Edge Spring Cloud Gateway, JWT verification & routing |
| `auth-microservice` | `8001` | User accounts, JWT login, registration |
| `product-microservice` | `8002` | Catalog, SKUs, stock inventory & movements |
| `user-microservice` | `8003` | Customer profiles, addresses & staff roles |
| `billing-microservice` | `8004` | POS cart, orders, invoices, returns & today sales |
| `batch-service` | `8085` | Scheduled batch jobs & datasource management |

## Quick Start
1. Copy `.env.example` to `.env` and set your database/secret values.
2. Start all services in dependency waves:
   ```powershell
   .\scripts\start-all.ps1
   ```
3. Stop all services in reverse wave order:
   ```powershell
   .\scripts\stop-all.ps1
   ```

## CI/CD
GitHub Actions workflow at `.github/workflows/backend-ci.yml` compiles and runs unit tests across all 6 microservices on every push/PR.
