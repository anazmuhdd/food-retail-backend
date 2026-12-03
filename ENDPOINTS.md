# Food Retail Backend — API Endpoints Reference

Base URL (default): `http://localhost:8080`

Interactive Swagger UI: `http://localhost:8080/swagger-ui/index.html`  
OpenAPI JSON spec: `http://localhost:8080/v3/api-docs`

---

## Authentication

Protected endpoints require a JWT Bearer token in the `Authorization` header:

```
Authorization: Bearer <jwt_token>
```

Tokens are returned by `POST /api/auth/register` and `POST /api/auth/login`.
- **Public**: No token required.
- **Authenticated**: Valid JWT required (`CUSTOMER` or `ADMIN`).
- **Admin only**: Valid JWT with `ADMIN` role required (`/api/admin/**`).

---

## 1. Health & Authentication

### `GET /api/health`
- **Auth**: Public
- **Description**: Simple health check endpoint.
- **Response (`200 OK`)**:
  ```json
  {
    "status": "UP"
  }
  ```

### `POST /api/auth/register`
- **Auth**: Public
- **Description**: Registers a new `CUSTOMER` account, initializes their wallet with the configured starting balance (`app.wallet.initial-balance`), and returns a JWT token.
- **Request Body** (`RegisterRequest`):
  | Field | Type | Validation | Description |
  |---|---|---|---|
  | `name` | `string` | Required, 2–120 chars | Customer's full name |
  | `email` | `string` | Required, valid email | Unique email address |
  | `password` | `string` | Required, 6–100 chars | Account password |
