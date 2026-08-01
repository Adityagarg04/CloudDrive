# ☁️ CloudDrive — Secure Cloud File Storage Platform

A production-ready, full-stack cloud storage platform inspired by Google Drive.
Built as a learning project for MCA Cloud Computing specialisation.

[![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square&logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.4-green?style=flat-square&logo=springboot)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-blue?style=flat-square&logo=react)](https://react.dev/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?style=flat-square&logo=mysql)](https://www.mysql.com/)
[![AWS](https://img.shields.io/badge/AWS-S3%20%7C%20EC2%20%7C%20RDS-orange?style=flat-square&logo=amazonaws)](https://aws.amazon.com/)
[![Docker](https://img.shields.io/badge/Docker-Ready-blue?style=flat-square&logo=docker)](https://www.docker.com/)

---

## 🏗️ Tech Stack

| Layer | Technology |
|-------|-----------|
| **Frontend** | React 18, Vite 5, Tailwind CSS 3, React Router 6, Axios |
| **Backend** | Java 21, Spring Boot 3.3, Spring Security 6, Spring Data JPA |
| **Auth** | JWT (JSON Web Tokens) — stateless, Bearer token scheme |
| **Database** | MySQL 8.0 (local via Docker, production on AWS RDS) |
| **File Storage** | AWS S3 (pre-signed URLs for direct browser upload) |
| **Hosting** | AWS EC2 (backend), AWS RDS (database) |
| **API Docs** | Swagger UI / OpenAPI 3.0 |
| **DevOps** | Docker, Docker Compose, GitHub Actions (CI/CD) |

---

## ✨ Features

| Feature | Status |
|---------|--------|
| User registration & login (JWT auth) | Phase 4 |
| Upload, download, delete files | Phase 4 |
| Folder creation and navigation | Phase 4 |
| File search and filtering | Phase 4 |
| Shareable file links (time-limited) | Phase 4 |
| Soft delete / Trash & Restore | Phase 4 |
| Storage usage display | Phase 4 |
| Starred / Favorite files | Phase 4 |
| Full React dashboard UI | Phase 5 |
| AWS S3 integration | Phase 6 |
| Docker + CI/CD pipeline | Phase 7 |
| Automated tests (JUnit 5) | Phase 8 |
| Production deployment on EC2 | Phase 9 |

---

## 📁 Project Structure

```
CloudDrive/
├── backend/                       Spring Boot REST API
│   ├── src/main/java/com/clouddrive/
│   │   ├── config/                Security, CORS, Swagger, AWS config
│   │   ├── controller/            REST endpoint classes
│   │   ├── service/               Business logic classes
│   │   ├── repository/            Spring Data JPA interfaces
│   │   ├── entity/                JPA entity classes (DB tables)
│   │   ├── dto/                   Request and Response objects
│   │   ├── exception/             Custom exceptions + global handler
│   │   ├── security/              JWT filter and Spring Security
│   │   └── util/                  Helper utility classes
│   ├── src/main/resources/
│   │   ├── application.properties         Base config
│   │   └── application-dev.properties     Dev overrides
│   ├── src/test/
│   │   └── resources/application-test.properties  H2 test config
│   ├── .env.example               Required environment variables template
│   └── pom.xml                    Maven build file
│
├── frontend/                      React Vite SPA
│   ├── src/
│   │   ├── api/                   Axios instance and API call functions
│   │   ├── components/            Reusable UI components
│   │   ├── pages/                 Route-level page components
│   │   ├── context/               React Context (auth state)
│   │   ├── hooks/                 Custom React hooks
│   │   └── utils/                 Helper functions
│   ├── .env.example               Frontend environment variables template
│   └── package.json
│
├── .github/workflows/             GitHub Actions CI/CD (Phase 7)
├── docker-compose.yml             Local MySQL container
├── .gitignore
└── README.md
```

---

## 🚀 Local Development Setup

### Prerequisites

| Tool | Version | Download |
|------|---------|----------|
| Java (JDK) | 21 | [Adoptium](https://adoptium.net/) |
| Maven | 3.9+ | [maven.apache.org](https://maven.apache.org/) |
| Node.js | 18+ | [nodejs.org](https://nodejs.org/) |
| Docker Desktop | Latest | [docker.com](https://www.docker.com/) |

### Step 1 — Clone the repository

```bash
git clone https://github.com/your-username/CloudDrive.git
cd CloudDrive
```

### Step 2 — Start MySQL (Docker)

```bash
docker-compose up -d
```

MySQL runs at `localhost:3306`, database: `clouddrive_db`.

### Step 3 — Configure and start the backend

```bash
cd backend
copy .env.example .env
# Edit .env — fill in DB_USERNAME, DB_PASSWORD, and JWT_SECRET
```

Then build and run:

```bash
# Build the executable JAR (run once, or after any code change)
mvn clean package -DskipTests

# Load .env variables and start the server
# PowerShell:
Get-Content .env | Where-Object { $_ -notmatch '\s*#' -and $_ -match '=' } | `
  ForEach-Object { $p = $_ -split '=',2; [System.Environment]::SetEnvironmentVariable($p[0].Trim(),$p[1].Trim(),'Process') }
java -jar target\clouddrive-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

> **Why `java -jar` instead of `mvn spring-boot:run`?**
> The Spring Boot Maven Plugin's restart classloader constructs absolute paths
> to find compiled classes. On Windows, special characters in the project folder
> name (such as an em dash) can cause these paths to resolve incorrectly.
> Running the self-contained JAR directly avoids this entirely and also mirrors
> exactly how the application runs in production on EC2.

| Endpoint | URL |
|----------|-----|
| REST API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/api/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/api/api-docs |

### Step 5 — Configure frontend environment

```bash
cd frontend
cp .env.example .env.local
# VITE_API_BASE_URL=http://localhost:8080/api (already set)
```

### Step 6 — Start the frontend

```bash
# From the frontend/ directory
npm install
npm run dev
```

Frontend runs at: http://localhost:5173

---

## 🧪 Running Tests

```bash
# From the backend/ directory
mvn test
```

Tests use an H2 in-memory database. No MySQL or AWS needed.

---

## 📖 API Documentation

Swagger UI is available when the backend is running:
- **Local**: http://localhost:8080/api/swagger-ui.html

All endpoints are documented with request/response schemas and require
a `Bearer <token>` in the Authorization header (except `/auth/*`).

---

## 🗓️ Development Roadmap

| Phase | Title | Status |
|-------|-------|--------|
| 1 | Requirement Analysis & Planning | ✅ Complete |
| 2 | Project Setup | ✅ Complete |
| 3 | Database Design | ⬜ Up Next |
| 4 | Backend Development | ⬜ Pending |
| 5 | Frontend Development | ⬜ Pending |
| 6 | AWS Integration | ⬜ Pending |
| 7 | Docker & GitHub Actions | ⬜ Pending |
| 8 | Testing | ⬜ Pending |
| 9 | Production Deployment | ⬜ Pending |

---

## 🔐 Security Practices

- Passwords hashed with BCrypt (never stored in plain text)
- JWTs signed with HMAC-SHA256 (minimum 256-bit secret key)
- All secrets stored in environment variables — never in source code
- File type validation on upload (both MIME type and extension)
- Upload size limit: 100 MB per file
- CORS locked to specific allowed origins
- Global exception handler — no stack traces exposed in API responses
- In production on EC2: IAM Roles used instead of access key credentials

---

## 👤 Author

**[Your Name]** — MCA Student, Cloud Computing Specialisation

---

## 📄 License

This project is for educational purposes.
