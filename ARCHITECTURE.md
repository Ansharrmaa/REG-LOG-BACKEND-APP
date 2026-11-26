# Siya Vastra — Architecture Document

> Luxury ethnic fashion & artisanal apparel e-commerce platform.

---

## Current Progress

| Service             | Status           |
|---------------------|------------------|
| **Authentication**  | ✅ Done           |
| **Product Service** | 🔄 In Progress    |

---

## Technology Stack

| Layer      | Technology                              |
|------------|----------------------------------------|
| Backend    | Spring Boot 3.4.1 · Java 21 · MySQL 8 |
| Frontend   | React 18 · Vite 6 · TypeScript 5 · Tailwind CSS |
| Auth       | JWT (HttpOnly cookie) · BCrypt(12) · CSRF (XSRF-TOKEN) |
| Migrations | Flyway (auto-run on startup)           |
| ORM        | JPA / Hibernate (`ddl-auto: validate`) |

---

## Database Tables

### Authentication Service

| Table                        | Columns                                                                 |
|------------------------------|-------------------------------------------------------------------------|
| `users`                      | `id`, `full_name`, `email` (unique), `mobile_number` (unique), `password_hash`, `is_active`, `created_at`, `updated_at` |
| `auth_sessions`              | `id`, `user_id` (FK→users), `jti`, `expires_at`, `revoked`, `created_at` |
| `password_recovery_challenges` | `id`, `user_id` (FK→users), `otp_hash`, `reset_token`, `expires_at`, `used`, `created_at` |

### Product Service

| Table            | Columns                                                                                           |
|------------------|---------------------------------------------------------------------------------------------------|
| `categories`     | `id` BIGINT PK AUTO_INCREMENT, `name` VARCHAR(100) NOT NULL UNIQUE                                |
| `products`       | `id` BIGINT PK AUTO_INCREMENT, `name` VARCHAR(255) NOT NULL, `description` TEXT, `price` DECIMAL(10,2) NOT NULL, `stock` INT NOT NULL DEFAULT 0, `category_id` BIGINT NOT NULL (FK→categories), `created_at` TIMESTAMP, `updated_at` TIMESTAMP |
| `product_images` | `id` BIGINT PK AUTO_INCREMENT, `product_id` BIGINT NOT NULL (FK→products ON DELETE CASCADE), `image_url` VARCHAR(500) NOT NULL |

#### Relationships

```
categories  1 ──── * products
products    1 ──── * product_images
```

---

## API Conventions

Base path: `/api/v1`

### Authentication Endpoints (Public)

| Method | Path                       | Auth?  | Description              |
|--------|----------------------------|--------|--------------------------|
| GET    | `/auth/csrf`               | No     | Fetch CSRF token         |
| POST   | `/auth/register`           | No     | Create new user          |
| POST   | `/auth/login`              | No     | Login (email or mobile)  |
| POST   | `/auth/forgot-password`    | No     | Request OTP              |
| POST   | `/auth/verify-reset-otp`   | No     | Verify OTP → reset token |
| POST   | `/auth/reset-password`     | No     | Reset password with token|

### Authentication Endpoints (Protected)

| Method | Path                       | Auth?  | Description              |
|--------|----------------------------|--------|--------------------------|
| GET    | `/auth/me`                 | Yes    | Get current user profile |
| POST   | `/auth/logout`             | Yes    | Revoke session           |
| POST   | `/auth/change-password`    | Yes    | Change password           |

### Product Endpoints (Protected — logged-in users only)

| Method | Path                            | Auth?  | Description                              |
|--------|---------------------------------|--------|------------------------------------------|
| GET    | `/categories`                   | Yes    | List all product categories              |
| GET    | `/products`                     | Yes    | List all products                        |
| GET    | `/products?categoryId={id}`     | Yes    | List products filtered by category       |

---

## Frontend Structure

### Pages

| Page               | Route              | Auth Required? |
|--------------------|--------------------|----------------|
| Home (Storefront)  | `/`                | No (public landing, API calls need auth) |
| Login              | `/login`           | No (public only) |
| Register           | `/register`        | No (public only) |
| Forgot Password    | `/forgot-password` | No (public only) |
| Verify OTP         | `/verify-otp`      | No (public only) |
| Reset Password     | `/reset-password`  | No (public only) |
| Dashboard          | `/dashboard`       | Yes            |
| Change Password    | `/change-password` | Yes            |

### Customer Home Page Layout

```
┌─────────────────────────────────────────────┐
│  HEADER                                      │
│  ┌─────┐  ┌──────────┐    🛒  👤 Dropdown   │
│  │ Logo│  │ Siya     │                       │
│  │ SV  │  │ Vastra   │                       │
│  └─────┘  └──────────┘                       │
├─────────────────────────────────────────────┤
│  CATEGORY NAVIGATION                         │
│  [All] [Sarees] [Lehengas] [Kurtas] [...]   │
├─────────────────────────────────────────────┤
│  HERO SECTION                                │
│  Royal Heritage Collection banner            │
├─────────────────────────────────────────────┤
│  PRODUCT LIST                                │
│  ┌────┐ ┌────┐ ┌────┐ ┌────┐               │
│  │ 📦 │ │ 📦 │ │ 📦 │ │ 📦 │               │
│  │    │ │    │ │    │ │    │               │
│  └────┘ └────┘ └────┘ └────┘               │
├─────────────────────────────────────────────┤
│  BRAND PROMISES                              │
├─────────────────────────────────────────────┤
│  NEWSLETTER                                  │
├─────────────────────────────────────────────┤
│  FOOTER                                      │
│  Brand · Collections · Concierge · Access    │
└─────────────────────────────────────────────┘
```

### Key Components

- **AppHeader**: Logo, Cart Icon, Profile Dropdown (name, logout)
- **CategoryNav**: Horizontal scrollable category pills from API
- **ProductCard**: Image, name, price, category, stock badge, add-to-cart
- **Footer**: Brand info, collections, client concierge, member access
