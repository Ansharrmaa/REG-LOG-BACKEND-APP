# E-Commerce Application Architecture

## Overview
Full-stack e-commerce application powered by Spring Boot (Java 17/21, Maven) and React (Vite, TypeScript, Tailwind CSS).

---

## Application Ports
- **Backend Service Port:** `8080` (`http://localhost:8080`)
- **React Frontend Port:** `5173` / `5174` (`http://localhost:5173`, `http://localhost:5174`)

---

## Database Configuration
- **Database Engine:** MySQL 8.0+
- **Database Name:** `ecommerce_db`
- **Schema Management:** JPA (`spring.jpa.hibernate.ddl-auto: update`) creates and updates tables automatically.

---

## Backend Package Structure & Layered Architecture

```
com.auth.reglog
├── controller          # Public REST Controllers (UserController, AuthController, etc.)
├── admincontrollers   # Admin REST Controllers (/admin routes restricted to ADMIN role)
├── service             # Core Business Logic Services (UserService, AuthService, etc.)
├── adminservices       # Admin Business Logic Services
├── repository          # Spring Data JPA Repositories (UserRepository, TokenRepository, etc.)
├── entity              # JPA Data Entities (User, Role, Token, etc.)
├── dto                 # Request/Response Data Transfer Objects
└── filter              # HTTP & Security Filters (AuthenticationFilter, CORS, etc.)
```

### Architectural Layers Flow
```
Client (React Frontend :5173)
       │
       ▼
[AuthenticationFilter] ── CORS & JWT validation against `tokens` table
       │
       ▼
[Controller / AdminController] ── REST endpoints (/api/users, /api/auth, /admin)
       │
       ▼
[Service / AdminService] ── Business rules, validation, BCrypt password hashing
       │
       ▼
[Repository] ── Spring Data JPA interfaces
       │
       ▼
[Entity] ── Database tables mapping (users, tokens, categories, products)
       │
       ▼
MySQL Database (`ecommerce_db`)
```

---

## Entities & Database Tables

### 1. `Role` Enum
- `ADMIN`
- `CUSTOMER`

### 2. `users` Table (`User` Entity)
- `id` (BIGINT, Auto-generated Primary Key)
- `username` (VARCHAR, Unique, Not Null)
- `email` (VARCHAR, Unique, Not Null)
- `password` (VARCHAR, BCrypt hashed, Not Null)
- `role` (VARCHAR, Enum: `ADMIN`, `CUSTOMER`, Not Null)
- `created_at` (TIMESTAMP, Automatic creation timestamp)
- `updated_at` (TIMESTAMP, Automatic update timestamp)

### 3. `tokens` Table (`Token` Entity)
- `id` (BIGINT, Auto-generated Primary Key)
- `user_id` (BIGINT, FK -> users.id)
- `token` (VARCHAR(1000), Signed JWT)
- `expiry_time` (TIMESTAMP, Expiry timestamp)
- `created_at` (TIMESTAMP)

---

## API Specifications

### 1. Registration: `POST /api/users/register`
- **Payload:** `{ "username": "...", "email": "...", "password": "..." }`
- **Validation:**
  - `username` required
  - `email` required & valid format
  - `password` required & >= 6 characters
- **Duplicate Check:** Rejects duplicate usernames or emails with a clear 400 error.
- **Password:** Hashed with BCrypt.
- **Default Role:** `CUSTOMER`.
- **Response:**
  - Success: `201 Created` with user details (never returns password).
  - Failure: `400 Bad Request` with error message.

### 2. Login: `POST /api/auth/login`
- **Payload:** `{ "username": "...", "password": "..." }`
- **Verification:** Validates username and BCrypt password.
- **Failure:** `401 Unauthorized` with `"Invalid username or password"`.
- **Success:**
  - Generates signed JWT with `username`, `role`, 1-hour expiry.
  - Saves token in `tokens` table.
  - Sends `HttpOnly` cookie named `authToken` (Path: `/`, 1-hour expiry).
  - Returns `200 OK` with `{ "username": "...", "role": "..." }`.

### 3. Current User: `GET /api/users/me`
- Requires valid `authToken` cookie and active entry in `tokens` table.
- Returns `{ "username": "...", "role": "..." }`.

