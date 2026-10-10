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
