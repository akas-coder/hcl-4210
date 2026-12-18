# Splitify Docker Terminal Deployment

## 1. Prerequisites
- Docker Desktop (or Docker Engine + `docker compose`) running.
- Run all commands below from `splitify_microservices/`:

```powershell
cd splitify_microservices
```

## 2. Optional Environment Configuration
Copy `.env.example` to `.env` if you want to customize ports, MySQL password, JWT secret, or the shareable `FRONTEND_URL` (for example `http://192.168.1.50:3000` so invite links open on another laptop):

```powershell
Copy-Item .env.example .env
```

## 3. Build & Start Everything
```powershell
docker compose up -d --build
```

## 4. Check Status & Logs
```powershell
docker compose ps
docker compose logs -f
```

To tail a single service (for example `notification-service`):
```powershell
docker compose logs -f notification-service
```

## 5. URLs
- **Frontend**: `http://localhost:3000` (or `http://<your-lan-ip>:3000`)
- **API Gateway**: `http://localhost:8080`
- **Eureka Dashboard**: `http://localhost:8761`

## 6. Stop / Rebuild
```powershell
# Stop containers (keeps MySQL data volume)
docker compose down

# Rebuild a single service after code changes
docker compose up -d --build group-service
```
