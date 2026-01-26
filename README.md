# How to run
 # Prequisite - Should have docker desktop Installed
 1 - Run "docker compose up --build -d " to create Containers and check if it's healthy.
 2 - RUN "docker compose up" to start the application. 

# Membership Program Service

A production‑ready **Membership & Subscription Management Service** built with **Spring Boot + PostgreSQL**, supporting **idempotent operations**, **plan lifecycle management**, **order & transaction tracking**, and **tier upgrades based on spending**.


---

## ✨ Features

* User membership lifecycle

  * Subscribe
  * Upgrade
  * Downgrade
  * Cancel
* Idempotent APIs (safe retries)
* Order & order‑transaction separation
* Tier auto‑upgrade based on total spend
* PostgreSQL persistence using JPA/Hibernate
* Clean REST APIs with validation
* Handled Concurrency at the database level by ensuring data consistency and managing isolation between concurrent transactions. 
* Designed for extensibility (cron jobs, alarms, analytics)

---

## 🧱 Tech Stack

* **Java 17+**
* **Spring Boot 3 / Spring 7**
* **Spring Data JPA**
* **PostgreSQL**
* **Hibernate**
* **Lombok**
* **Maven**
* **Redis**

---

## 📦 Domain Model (High Level)

* **UserMembership** – current active plan & tier
* **Plan / PlanTier** – pricing & hierarchy
* **Product** – purchasable plans
* **Order** – purchase intent
* **OrderTransaction** – money movement (BUY / REFUND)
* **MembershipTransaction** – membership state changes

---

## 🔐 Idempotency Design

All **write operations** require an `Idempotency-Key` header.

* Prevents duplicate orders on retries
* Enforced using **unique DB constraints**
* Same request + same key → same result

```
Header: Idempotency-Key: <UUID>
```

---

## 🚀 API Endpoints

### Membership APIs

| Method | Endpoint                  | Description              |
| ------ | ------------------------- | ------------------------ |
| POST   | /api/membership/subscribe | Subscribe to a plan      |
| POST   | /api/membership/upgrade   | Upgrade membership       |
| POST   | /api/membership/downgrade | Downgrade membership     |
| POST   | /api/membership/cancel    | Cancel membership        |
| GET    | /api/membership/info      | Get user membership info |

---

### Orders APIs , Users API

| Method | Endpoint                  | Description            |
| ------ | --------------------------| ---------------------- |
| POST   | /api/orders/create        | Create an order        |
| GET    | /api/orders/get           | Fetch orders by userId |
| GET    | /api/v1/order-transactions| Get Orders trx By userID |
| GET    | /api/v1//get-users-by-id  | Get Users              |
| GET    | /api/v1/get-users-by-id   | Get Users By id        |
| GET    | /api/v1/get-users-by-email| Get User By Email      |
| POST   | /api/v1/create-users      | Create Users           |

---

## 📄 Sample Requests

### Subscribe

```bash
curl -X POST "http://localhost:8080/api/membership/subscribe" \                                                                                                         ─╯
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: 8c3c8c7e-1a0e-4f5c-b3a1-111111111111" \
  -d '{
    "userId": "11111111-1111-1111-1111-111111111111",
    "planId": 1,
    "planTier": "BASIC",
    "planType": "MONTHLY"
  }'
Response :- 
{"expiryDate":"2026-02-25","id":"e7547c12-40f8-42ac-ac1e-aead2c9ef89a","lastActive":"2026-01-26T12:45:54.804244755","memberStatus":"NEW_SUBSCRIBER","memberTier":"SILVER","planTier":"FREE","planType":"MONTHLY","user":{"active":true,"age":25,"contact":"9876543210","createdAt":"2026-01-26T12:38:34.459751","email":"gaurav@example.com","expiredAt":null,"firstName":"Gaurav","id":"11111111-1111-1111-1111-111111111111","lastActive":"2026-01-26T12:38:34.459751","lastName":"Chaudhary","role":"INDIVIDUAL","updatedAt":"2026-01-26T12:38:34.459751"}}
```

---

### Create Order

```bash
curl --location 'http://localhost:9090/api/orders/create' \
--header 'Content-Type: application/json' \
--header 'Idempotency-Key: 111e4567-e89b-12d3-a456-426614174000' \
--data '{
  "userId": 1,
  "productId": "c6d29c1e-1f55-4e0b-9a32-cc10cde333aa"
}'
```
### Get Users

```bash
Request :-

curl --location --request GET 'http://localhost:8080/api/v1/get-users-by-id' \                                                                                                 ─╯
  --header 'Content-Type: application/json' \
  --header 'Idempotency-Key: 8c3c8c7e-1a0e-4f5c-b3a1-111111111111' \
  --data '{
    "userId": "11111111-1111-1111-1111-111111111111"
  }'
  
Response

{"active":true,"age":25,"contact":"9876543210","createdAt":"2026-01-26T11:28:03.237574","email":"gaurav@example.com","expiredAt":null,"firstName":"Gaurav","id":"11111111-1111-1111-1111-111111111111","lastActive":"2026-01-26T11:28:03.237574","lastName":"Chaudhary","role":"INDIVIDUAL","updatedAt":"2026-01-26T11:28:03.237574"}%
```   
---

## 🗄️ Database Tables (Core)

* user_membership
* membership_transaction
* orders
* order_transaction
* product

Each transactional table includes:

* `idempotency_key` (UNIQUE)
* `created_at`

---

## ⏰ Tier Upgrade Logic

* Total spend is calculated from **order_transaction**
* Cron/async worker can:

  * Evaluate thresholds
  * Upgrade tier automatically

(Ready for Quartz / @Scheduled integration)

---

## ⚠️ Error Handling

* Duplicate idempotency key → existing response returned
* Validation errors → 400
* Missing resources → 404
* Constraint violations → handled gracefully

---

## 🧪 Testing

* APIs tested using **Thunder Client / curl**
* Safe retry behavior verified via idempotency

---

## 📌 How to Run

```bash
mvn clean install
mvn spring-boot:run
```

PostgreSQL must be running and configured in `application.yml`.

---

## 📈 Future Enhancements

* Payment gateway integration
* Refund workflows
* Webhooks
* Admin dashboard
* Analytics & reports

---

## 👤 Author

**Gaurav Chaudhary**
Backend Engineer | Java | Spring Boot | Systems Design

---

If you like this project ⭐ the repository and feel free to contribute.
