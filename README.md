# E-commerce Microservices Platform

An opinionated e-commerce monorepo with **10 Spring Boot 4.0.3 microservices on Java 25** and an **AWS CDK deployment stack** for **ECS Fargate**.

## Services

| Service | Responsibility | Default Host Port |
| --- | --- | ---: |
| auth-service | Registration, login, token issuance | 8081 |
| product-service | Product catalog and search | 8082 |
| buy-service | Checkout orchestration | 8083 |
| payment-service | Payment authorization and capture | 8084 |
| order-mgmt-service | Order lifecycle management | 8085 |
| inventory-mgmt-service | Inventory lookup, reservation, adjustments | 8086 |
| cart-service | Customer cart APIs | 8087 |
| user-profile-service | User profile management | 8088 |
| notification-service | Outbound notifications | 8089 |
| api-gateway-service | Ingress route catalog | 8090 |

## Repository layout

```text
services/         Spring Boot services
infra/cdk/        AWS CDK application for ECS Fargate
docs/             Architecture notes
```

## Local build

1. Install Java 25 or point `JAVA_HOME` to a Java 25 runtime.
2. From the repository root run `.\gradlew.bat clean test`.
3. Build an individual service with `.\gradlew.bat :auth-service:bootJar`.

## Local containers

`docker-compose.yml` builds each service from the monorepo root and runs all ten services locally:

```powershell
docker compose up --build
```

To build a single image, point Docker at the root context and the service-specific Dockerfile:

```powershell
docker build -f .\services\auth-service\Dockerfile -t ecommerce-platform/auth-service:local .
```

## AWS deployment with CDK

The CDK app provisions:

- A VPC spanning two Availability Zones
- An ECS cluster with Cloud Map service discovery
- One Fargate service per microservice
- A shared application load balancer for the public gateway
- Dedicated task definitions, log groups, and container images

Typical workflow:

```powershell
.\gradlew.bat :infra-cdk:build
cd .\infra\cdk
cdk synth
cdk deploy
```

Set the following context or environment variables before deployment:

- `awsAccount`
- `awsRegion`
- `containerImageTag` (defaults to `latest`)
- `containerRepositoryPrefix` (defaults to `ecommerce-platform`)

## Architecture notes

- The services are intentionally lightweight and focused on bounded contexts.
- APIs are implemented with in-memory logic so the platform is easy to extend toward real persistence.
- The `buy-service` models orchestration across product, inventory, payment, and order capabilities.