### 4. Logout: `POST /api/auth/logout`
- Reads `authToken` cookie.
- Deletes token from `tokens` table.
- Clears `authToken` cookie in browser (Max-Age=0).
- Returns `200 OK` with `{ "message": "Logged out successfully" }`.

### 5. Admin Authorization
- Requests starting with `/admin` require role `ADMIN`.
- Non-admin users receive `403 Forbidden` JSON.

---

## Product-Service Entities & Database Tables

### 4. `categories` Table (`Category` Entity)
- `id` (BIGINT, Auto-generated Primary Key)
- `name` (VARCHAR, Not Null)

### 5. `products` Table (`Product` Entity)
- `id` (BIGINT, Auto-generated Primary Key)
- `name` (VARCHAR, Not Null)
- `description` (TEXT)
- `price` (DECIMAL, Exact decimal)
- `stock` (INT)
- `category_id` (BIGINT, FK -> categories.id)

### 6. `product_images` Table (`ProductImage` Entity)
- `id` (BIGINT, Auto-generated Primary Key)
- `product_id` (BIGINT, FK -> products.id)
- `image_url` (VARCHAR, Image URL)

### Relationships
- **Category ↔ Product:** One-to-Many (a category has many products).
- **Product ↔ ProductImage:** One-to-Many (a product has many images).

---

## Product-Service API Specifications

### 6. Categories: `GET /api/categories`
- **Authentication:** Requires valid `authToken` cookie (logged-in users only).
- **Response:** `200 OK` with `{ "message": "...", "data": [ { "id": 1, "name": "..." }, ... ] }`.

### 7. Products: `GET /api/products`
- **Authentication:** Requires valid `authToken` cookie (logged-in users only).
- **Optional Filter:** `?categoryId=<id>` to filter by category.
- **Response:** `200 OK` with `{ "message": "...", "data": [ { "id": 1, "name": "...", "description": "...", "price": 1999.00, "stock": 10, "categoryName": "...", "categoryId": 1, "imageUrls": ["..."] }, ... ] }`.

---

## Cart-Service Entities & Database Tables

### 7. `cart_items` Table (`CartItem` Entity)
- `id` (BIGINT, Auto-generated Primary Key)
- `user_id` (BIGINT, FK -> users.id, Not Null)
- `product_id` (BIGINT, FK -> products.id, Not Null)
- `quantity` (INT, Not Null)
- Unique constraint on `(user_id, product_id)` — one row per user and product.

---

## Cart-Service API Specifications (Logged-In Users Only)

### 8. Add to Cart: `POST /api/cart/add`
- **Payload:** `{ "productId": 1 }`
- **Behavior:** User taken from login token (via `AuthenticationFilter`). If item already in cart, increment quantity by 1; otherwise create with quantity 1.
- **Validation:** 400 Bad Request if product does not exist or requested quantity exceeds available stock.

### 9. Get Cart: `GET /api/cart`
- Returns cart items (`productId`, `name`, `firstImageUrl`, `unitPrice`, `quantity`, `itemTotal`) and order summary (`subtotal`, `shipping`, `totalProducts`, `total`).
- **Shipping Rule:** Free shipping for orders of ₹5,000 and above; otherwise a flat luxury delivery fee of ₹250.
- All calculations computed strictly in `CartService`.

### 10. Update Cart Item: `PUT /api/cart/update`
- **Payload:** `{ "productId": 1, "quantity": 3 }`
- **Behavior:** Updates quantity. A quantity of 0 removes the item. Rejects quantities above stock. Only changes items belonging to logged-in user.

### 11. Remove Cart Item: `DELETE /api/cart/remove`
- **Parameter/Payload:** `productId`
- **Behavior:** Deletes product from logged-in user's cart.

### 12. Cart Count: `GET /api/cart/count`
- **Response:** `{ "count": 4 }` — sum of quantities in user's cart.

---

## Payment & Order Service Entities & Database Tables

### 8. `orders` Table (`Order` Entity)
- `id` (BIGINT, Auto-generated Primary Key), `order_number` (VARCHAR, Unique public ID e.g. `ORD-...`)
- `user_id` (BIGINT, FK -> users.id, Not Null)
- `subtotal`, `shipping_fee`, `total_amount` (`DECIMAL(10,2)`), `currency` (`INR`)
- `status` (Enum: `PAYMENT_PENDING`, `PAID`, `CONFIRMED`, `PAYMENT_FAILED`, `REFUND_REQUIRED`, `REFUNDED`, `EXPIRED`, `CANCELLED`)
- **Shipping Address Columns:** `shipping_name`, `shipping_phone`, `address_line1`, `address_line2`, `city`, `state`, `postal_code`, `country`
- **Retry Tracking:** `retry_count`, `max_retries`, `expires_at`, `created_at`, `updated_at`

