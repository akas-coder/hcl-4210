# Deploying Splitify Microservices on AWS

This guide covers building the Docker images, pushing them to Amazon ECR, and deploying on AWS (either **EC2 + Docker Compose** for quick setup or **ECS Fargate + RDS MySQL + ALB** for production).

---

## 1. Local Docker Verification

Build and start the entire stack locally:

```bash
docker compose up --build -d
```

- Frontend: http://localhost:3000
- API Gateway: http://localhost:8080
- Eureka Dashboard: http://localhost:8761

---

## 2. Push Docker Images to Amazon ECR

1. Set your AWS account ID and region:
   ```bash
   export AWS_REGION=ap-south-1
   export AWS_ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
   export ECR_URI=${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com
   ```

2. Authenticate Docker to ECR:
   ```bash
   aws ecr get-login-password --region $AWS_REGION | docker login --username AWS --password-stdin $ECR_URI
   ```

3. Create ECR repositories:
   ```bash
   for repo in service-registry api-gateway user-service group-service expense-service settlement-service balance-service frontend; do
     aws ecr create-repository --repository-name splitify/$repo --region $AWS_REGION || true
   done
   ```

4. Build, tag, and push all images:
   ```bash
   docker compose build

   for svc in service-registry api-gateway user-service group-service expense-service settlement-service balance-service frontend; do
     docker tag splitify/$svc:latest $ECR_URI/splitify/$svc:latest
     docker push $ECR_URI/splitify/$svc:latest
   done
   ```

---

## 3. Option A: Deploy on AWS EC2 (Fastest)

1. Launch an EC2 instance (Ubuntu 24.04 / Amazon Linux 2023, `t3.medium` or `t3.large` recommended for 7 Spring Boot services + MySQL).
2. Open Security Group inbound ports:
   - `22` (SSH from your IP)
   - `80` / `3000` (Frontend HTTP)
   - `8080` (API Gateway, optional if using frontend nginx proxy)
3. Install Docker & Docker Compose on EC2, copy `docker-compose.yml` (or pull ECR images), create `.env` with a strong `MYSQL_ROOT_PASSWORD`, and run:
   ```bash
   docker compose up -d
   ```

---

## 4. Option B: Deploy on AWS ECS Fargate + RDS MySQL (Production)

1. **Amazon RDS (MySQL 8.0)**:
   - Create an RDS MySQL 8.0 instance in your VPC private subnets.
   - Note the RDS endpoint (`<rds-endpoint>:3306`), username, and password.
   - Each service uses `?createDatabaseIfNotExist=true` in `SPRING_DATASOURCE_URL`, so schemas (`splitify_user`, `splitify_group`, `splitify_expense`, `splitify_settlement`) are created automatically.

2. **AWS Cloud Map (Service Discovery) / ECS Services**:
   - Create an ECS Fargate Cluster (`splitify-cluster`) with Cloud Map namespace `splitify.local`.
   - Deploy `service-registry` first (port `8761`) registered in Cloud Map as `service-registry.splitify.local`.
   - Pass `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://service-registry.splitify.local:8761/eureka/` to all backend services and `api-gateway`.
   - Pass `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` (via AWS Secrets Manager) to `user-service`, `group-service`, `expense-service`, and `settlement-service`.

3. **Application Load Balancer (ALB)**:
   - Route `/api/*` -> `api-gateway` target group (port `8080`).
   - Route `/*` -> `splitify-frontend` target group (port `80`), **or** host `splitify-frontend/dist` on S3 + CloudFront by building with:
     ```bash
     docker build --build-arg VITE_API_BASE_URL=https://api.yourdomain.com/api -t splitify/frontend ./splitify-frontend
     ```
