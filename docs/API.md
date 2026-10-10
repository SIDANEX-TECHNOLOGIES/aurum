# AURUM API Documentation

All endpoints adhere to RFC 7807 Problem Details for errors and standard `ApiResponse<T>` envelope for successful responses.

Base URL: `http://localhost:8080/api/v1`

---

## 1. Public Tenant & White-Label Endpoints

### `GET /api/v1/public/tenants`
Lists all active jeweller tenants on the platform.

### `GET /api/v1/public/tenants/{code}`
Fetches basic tenant details by unique tenant code (e.g. `demo-jewellers`).

### `GET /api/v1/public/tenants/config`
Fetches complete white-label branding, typography, contact details, and feature flags for the resolved tenant.
- Headers: `X-Tenant-Code: <code\>` or `Host: <domain\>`

### `GET /api/v1/public/tenants/config/{code}`
Fetches complete white-label branding and feature flags for a specified tenant code.

---

## 2. Authentication & Session Endpoints

### `POST /api/v1/auth/customer/otp/send`
Requests an OTP for customer mobile login.
```json
{
  "phone": "9876543210",
  "tenantCode": "demo-jewellers"
}
```

### `POST /api/v1/auth/customer/otp/verify`
Verifies customer OTP and issues JWT access token + refresh token.
```json
{
  "phone": "9876543210",
  "otp": "123456",
  "tenantCode": "demo-jewellers"
}
```
**Response:**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOi...",
    "refreshToken": "...",
    "expiresIn": 900,
    "user": {
      "id": "...",
      "phone": "9876543210",
      "fullName": "Customer Name",
      "userType": "CUSTOMER"
    }
  }
}
```

### `POST /api/v1/auth/staff/login`
Authenticates staff (Owner, Manager, Cashier, Agent) via username/phone and password.
```json
{
  "usernameOrPhone": "9876543210",
  "password": "Password@123",
  "tenantCode": "demo-jewellers"
}
```

### `POST /api/v1/auth/token/refresh`
Rotates a refresh token and generates a new access token.
```json
{
  "refreshToken": "..."
}
```

### `POST /api/v1/auth/device/register`
Registers FCM device token for push notifications (Requires JWT Bearer).

---

## 3. Staff & Outlet Management Endpoints
*Requires JWT Bearer Header: `Authorization: Bearer <accessToken\>`*

### `GET /api/v1/staff`
Lists all staff members in the tenant.
- Required Permission: `STAFF_VIEW`

### `POST /api/v1/staff`
Creates a new staff profile with role and branch assignment.
- Required Permission: `STAFF_MANAGE`

### `PATCH /api/v1/staff/{staffId}/status?active=true|false`
Activates or deactivates a staff member.

### `GET /api/v1/branches`
Lists all showroom branches for the tenant.

### `POST /api/v1/branches`
Creates a new showroom branch.
- Required Role: `OWNER`

### `GET /api/v1/roles`
Lists all configured roles and assigned permissions.

---

## 4. Super Admin Endpoints
*Requires Super Admin Authorization*

### `POST /api/v1/super-admin/tenants/onboard`
Onboards a new jewellery store tenant with default branding, main branch, and admin account.

### `PUT /api/v1/super-admin/tenants/{tenantId}/features/{featureKey}?enabled=true|false`
Toggles a platform feature flag for a tenant.

### `PUT /api/v1/super-admin/tenants/{tenantId}/branding`
Updates custom branding colors, logo URLs, and contact information.

---

## 5. Customer Master & KYC Verification Endpoints
*Requires JWT Bearer Header*

### `GET /api/v1/customers`
Searches customers with fuzzy trigram matching on name, phone, or customer code with pagination.
- Query params: `query`, `status`, `branchId`, `page`, `size`

### `POST /api/v1/customers`
Creates a customer profile (counter / staff registration). Generates unique `customerCode` and `referralCode`.
- Conflict: Returns `409 Conflict` if mobile number already exists for tenant.

### `GET /api/v1/customers/{id}`
Fetches customer profile by ID including current KYC status.

### `PUT /api/v1/customers/{id}`
Updates customer personal, contact, address, and nominee details.

### `GET /api/v1/customers/{id}/360`
Aggregates Customer 360° overview: Profile + Masked KYC + Activity Timeline + Scheme/Gold balances.

### `GET /api/v1/customers/{id}/timeline`
Fetches chronological append-only lifecycle event stream for customer.

### `POST /api/v1/customers/merge`
Merges duplicate customer accounts. Requires `OWNER` or `BRANCH_MANAGER` role.

### `GET /api/v1/customers/me`
Self-service profile endpoint for authenticated customer mobile app.

### `PUT /api/v1/customers/me`
Self-service profile update endpoint for authenticated customer mobile app.

### `POST /api/v1/customers/{customerId}/kyc`
Submits PAN & Aadhaar details and document URLs. Numbers are encrypted using 256-bit AES-GCM and stored with masked representations (`XXXXXX1234`).

### `POST /api/v1/customers/me/kyc`
Self-service KYC submission for authenticated customer mobile app.

### `GET /api/v1/customers/{customerId}/kyc`
Fetches KYC document details (returns masked PAN & Aadhaar only; raw credentials are never exposed).

### `POST /api/v1/customers/{customerId}/kyc/review`
Compliance review action. Accepts `status: "VERIFIED" | "REJECTED"` and optional `rejectionReason`. Requires `BRANCH_MANAGER` or `OWNER` role.

### `GET /api/v1/customers/kyc/pending`
Lists pending KYC verification submissions for back-office compliance queue.

