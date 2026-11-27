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

## Frontend Architecture

### Pages & Components
- **Registration Page (`/register`)**: Username, email, password fields, "Sign Up" button, link to Login ("Already a user? Log in here").
- **Login Page (`/login`)**: Username, password fields, "Sign In" button (with credentials), link to Register ("New user? Sign up here"). Role `ADMIN` routes to Admin Dashboard, `CUSTOMER` routes to Customer Home.
- **Customer Home (`/` & `/customerhome`)**: Header with Logo, dynamic Cart Icon badge, Profile Dropdown, Category Navigation tabs, Product List grid with ₹ prices and "Add to Cart" buttons, Footer.
- **Cart Page (`/cart`)**: Item list with images, names, unit prices, `+` and `-` quantity buttons, item totals, delete icon. Right side: Order Summary card (subtotal, shipping, total products, total) and "Proceed to Checkout" button. If empty: empty cart message and "Continue Shopping" link to `/customerhome`.
- **Admin Dashboard (`/admin`)**: Management view for admin users.

---

## Coding Rules
- The user always comes from the login token (`AuthenticationFilter`), never from request bodies or parameters.
- All prices, subtotals, item totals, shipping charges, and final order totals are calculated on the backend.

---

## Current Progress
- ✅ Authentication done
- ✅ Product done
- 🔧 Cart in progress