- **Response (`200 OK`)** (`AuthResponse`):
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "user": {
      "id": 1,
      "name": "Jane Doe",
      "email": "jane@example.com",
      "role": "CUSTOMER",
      "walletBalance": 500.00
    }
  }
  ```

### `POST /api/auth/login`
- **Auth**: Public
- **Description**: Authenticates an existing user (`CUSTOMER` or `ADMIN`) and returns a JWT token.
- **Request Body** (`LoginRequest`):
  | Field | Type | Validation | Description |
  |---|---|---|---|
  | `email` | `string` | Required, valid email | Registered email |
  | `password` | `string` | Required, non-blank | Account password |
- **Response (`200 OK`)**: Same `AuthResponse` structure as `/api/auth/register`.

### `GET /api/me`
- **Auth**: Authenticated
- **Description**: Returns the currently authenticated user's profile and wallet balance.
- **Response (`200 OK`)** (`UserSummary`):
  ```json
  {
    "id": 1,
    "name": "Jane Doe",
    "email": "jane@example.com",
    "role": "CUSTOMER",
    "walletBalance": 500.00
  }
  ```

---

## 2. Public Menu

### `GET /api/menu`
- **Auth**: Public
- **Description**: Lists active menu items. Supports optional filtering by category and keyword search.
- **Query Parameters**:
  | Parameter | Type | Required | Description |
  |---|---|---|---|
  | `category` | `string` | No | Filter by exact/matching category (e.g. `Burgers`, `Drinks`) |
  | `search` | `string` | No | Search keyword matching item name or description |
- **Response (`200 OK`)**: Array of `FoodItemResponse`:
  ```json
  [
    {
      "id": 1,
      "name": "Classic Burger",
      "description": "Grilled patty with lettuce and tomato",
      "category": "Burgers",
      "price": 149.00,
      "stockQuantity": 25,
      "prepTimeMinutes": 12,
      "imageUrl": "https://example.com/burger.jpg",
      "active": true,
      "availabilityBadge": "IN_STOCK"
    }
  ]
  ```

---

## 3. Wallet

### `GET /api/wallet`
- **Auth**: Authenticated
- **Description**: Returns the authenticated user's wallet balance and transaction history.
- **Response (`200 OK`)** (`WalletResponse`):
  ```json
  {
    "walletId": 1,
    "balance": 500.00,
    "transactions": [
      {
        "id": 10,
        "type": "CREDIT",
        "reason": "TOP_UP",
        "amount": 200.00,
        "referenceOrderId": null,
        "description": "Wallet top-up",
        "createdAt": "2026-12-03T13:45:00Z"
      }
    ]
  }
  ```

### `POST /api/wallet/topup`
- **Auth**: Authenticated
- **Description**: Credits funds to the authenticated user's wallet. Minimum `1.00`, maximum configured by `app.wallet.max-topup` (default `10000.00`).
- **Request Body** (`TopUpRequest`):
  | Field | Type | Validation | Description |
  |---|---|---|---|
  | `amount` | `decimal` | Required, `>= 1.00` | Amount to add to wallet |
- **Response (`200 OK`)**: Updated `WalletResponse` with the new balance and transaction list.

---

## 4. Orders (Customer & Real-Time Stream)

### `POST /api/orders`
- **Auth**: Authenticated
- **Description**: Places a new order for the authenticated user, deducts the total from their wallet, and decrements item stock.
- **Request Body** (`PlaceOrderRequest`):
  | Field | Type | Validation | Description |
  |---|---|---|---|
  | `items` | `OrderItemInput[]` | Required, non-empty | List of items to order |
  | `items[].foodItemId` | `long` | Required | ID of the `FoodItem` |
  | `items[].quantity` | `integer` | Required, `>= 1` | Quantity to order |
  | `notes` | `string` | Optional | Special instructions |
- **Response (`200 OK`)** (`OrderResponse`):
  ```json
  {
    "id": 42,
    "orderNumber": "ORD-20261203-0042",
    "customerId": 1,
    "customerName": "Jane Doe",
    "customerEmail": "jane@example.com",
    "status": "PLACED",
    "totalAmount": 298.00,
    "notes": "No onions",
    "items": [
      {
        "id": 101,
        "foodItemId": 1,
        "itemName": "Classic Burger",
        "unitPrice": 149.00,
        "quantity": 2,
        "subtotal": 298.00
      }
    ],
    "createdAt": "2026-12-03T13:50:00Z",
    "updatedAt": "2026-12-03T13:50:00Z"
  }
  ```

### `GET /api/orders/my`
- **Auth**: Authenticated
- **Description**: Returns all orders placed by the authenticated customer.
- **Response (`200 OK`)**: Array of `OrderResponse`.

### `GET /api/orders/stream`
- **Auth**: Authenticated (`CUSTOMER` or `ADMIN`)
- **Produces**: `text/event-stream`
- **Description**: Opens a Server-Sent Events (SSE) stream for real-time order updates. Customers receive events for their own orders; admins receive events for all orders.

---

## 5. Admin Endpoints (`/api/admin/**`)

All endpoints in this section require `ADMIN` role.

### Menu & Inventory Management

#### `GET /api/admin/menu`
- **Description**: Lists all menu items (including inactive/out-of-stock items).
- **Response (`200 OK`)**: Array of `FoodItemResponse`.

#### `POST /api/admin/menu`
- **Description**: Creates a new menu item.
- **Request Body** (`FoodItemRequest`):
  | Field | Type | Validation | Description |
  |---|---|---|---|
  | `name` | `string` | Required, max 120 chars | Item name |
  | `description` | `string` | Optional, max 500 chars | Item description |
  | `category` | `string` | Required, max 60 chars | Category name |
  | `price` | `decimal` | Required, `>= 0.01` | Unit price |
  | `stockQuantity` | `integer` | Required, `>= 0` | Available stock |
  | `prepTimeMinutes` | `integer` | Required, `>= 1` | Preparation time in minutes |
  | `imageUrl` | `string` | Optional, max 500 chars | Image URL |
  | `active` | `boolean` | Optional | Whether item is visible on public menu |
- **Response (`200 OK`)**: `FoodItemResponse`.

#### `PUT /api/admin/menu/{id}`
- **Description**: Updates an existing menu item by ID.
- **Path Parameter**: `id` (`long`) — Food item ID.
- **Request Body**: `FoodItemRequest`.
- **Response (`200 OK`)**: Updated `FoodItemResponse`.

#### `PATCH /api/admin/menu/{id}/stock`
- **Description**: Adjusts stock quantity (and optionally `active` status) for a menu item.
- **Path Parameter**: `id` (`long`) — Food item ID.
- **Request Body** (`StockAdjustRequest`):
  | Field | Type | Validation | Description |
  |---|---|---|---|
  | `stockQuantity` | `integer` | Required, `>= 0` | New stock quantity |
  | `active` | `boolean` | Optional | Optional active toggle |
- **Response (`200 OK`)**: Updated `FoodItemResponse`.

#### `DELETE /api/admin/menu/{id}`
- **Description**: Deletes a menu item by ID.
- **Path Parameter**: `id` (`long`) — Food item ID.
- **Response (`204 No Content`)**.

### Order, Metrics & Customer Management

#### `GET /api/admin/orders`
- **Description**: Lists all orders, optionally filtered by `status` or `customerId`.
- **Query Parameters**:
  | Parameter | Type | Required | Description |
  |---|---|---|---|
  | `status` | `OrderStatus` | No | Filter by status (`PLACED`, `PREPARING`, `READY`, `COMPLETED`, `CANCELLED`, etc.) |
  | `customerId` | `long` | No | Filter by customer user ID |
- **Response (`200 OK`)**: Array of `OrderResponse`.

#### `POST /api/admin/orders`
- **Description**: Manually creates an order on behalf of a customer.
- **Request Body** (`AdminCreateOrderRequest`):
  | Field | Type | Validation | Description |
  |---|---|---|---|
  | `customerId` | `long` | Required | Target customer's user ID |
  | `items` | `OrderItemInput[]` | Required, non-empty | Items (`foodItemId`, `quantity`) |
  | `notes` | `string` | Optional | Order notes |
- **Response (`200 OK`)**: `OrderResponse`.

#### `PUT /api/admin/orders/{id}`
- **Description**: Edits an existing order's items, custom unit prices, total amount override, or notes.
- **Path Parameter**: `id` (`long`) — Order ID.
- **Request Body** (`AdminEditOrderRequest`):
  | Field | Type | Validation | Description |
  |---|---|---|---|
  | `items` | `AdminEditOrderItemInput[]` | Required, non-empty | Updated items (`foodItemId`, `quantity`, optional `customUnitPrice >= 0.00`) |
  | `overrideTotalAmount` | `decimal` | Optional, `>= 0.00` | Optional manual total override |
  | `notes` | `string` | Optional | Updated order notes |
- **Response (`200 OK`)**: Updated `OrderResponse`.

#### `PATCH /api/admin/orders/{id}/status`
- **Description**: Updates the status of an order.
- **Path Parameter**: `id` (`long`) — Order ID.
- **Request Body** (`UpdateOrderStatusRequest`):
  | Field | Type | Validation | Description |
  |---|---|---|---|
  | `status` | `OrderStatus` | Required | New `OrderStatus` enum value |
- **Response (`200 OK`)**: Updated `OrderResponse`.

#### `GET /api/admin/metrics`
- **Description**: Returns dashboard metrics including total revenue, active orders count, low stock count, and top-selling items.
- **Response (`200 OK`)** (`AdminMetricsResponse`):
  ```json
  {
    "totalRevenue": 15420.00,
    "activeOrdersCount": 4,
    "lowStockCount": 2,
    "topSellingItems": [
      {
        "foodItemId": 1,
        "itemName": "Classic Burger",
        "totalQuantitySold": 48,
        "totalRevenue": 7152.00
      }
    ]
  }
  ```

#### `GET /api/admin/customers`
- **Description**: Lists all registered customers with their wallet balances.
- **Response (`200 OK`)**: Array of `UserSummary`.
