# Architecture

The platform is organized around bounded contexts rather than a single shared deployment unit.

## Service topology

- **Public edge:** `api-gateway-service`
- **Identity:** `auth-service`, `user-profile-service`
- **Shopping journey:** `product-service`, `cart-service`, `buy-service`
- **Commerce execution:** `order-mgmt-service`, `payment-service`, `inventory-mgmt-service`
- **Outbound engagement:** `notification-service`

## Deployment model

- All services run as isolated ECS Fargate tasks.
- The gateway service is internet-facing through an Application Load Balancer.
- Internal services are registered in Cloud Map for east-west traffic.
- Images are expected in ECR repositories prefixed with `ecommerce-platform/`.

## Extension points

- Add persistent stores per service boundary.
- Replace the lightweight gateway route catalog with a reverse-proxy or API gateway implementation.
- Introduce asynchronous flows with EventBridge or SNS/SQS for notifications and post-order processing.