### 9. `order_items` Table (`OrderItem` Entity)
- `id` (BIGINT, Auto-generated Primary Key), `order_id` (FK -> orders.id), `product_id` (FK -> products.id)
- `product_name`, `first_image_url`, `unit_price`, `quantity`, `item_total`

### 10. `payments` Table (`Payment` Entity)
- `id` (BIGINT, Auto-generated Primary Key), `order_id` (FK -> orders.id), `user_id` (FK -> users.id)
- `provider` (Enum: `RAZORPAY`, `CASHFREE`, `COD`)
- `provider_order_id`, `provider_payment_id` (Unique nullable), `provider_signature`
- `amount`, `currency`, `status` (Enum: `INITIATED`, `PENDING`, `SUCCESS`, `FAILED`, `ABANDONED`, `REFUND_PENDING`, `REFUNDED`)
- `attempt_number`, `idempotency_key` (Unique), `failure_reason`, `created_at`, `updated_at`

---

## Payment & Order API Specifications

### 13. Enabled Payment Providers: `GET /api/payments/providers`
- Returns available providers (`RAZORPAY`, `CASHFREE`, `COD`), configuration status, and limits.

### 14. Initiate Checkout / Payment: `POST /api/payments/initiate`
- **Payload:** `{ "provider": "RAZORPAY|CASHFREE|COD", "idempotencyKey": "...", "shippingAddress": { ... } }`
- Validates user, cart non-empty, live stock, shipping address; locks prices from DB; creates `Order` + `Payment`; delegates to `PaymentGatewayFactory` with Layer-1 automatic transient retries.
- For `COD`: immediately deducts stock atomically, confirms order, and clears `cart_items`.
- For online providers (`RAZORPAY`, `CASHFREE`): keeps `cart_items` intact until payment succeeds.

### 15. Verify Payment: `POST /api/payments/verify`
- **Payload:** `{ "orderNumber": "...", "provider": "...", "providerOrderId": "...", "providerPaymentId": "...", "providerSignature": "..." }`
- Verifies cryptographic signature / gateway order payment status + exact amount match.
- Inside one transaction: marks `Payment` `SUCCESS`, `Order` `PAID`, deducts `Product.stock` atomically, clears `cart_items`. If stock ran out mid-payment, triggers automatic refund (`REFUND_REQUIRED`).

### 16. Retry / Switch Gateway: `POST /api/payments/retry`
- **Payload:** `{ "orderNumber": "...", "provider": "RAZORPAY|CASHFREE|COD", "idempotencyKey": "..." }`
- Allows retrying failed/abandoned orders up to `max_retries` (with live stock re-validation) and switching providers seamlessly.

### 17. Async Webhook: `POST /api/payments/webhook/{provider}`
- Public route verified by cryptographic signature; idempotent reconciliation safety net.

### 18. Customer Orders: `GET /api/orders` & `GET /api/orders/{orderNumber}`
- **Authorization:** Logged-in users only (user resolved via `AuthenticationFilter`).
- **`GET /api/orders`**: Returns only the authenticated customer's `SUCCESS` orders, ordered newest first, containing `username` and `orders` list (each order with `id`, `orderNumber`, `date`, `totalAmount`, `items` where each item includes `productName`, `description`, `firstImageUrl`, `quantity`, `unitPrice` from `order_items`, and `lineTotal`). Does not expose raw entities.

---

## Admin Services Architecture (`admincontrollers` & `adminservices`)

### Authentication Rules
- All `/admin/**` backend URLs require `Role.ADMIN` enforced by `AuthenticationFilter` (returns `403 Forbidden` for non-admin users, `401 Unauthorized` when unauthenticated).
- Admin users are **never** created through public user registration (`/api/users/register` always assigns `Role.CUSTOMER`).
- On application startup, if no `ADMIN` exists in `users`, a default admin user is seeded from configuration with a BCrypt-hashed password.

