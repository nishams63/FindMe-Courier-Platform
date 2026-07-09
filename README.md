# Find Me - Courier, COD & Settlement Management System

A production-ready SaaS platform for courier companies to manage parcel booking, tracking, COD/TOPAY management, settlement reconciliation, and financial accounting.

## Quick Start

### Prerequisites
- Java 21
- Node.js 20+
- Docker & Docker Compose
- PostgreSQL 16 (or use Docker)

### Development Setup

**Option 1: Docker (Recommended)**
```bash
docker-compose up -d
```
- Frontend: http://localhost:3000
- Backend API: http://localhost:8080/api
- Swagger UI: http://localhost:8080/api/swagger-ui.html

**Option 2: Manual**

1. Start PostgreSQL and Redis:
```bash
docker-compose up -d postgres redis
```

2. Start Backend:
```bash
cd findme-backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

3. Start Frontend:
```bash
cd findme-frontend
npm install
npm run dev
```

### Default Login
- **Email:** admin@findme.com
- **Password:** Admin@123

## Architecture

```
┌──────────────┐     ┌──────────────┐     ┌──────────────┐
│   Next.js    │     │   Flutter    │     │   Public     │
│   Frontend   │     │  Mobile App  │     │   Tracking   │
└──────┬───────┘     └──────┬───────┘     └──────┬───────┘
       │                    │                    │
       └────────────┬───────┴────────────────────┘
                    │
              ┌─────▼─────┐
              │   Nginx    │
              │  (Reverse  │
              │   Proxy)   │
              └─────┬──────┘
                    │
            ┌───────▼────────┐
            │  Spring Boot   │
            │  REST API      │
            │  (Java 21)     │
            └───┬────────┬───┘
                │        │
         ┌──────▼──┐  ┌──▼──────┐
         │PostgreSQL│  │  Redis  │
         │  (Data)  │  │ (Cache) │
         └─────────┘  └─────────┘
```

## API Documentation

Once running, visit: http://localhost:8080/api/swagger-ui.html

## Modules

| Module | Description |
|--------|-------------|
| Auth | JWT login, refresh, RBAC |
| Branch | Branch CRUD |
| Hub | Hub management |
| Seller | Seller registration |
| Parcel | Booking, tracking, status |
| COD | Cash on delivery tracking |
| TOPAY | To-pay charge tracking |
| Settlement | Money flow reconciliation |
| Ledger | Branch accounting |
| Reports | Date-filtered analytics |
| Audit | Immutable action logs |

## Tech Stack

- **Backend:** Java 21, Spring Boot 3, Spring Security, JWT, Hibernate, PostgreSQL, Redis, Flyway
- **Frontend:** Next.js 14, React, TypeScript, Tailwind CSS, Shadcn UI, Recharts
- **Mobile:** Flutter (Android & iOS)
- **Infra:** Docker, Nginx, AWS, GitHub Actions