### Admin API Conventions (All Restricted to `ADMIN` Role)
- **Add Product**: `POST /admin/products` — accepts `name`, `description`, `price` (> 0), `stock` (>= 0), `category` (category ID or name), and `imageUrl`. Rejects invalid/missing fields or unknown categories with `400 Bad Request`.
- **Delete Product**: `DELETE /admin/products/{id}` — soft-deletes product (`deleted = true` so past orders remain readable) and removes it from all shopping carts (`cart_items`).
- **View User Details**: `GET /admin/users/{id}` — returns `id`, `username`, `email`, `role`, and `createdAt` (never returns password). Returns `404 Not Found` (`"User not found"`) for unknown ID.
- **Modify User**: `PUT /admin/users/{id}` — updates `username`, `email`, and `role`. Rejects duplicate username/email used by another user (`400 Bad Request`) and `"User not found"` (`404`) for unknown ID.
- **Daily Business Report**: `GET /admin/reports/daily?date=YYYY-MM-DD`
- **Monthly Business Report**: `GET /admin/reports/monthly?month=M&year=YYYY`
- **Yearly Business Report**: `GET /admin/reports/yearly?year=YYYY`
- **Overall Business Report**: `GET /admin/reports/overall`
- *(Each report computes `totalRevenue` and `categorySales` strictly in the database from `SUCCESS` orders only.)*

---

## Frontend Architecture

### Pages & Components
- **Registration Page (`/register`)**: Username, email, password fields, "Sign Up" button, link to Login ("Already a user? Log in here").
- **Login Page (`/login`)**: Username, password fields, "Sign In" button (with credentials), link to Register ("New user? Sign up here"). Role `ADMIN` routes to Admin Dashboard, `CUSTOMER` routes to Customer Home.
- **Customer Home (`/` & `/customerhome`)**: Header with Logo (navigating to `/customerhome`), dynamic Cart Icon badge, Profile Dropdown (with Orders option opening `/orders`), Category Navigation tabs, Product List grid with ₹ prices and "Add to Cart" buttons, Footer.
- **Cart Page (`/cart`)**: Item list with images, names, unit prices, `+` and `-` quantity buttons, item totals, delete icon. Right side: Order Summary card (subtotal, shipping, total products, total) and "Proceed to Checkout" button linking to `/checkout`. If empty: empty cart message and "Continue Shopping" link to `/customerhome`.
- **Checkout Page (`/checkout`)**: Collects & validates shipping address, renders backend-verified order summary, lets customer pick Razorpay (Test), Cashfree (Original), or Cash on Delivery, handles gateway checkout SDKs, navigates to `/orders` after successful payment verification, and supports instant retry / provider switching on payment failures without losing the cart.
- **Orders Page (`/orders`)**: Opened from the profile dropdown or post-payment verification; displays cards for each `SUCCESS` order (order ID, date, total) with a product table (image, name, description, quantity, unit price, line total formatted with `₹` and two decimals), or *"You have not placed any orders yet"* with a Start Shopping link, reusing Header & Footer, and redirecting to `/login` on `401`.
- **Admin Login Page (`/admin/login`)**: Username and password login for admins with `"Not an admin? Login as user"` link to `/login`. Redirects `ADMIN` users to Admin Dashboard (`/admin` / `/admin/dashboard`); displays `"Access denied"` if a `CUSTOMER` logs in here.
- **Admin Dashboard Page (`/admin` & `/admin/dashboard`)**: Store logo header with `"Welcome, admin"` and Logout button; 8 action cards (Add Product, Delete Product, View User Details, Modify User, Daily/Monthly/Yearly/Overall Business) opening a reusable `AdminModal` component.
- **Reusable Modal Component (`AdminModal`)**: Shared modal component rendering forms, `"Are you sure?"` delete confirmations, business report tables, and inline success/error messages.

---

## Coding Rules
- The user always comes from the login token (`AuthenticationFilter`), never from request bodies or parameters.
- All prices, subtotals, item totals, shipping charges, and final order totals are calculated on the backend.
- Cart items are only cleared once payment is confirmed `SUCCESS` or a `COD` order is placed; failed payments keep the cart intact.
- Customers see only their own orders, and unit prices are always taken from `order_items` (never live product prices).
- Business reports count only `SUCCESS` orders (aggregated in DB), and admin APIs never return user passwords.

---

## Current Progress
- ✅ Authentication done
- ✅ Product done
- ✅ Cart done
- ✅ Payment done
- ✅ Order done
- ✅ Admin Services done
