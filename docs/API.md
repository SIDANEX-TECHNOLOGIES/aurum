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

---

## 4. Gold Savings Schemes (Chit) Engine Endpoints

### `POST /api/v1/schemes/plans`
Creates a new scheme plan (`AMOUNT_FIXED`, `AMOUNT_FLEXIBLE`, `WEIGHT_ACCUMULATION`).
```json
{
  "name": "Swarna Nidhi 11-Month Gold Scheme",
  "code": "SWARNA-11M",
  "planType": "AMOUNT_FIXED",
  "metal": "GOLD",
  "durationMonths": 11,
  "instalmentAmountPaise": 500000,
  "dueDayRule": "JOIN_DATE_ANNIVERSARY",
  "graceDays": 7,
  "bonusRule": "JEWELLER_PAYS_LAST_INSTALMENT",
  "bonusValue": 500000,
  "maturityBenefitType": "VOUCHER"
}
```

### `GET /api/v1/schemes/plans`
Lists all scheme plans for the tenant. Accepts `?activeOnly=true`.

### `GET /api/v1/schemes/plans/{id}`
Fetches scheme plan details by ID.

### `GET /api/v1/schemes/plans/{id}/preview-schedule`
Generates live projected instalment schedules, total commitment, and bonus without persisting. Accepts `?startDate=2026-02-01&commitmentPaise=500000`.

### `POST /api/v1/schemes/enrolments`
Enrols a customer into a scheme plan, generates account serial number (`SN-YYYY-00001`), creates monthly schedules, and appends the initial `ENROLMENT` ledger entry.
```json
{
  "schemePlanId": "...",
  "customerId": "...",
  "monthlyCommitmentPaise": 500000,
  "nomineeName": "Lakshmi S",
  "nomineeRelationship": "Spouse"
}
```

### `GET /api/v1/schemes/enrolments`
Paginated search for enrolments with optional status filter (`?status=ACTIVE`).

### `GET /api/v1/schemes/enrolments/{id}`
Fetches Chit 360 overview: enrolment instance, full instalment schedule with paid status, and chronological append-only ledger entries.

### `GET /api/v1/schemes/enrolments/{id}/statement/pdf`
Downloads official passbook statement PDF (OpenPDF format) with customer details, accumulated gold weight, and payment schedules.

### `POST /api/v1/schemes/enrolments/{id}/payments`
Records an instalment payment, updates schedule to `PAID`, converts to gold weight (milligram precision) if weight plan, updates balance, and appends an immutable `PAYMENT` ledger entry.
```json
{
  "instalmentNumber": 1,
  "amountPaise": 500000,
  "metalRatePaisePerGram": 685000,
  "paymentMode": "UPI",
  "referenceId": "UPI-TXN-12345"
}
```

### `POST /api/v1/schemes/enrolments/{id}/redeem`
Initiates maturity redemption and issues a unique voucher code with QR verification token (`status: PENDING_APPROVAL`).

### `GET /api/v1/schemes/vouchers/pending`
Lists pending redemption vouchers for staff approval queue.

### `POST /api/v1/schemes/vouchers/{id}/review`
Staff approval or rejection of a redemption voucher. On approval (`ACTIVE`), appends `REDEMPTION` to ledger.

### `POST /api/v1/schemes/vouchers/consume`
Billing counter redemption: scans QR token or enters voucher code, marks voucher `CONSUMED`, closes chit account as `REDEEMED`, and appends `CLOSURE` to ledger.
```json
{
  "tokenOrCode": "VOUCH-SWARNA-11M-8821",
  "branchId": "..."
}
```

### `GET /api/v1/schemes/vouchers/{id}/qr`
Returns ZXing generated QR code PNG image for voucher verification.

### `GET /api/v1/schemes/my-schemes`
Customer self-service endpoint returning all chit enrolments for authenticated customer.

### `POST /api/v1/schemes/my-schemes/enrol`
Customer self-enrolment from mobile app.

### `GET /api/v1/schemes/my-schemes/{id}`
Customer self-service view of their own passbook and ledger entries.

### `POST /api/v1/schemes/my-schemes/{id}/redeem`
Customer self-service redemption request.

---

## 7. Payments, Receipts & Reconciliation Endpoints
*Requires JWT Bearer Header: `Authorization: Bearer <accessToken\>` (except public webhooks)*

### `POST /api/v1/payments/orders`
Creates an idempotent payment order across configured gateway adapter (`MOCK` or `RAZORPAY`), generating order ID, receipt number, dynamic UPI QR PNG data URI, and deep links (GPay, PhonePe, Paytm).
```json
{
  "amountPaise": 500000,
  "currency": "INR",
  "gateway": "MOCK",
  "paymentMethod": "UPI",
  "enrolmentId": "...",
  "customerId": "...",
  "instalmentNumber": 2,
  "customerNote": "Chit Instalment #2",
  "customerPhone": "9840123456"
}
```
**Response:**
```json
{
  "success": true,
  "data": {
    "orderId": "order_mock_1728612345_1234",
    "amountPaise": 500000,
    "currency": "INR",
    "gateway": "MOCK",
    "status": "PENDING",
    "receiptNumber": "RCP-2026-00001",
    "upiIntentUri": "upi://pay?pa=aurum.demo@okhdfcbank&pn=Demo+Jewellers&am=5000.00&cu=INR&tn=RCP-2026-00001",
    "upiQrCodeBase64": "data:image/png;base64,iVBORw0KGgo...",
    "deepLinks": {
      "gpay": "gpay://upi/pay?pa=...",
      "phonepe": "phonepe://pay?pa=...",
      "paytm": "paytmmp://pay?pa=..."
    }
  }
}
```

### `POST /api/v1/payments/verify`
Verifies gateway payment signature (RFC 2104 HMAC SHA-256 for Razorpay or mock confirmation). Automatically marks linked chit instalment schedule as `PAID` and appends an immutable entry to `scheme_ledger_entry`.
```json
{
  "orderId": "order_mock_1728612345_1234",
  "paymentId": "pay_mock_1728612345_9999",
  "signature": "simulated_mock_signature_...",
  "gateway": "MOCK"
}
```

### `GET /api/v1/payments/transactions`
Lists payment transactions with pagination and optional status filter (`?status=SUCCESS|PENDING|RECONCILED|FAILED`).

### `GET /api/v1/payments/transactions/{id}`
Fetches payment transaction details, gateway metadata, and audit status.

### `GET /api/v1/payments/transactions/{id}/receipt/thermal?paperWidthMm=58|80`
Generates ESC/POS command byte stream (Base64 encoded) for 58mm (2-inch) or 80mm (3-inch) Bluetooth/USB thermal printers, including initialization, alignment, bold titles, line dividers, and paper cut (`GS V 66 0`), alongside high-contrast ASCII plain text slip preview.

### `GET /api/v1/payments/transactions/{id}/receipt/pdf`
Downloads OpenPDF official GST tax invoice with SAC code `9971`, customer details, jewellery store branding, GST breakdown, and tamper-proof ledger timestamp.

### `POST /api/v1/payments/transactions/{id}/reconcile`
Staff action to manually reconcile or dispute a transaction.
```json
{
  "action": "RECONCILE",
  "notes": "Verified against bank settlement file"
}
```

### `POST /api/v1/public/payments/webhooks/{gateway}`
Public webhook receiver for asynchronous gateway events (e.g., `payment.captured`). Idempotent and updates internal transactions and chit ledgers accordingly.

---

## 8. Bullion Rates, Alerts & Digi Gold / Silver Endpoints

### `GET /api/v1/public/rates/latest`
Fetches current store bullion rates (24K/22K/18K Gold, 999/925 Silver in paise/g) for resolved tenant. Public endpoint.

### `GET /api/v1/public/rates/history?metal=GOLD&purity=22K&period=1W`
Fetches historical rate trajectory points (`1D`, `1W`, `1M`, `1Y`) for charts. Public endpoint.

### `GET /api/v1/rates/live/sse`
Server-Sent Events (SSE) live streaming feed for realtime ticker updates to web and mobile apps.

### `POST /api/v1/rates`
Staff endpoint to publish updated gold and silver rates with effective timestamp. Triggers rate alerts and broadcasts SSE event.
```json
{
  "rates": [
    { "metal": "GOLD", "purity": "24K", "sellRatePaise": 745000, "buyRatePaise": 725000 },
    { "metal": "GOLD", "purity": "22K", "sellRatePaise": 685000, "buyRatePaise": 665000 },
    { "metal": "GOLD", "purity": "18K", "sellRatePaise": 560000, "buyRatePaise": 540000 },
    { "metal": "SILVER", "purity": "999", "sellRatePaise": 9450, "buyRatePaise": 9000 }
  ]
}
```

### `POST /api/v1/rates/undo`
Rolls back the latest published rate tick with audit logging and broadcasts the restored rates.

### `POST /api/v1/rates/alerts`
Customer endpoint to schedule a price threshold alert.
```json
{
  "metal": "GOLD",
  "purity": "22K",
  "targetRatePaise": 680000,
  "direction": "BELOW",
  "channel": "WHATSAPP",
  "isRepeating": false
}
```

### `GET /api/v1/rates/alerts`
Lists active rate alerts for the authenticated customer.

### `DELETE /api/v1/rates/alerts/{id}`
Cancels an active rate alert.

### `POST /api/v1/digigold/quotes`
Generates a price-frozen quote locked for 120 seconds.
```json
{
  "metal": "GOLD",
  "amountPaise": 100000,
  "quoteType": "BUY"
}
```
**Response:**
```json
{
  "success": true,
  "data": {
    "quoteId": "QUOTE-GOLD-A1B2C3D4",
    "metal": "GOLD",
    "grams": 0.134,
    "ratePaisePerGram": 745000,
    "totalPaise": 100000,
    "quoteType": "BUY",
    "secondsRemaining": 120
  }
}
```

### `GET /api/v1/digigold/wallet`
Fetches customer's physical vault balance in grams, live market valuation, unrealized P&L, and regulatory disclaimer status.

### `POST /api/v1/digigold/wallet/disclaimer`
Customer one-time acceptance of bullion vault regulatory disclaimer.
```json
{ "accepted": true }
```

### `POST /api/v1/digigold/buy`
Executes digital bullion purchase using valid locked quote. Credits grams to `customer_metal_wallets` and appends an entry to append-only `wallet_ledger`.

### `POST /api/v1/digigold/sell`
Executes digital bullion sell. Debits grams from wallet, appends to `wallet_ledger`, and submits a sell payout request for UPI or bank credit.
```json
{
  "quoteId": "QUOTE-GOLD-...",
  "grams": 0.500,
  "payoutChannel": "UPI",
  "payoutDetails": "customer@okhdfcbank"
}
```

### `GET /api/v1/digigold/ledger`
Paginated audit trail of customer's digital metal transactions (BUY, SELL, SIP, REFUND).

### `POST /api/v1/digigold/sips`
Starts an automated Systematic Investment Plan (SIP) in gold or silver.
```json
{
  "metal": "GOLD",
  "amountPaise": 100000,
  "frequency": "MONTHLY"
}
```

### `GET /api/v1/digigold/sips`
Lists all active and past SIP plans for customer.

### `PATCH /api/v1/digigold/sips/{id}/status?status=PAUSED|ACTIVE|CANCELLED`
Updates Gold SIP status.

### `POST /api/v1/digigold/admin/payouts/{id}/review`
Staff review action: `APPROVE`, `PROCESS` (with bank reference), or `REJECT` (with reason; refunds metal back to vault).

---

## 8. Field Agent Collections & Cashier Settlement Endpoints
*Base path: `/api/v1/agent`*

### `GET /api/v1/agent/route/today`
Fetches field agent's assigned door-to-door collection itinerary for today:
- Ordered customers, address, phone, preferred time slot.
- Active chit enrolments, due instalment number, expected amount in paise.

### `POST /api/v1/agent/collections/sync`
Offline-first idempotent batch collection sync:
- Client generates unique `idempotencyKey` UUID per door collection.
- Automatically prevents duplicate ledger postings if retried or synced twice.
- Supports `SCHEME_INSTALMENT` (updates chit passbook ledger) and `DIGI_GOLD_TOPUP` (credits metal vault directly at door).
- Automatically increments agent's cash-in-hand balance for cash transactions.
- Returns list of acknowledged server receipts (`receiptNumber`, `status: SYNCED | ALREADY_SYNCED`).

```json
{
  "collections": [
    {
      "idempotencyKey": "OFFLINE-MOB-1728612345",
      "collectionType": "SCHEME_INSTALMENT",
      "customerId": "8a09...",
      "enrolmentId": "9b12...",
      "instalmentNumber": 3,
      "paymentMode": "CASH",
      "amountPaise": 500000,
      "latitude": 13.0418,
      "longitude": 80.2341
    }
  ]
}
```

### `POST /api/v1/agent/visits`
Logs customer visit outcome when payment is not collected:
- `visitStatus`: `CUSTOMER_NOT_AVAILABLE`, `PROMISED_LATER`, `DISPUTED`.
- `promiseDate`: Expected collection date.
- `remarks`, GPS latitude/longitude.

### `GET /api/v1/agent/daily-summary`
Fetches today's collection scorecard for agent:
- Total Cash collected, UPI collected, Cheque collected.
- Current Cash-in-Hand balance.
- Daily Target vs actual completion.
- Handover submission status (`NOT_SUBMITTED`, `PENDING`, `APPROVED`, `DISPUTED`).

### `POST /api/v1/agent/handovers`
Submits daily cash handover from field agent to branch counter cashier:
- `cashHandedOverPaise`: Physical currency counted and handed over.
- Computes real-time variance (`systemCollectedCash - cashHandedOver`).
- Links pending collection receipts to this handover.

### `GET /api/v1/agent/handovers`
Cashier / Manager endpoint to list handovers with optional status filter (`PENDING`, `APPROVED`, `DISPUTED`).

### `POST /api/v1/agent/handovers/{id}/review`
Cashier counter review action:
- `action`: `APPROVE` (vaults cash, resets agent's cash-in-hand liability) or `DISPUTE` (flags cash shortage/variance).
- `remarks`: Denomination check notes (e.g. `₹500x10 bundles verified at Main Vault`).

---

## 7. Notifications & Campaigns API (`/api/v1/notifications`)

### `GET /api/v1/notifications/templates`
Fetches tenant's notification templates with optional filter by `channel` (`SMS`, `WHATSAPP`, `EMAIL`, `PUSH`, `IN_APP`) or `triggerType`.

### `POST /api/v1/notifications/templates`
Creates or updates a multilingual notification template:
```json
{
  "templateCode": "PAYMENT_REMINDER_DUE",
  "channel": "WHATSAPP",
  "triggerType": "PAYMENT_REMINDER",
  "languageCode": "ta",
  "title": "வணக்கம் {{customerName}}",
  "body": "தங்களின் தங்கச் சேமிப்புத் திட்ட தவணை ₹{{amount}} செலுத்த வேண்டிய தேதி {{dueDate}} ஆகும்."
}
```

### `GET /api/v1/notifications/preferences/{customerId}`
Retrieves customer communication opt-ins (`smsEnabled`, `whatsappEnabled`, `pushEnabled`, `emailEnabled`) and `preferredLanguage` (`en`, `ta`, `hi`).

### `PUT /api/v1/notifications/preferences/{customerId}`
Updates customer communication preferences.

### `GET /api/v1/notifications/campaigns`
Lists marketing / festive broadcast campaigns with recipient counts, channel, and execution status (`DRAFT`, `SCHEDULED`, `COMPLETED`).

### `POST /api/v1/notifications/campaigns`
Creates a new broadcast campaign.

### `POST /api/v1/notifications/campaigns/{id}/send`
Executes an immediate broadcast campaign to targeted customers, checking their opt-out preferences and dispatching via the zero-cost adapter.

### `GET /api/v1/notifications/inbox`
Customer self-service in-app notification inbox.

### `POST /api/v1/notifications/inbox/{id}/read`
Marks an in-app notification as read.

### `GET /api/v1/notifications/logs`
Audit log of all dispatched messages with delivery status (`SENT`, `DELIVERED`, `SUPPRESSED_OPT_OUT`, `FAILED`) and provider reference.

---

## 8. Loyalty, Rewards & Referrals API (`/api/v1/loyalty`)

### `GET /api/v1/loyalty/tiers`
Lists all active loyalty tiers configured for the tenant with minimum points thresholds and multipliers.

### `POST /api/v1/loyalty/tiers`
Creates or updates a loyalty tier:
```json
{
  "tierCode": "GOLD",
  "tierName": "Gold Sovereign",
  "minPointsRequired": 5000,
  "pointsMultiplier": 1.50,
  "perksDescription": "1.5x Points, 10% making charge discount on gold",
  "badgeColor": "#FFD700",
  "displayOrder": 3
}
```

### `GET /api/v1/loyalty/accounts/{customerId}`
Retrieves customer's loyalty profile, current tier, points balance, points needed for next tier, and count of unscratched cards.

### `GET /api/v1/loyalty/accounts/{customerId}/ledger`
Paginated immutable points ledger statement (`page`, `size`) with balance before/after, entry type, and source references.

### `POST /api/v1/loyalty/points/adjust`
Staff manual courtesy points adjustment:
```json
{
  "customerId": "8a09b21a-45c2-...",
  "points": 100,
  "description": "Courtesy loyalty bonus for anniversary visit"
}
```

### `GET /api/v1/loyalty/catalog`
Lists active redeemable reward catalog items (`pointsCost`, category, discount value).

### `POST /api/v1/loyalty/catalog`
Creates a new reward catalog item (e.g. ₹250 chit waiver voucher, silver coin).

### `POST /api/v1/loyalty/rewards/redeem?customerId={customerId}`
Redeems customer loyalty points for a voucher:
```json
{
  "rewardCatalogId": "d345e678-..."
}
```
Returns generated voucher with code (e.g. `REW-4819-2041`) and discount value.

### `GET /api/v1/loyalty/vouchers/{customerId}`
Lists all claimed vouchers belonging to customer (`ACTIVE`, `REDEEMED`, `EXPIRED`).

### `POST /api/v1/loyalty/vouchers/consume`
Cashier counter action consuming a voucher against a store bill:
```json
{
  "voucherCode": "REW-4819-2041",
  "billReference": "BILL-INV-2026-10492"
}
```

### `GET /api/v1/loyalty/referrals/{customerId}`
Customer referral scorecard: referral code, total friends invited, qualified count, bonus points earned, and list of referees.

### `GET /api/v1/loyalty/scratch-cards/{customerId}`
Lists customer's digital scratch cards. Reward points are hidden (`0`) until scratched.

### `POST /api/v1/loyalty/scratch-cards/{cardId}/scratch?customerId={customerId}`
Interactive scratch card action: reveals reward points and credits them immediately to customer's loyalty wallet.

---

## 9. E-Commerce Catalog & Pricing Engine

### `GET /api/v1/catalog/categories`
Lists all hierarchical jewellery store categories.

### `POST /api/v1/catalog/categories`
Creates a store category:
```json
{
  "name": "Necklaces",
  "slug": "necklaces",
  "displayOrder": 1,
  "active": true
}
```

### `GET /api/v1/catalog/products`
Paginated and filtered search of the jewellery catalog:
- Query parameters: `categoryId`, `metal` (`GOLD`/`SILVER`), `purity` (`22K`/`24K`/`18K`/`999`), `search`, `page`, `size`.
- Each product in the response includes a live dynamically calculated `livePrice` breakdown evaluated against today's published bullion rate.

### `POST /api/v1/catalog/products`
Creates a jewellery item. Enforces tenant's configured `PRODUCT_LIMIT` quota (default 200 items):
```json
{
  "categoryId": "2e043fa2-...",
  "name": "Royal Heritage Temple Necklace",
  "sku": "SKU-NECK-001",
  "metal": "GOLD",
  "purity": "22K",
  "grossWeightGrams": 28.500,
  "stoneWeightGrams": 0.000,
  "netWeightGrams": 28.500,
  "makingChargeType": "PERCENTAGE",
  "makingChargeValue": 12.0,
  "stonePricePaise": 0,
  "stockQuantity": 5,
  "description": "Handcrafted 22K Lakshmi temple design with antique gold finish."
}
```

### `GET /api/v1/catalog/products/{id}/price-breakdown`
Returns real-time dynamic pricing breakdown using current live bullion rates:
```json
{
  "productId": "481a91e2-...",
  "netWeightGrams": 28.500,
  "metalRatePaisePerGram": 715000,
  "metalPricePaise": 20377500,
  "makingChargePaise": 2445300,
  "stonePricePaise": 0,
  "subtotalPaise": 22822800,
  "gstPaise": 684684,
  "totalRetailPricePaise": 23507484,
  "calculatedAt": "2026-10-11T03:50:00Z"
}
```

### `GET /api/v1/catalog/pincodes/check?pincode={pincode}`
Validates courier delivery serviceability and estimated transit days:
```json
{
  "pincode": "600001",
  "serviceable": true,
  "estimatedDeliveryDays": 2,
  "codAvailable": false
}
```

---

## 10. Orders & Bullion Logistics Engine

### `POST /api/v1/orders`
Places an omnichannel jewellery order. Atomically decrements stock, locks bullion price snapshot, and validates matured savings scheme vouchers:
```json
{
  "customerId": "8a09b21a-...",
  "customerName": "Sivasarathy V",
  "customerPhone": "9876543210",
  "shippingAddressLine1": "42, Cathedral Road",
  "shippingCity": "Chennai",
  "shippingState": "Tamil Nadu",
  "shippingPincode": "600086",
  "items": [
    {
      "productId": "481a91e2-...",
      "quantity": 1
    }
  ],
  "redemptionVoucherCode": "VOUCH-MOCK-25K",
  "paymentMethod": "SAVINGS_SCHEME_AND_ONLINE"
}
```

### `GET /api/v1/orders`
Lists orders for the tenant with optional status filter (`PLACED`, `CONFIRMED`, `PACKED`, `SHIPPED`, `DELIVERED`, `CANCELLED`).

### `GET /api/v1/orders/{id}`
Returns order details including item snapshots, savings scheme deduction breakdown, and tracking checkpoints.

### `PATCH /api/v1/orders/{id}/status`
Transitions order status:
```json
{
  "status": "CONFIRMED",
  "note": "Payment verified and gold reserved in vault"
}
```

### `POST /api/v1/orders/{id}/ship`
Dispatches order with configured `LogisticsProvider` (e.g. `MockLogisticsProvider` for zero dev cost):
```json
{
  "courierPartner": "BVC_LOGISTICS"
}
```
Generates tracking AWB (e.g. `BVC-BLR-2026-8812`), transitions order to `SHIPPED`, and records initial transit milestone.

### `GET /api/v1/orders/{id}/tracking`
Returns real-time courier tracking milestones and delivery checkpoints.

---

## 11. Physical Inventory, Tag Printing, Gift Stock & GST Invoicing (Phase 10)

### `GET /api/v1/inventory/items`
Filters inventory stock items by `branchId`, `counterLocation`, `status` (`IN_STOCK`, `RESERVED`, `SOLD`, `MELTED`), and `metal` (`GOLD`, `SILVER`, `PLATINUM`).

### `POST /api/v1/inventory/items`
Inwards a tagged jewellery stock piece:
```json
{
  "tagNo": "TAG-GLD-1001",
  "huid": "AB1234",
  "metal": "GOLD",
  "purity": "22K",
  "grossWeightGrams": 14.500,
  "stoneWeightGrams": 0.500,
  "netWeightGrams": 14.000,
  "makingChargeType": "PER_GRAM",
  "makingChargeValuePaise": 55000,
  "counterLocation": "Counter A - Bridal Display",
  "remarks": "Inwarded from master artisan"
}
```

### `GET /api/v1/inventory/scan`
Instant tag barcode / RFID / HUID lookup:
- Parameters: `tagNo=...` or `huid=...`

### `GET /api/v1/inventory/items/{id}/tag-pdf`
Generates a printable PDF barbell jewellery tag with ZXing Code128 barcode, HUID hallmark, purity, and gross/net weights.

### `GET /api/v1/inventory/items/{id}/movements`
Returns the append-only stock movement audit ledger for an item (`PURCHASE_INWARD`, `SALE_OUTWARD`, `MELTING_ISSUE`, `COUNTER_TRANSFER`).

### `GET /api/v1/gifts/items`
Lists promotional and savings scheme gift master items with current stock levels.

### `POST /api/v1/gifts/items`
Creates a gift item master definition:
```json
{
  "itemCode": "GIFT-SILVER-COIN",
  "name": "5g Pure Silver Laxmi Coin",
  "costPricePaise": 50000,
  "stockQuantity": 100,
  "minStockThreshold": 10
}
```

### `POST /api/v1/gifts/items/{id}/stock?quantity=50`
Replenishes gift stock inventory.

### `POST /api/v1/gifts/issue`
Issues a promotional/scheme gift to a customer and decrements stock:
```json
{
  "giftItemId": "uuid",
  "customerId": "uuid",
  "quantity": 1,
  "occasion": "SCHEME_ENROLMENT",
  "remarks": "Welcome incentive"
}
```

### `GET /api/v1/gifts/issues/{id}/receipt-pdf`
Generates an OpenPDF Gift Issue Handover Acknowledgement Receipt.

### `POST /api/v1/invoices`
Creates a GST Tax Invoice with gap-free sequence numbering (`INV-{BRANCH}-{FY}-{SEQ:05d}`), state-based GST calculation (Intra-State: CGST 1.5% + SGST 1.5% vs Inter-State: IGST 3.0%), Old Gold trade-in deduction, and scheme voucher redemption:
```json
{
  "customerId": "uuid",
  "customerName": "Kavitha Sundaram",
  "customerPhone": "9840123456",
  "customerAddress": "42 Cathedral Rd, Chennai",
  "customerStateCode": "33",
  "items": [
    {
      "stockItemId": "uuid",
      "tagNo": "TAG-GLD-1001",
      "itemDescription": "22K Traditional Haram",
      "hsnCode": "7113",
      "metal": "GOLD",
      "purity": "22K",
      "grossWeightGrams": 24.500,
      "netWeightGrams": 24.500,
      "ratePaisePerGram": 715000,
      "makingChargePaise": 1400000
    }
  ],
  "oldGoldItems": [
    {
      "itemDescription": "Old 22K Broken Chain",
      "grossWeightGrams": 5.000,
      "purityAssessed": "22K",
      "meltingLossPercent": 2.0,
      "buyRatePaisePerGram": 680000
    }
  ],
  "redemptionVoucherCode": "VOUCH-GST-20K",
  "loyaltyPointsRedeemed": 500
}
```

### `GET /api/v1/invoices/{id}`
Returns full invoice breakdown including line items, old gold trade-in appraisals, tax splits, and payment entries.

### `GET /api/v1/invoices/{id}/pdf`
Downloads an official OpenPDF GST Tax Invoice with business GSTIN, customer details, HSN breakdown, tax breakdown, and IRN / QR code placeholder.

### `POST /api/v1/invoices/{id}/credit-note`
Issues a credit note for customer return, exchange, or billing adjustment:
```json
{
  "reason": "CUSTOMER_RETURN",
  "refundAmountPaise": 18500000,
  "refundMode": "STORE_CREDIT_VOUCHER",
  "notes": "Returned within 48h policy"
}
```

---

## 12. Executive Analytics, AI Insights & 32+ Report Library (Phase 11)

### `GET /api/v1/analytics/dashboard/kpis`
Fetches executive metrics: today/MTD/YTD collections, active chit enrolments, new enrolments, showroom retail sales, online orders, Digi gold/silver volume, overdue amount, scheme liability, and cash position.

### `GET /api/v1/analytics/dashboard/trends`
Returns 30-day chronological daily collection trends, metal sales distribution (22K, 24K, Silver, Platinum), and payment mode split (UPI, Cash, Card, Net Banking, Vouchers).

### `GET /api/v1/analytics/dashboard/forecast`
Statistical 30-day forecasting: expected collection inflow with confidence score (94%), expected chit maturities count, maturity gold demand (grams), maturity cash demand, and seasonal demand commentary.

### `GET /api/v1/analytics/dashboard/insights`
Returns actionable AI growth recommendations from `InsightsProvider` (Rule-Based ₹0 cost or optional Ollama local LLM with strict non-PII guarantee):
```json
[
  {
    "id": "INSIGHT-MATURITY-...",
    "category": "SCHEMES",
    "title": "Upcoming Savings Scheme Maturities",
    "description": "6 savings schemes mature within the next 30 days. Estimated redemption demand is ₹6.6 Lakhs. Prepare showcase inventory.",
    "evidenceMetrics": {
      "maturingCount": 6,
      "windowDays": 30,
      "estimatedCashDemandPaise": 66000000
    },
    "priority": "HIGH",
    "actionType": "PREPARE_STOCK",
    "actionPayload": {
      "targetMetal": "GOLD",
      "recommendedWeightGrams": 75.0,
      "targetRoute": "/inventory"
    }
  }
]
```

### `GET /api/v1/analytics/customer-dashboard`
Returns customer 360° financial overview: total gold accumulated across schemes and Digi Gold, total savings balance, Digi Gold/Silver vault grams and valuation, loyalty points, active orders, and upcoming dues calendar.

### `GET /api/v1/reports`
Lists all 39 registered reports with titles, categories (`SCHEMES`, `DIGI_GOLD`, `SALES`, `INVENTORY`, `FINANCE`, `CUSTOMERS`), column definitions, and descriptions.

### `POST /api/v1/reports/{code}/run`
Executes report query with optional date range, branch, and status filters:
```json
{
  "startDate": "2026-09-01",
  "endDate": "2026-10-11",
  "status": "ACTIVE"
}
```

### `GET /api/v1/reports/{code}/export/pdf`
Generates and downloads an OpenPDF report document with company header, table layout, alternating row styles, and formatted currencies/weights.

### `GET /api/v1/reports/{code}/export/csv`
Downloads comma-separated values (CSV) export for spreadsheet analysis.

### `GET /api/v1/reports/schedules` & `POST /api/v1/reports/schedules`
Manages automated daily, weekly, or monthly report delivery via email.

---

## 13. Support Ticketing, Knowledge Base FAQs, Multi-Tenant Health & DPDP Act Privacy (Phase 12)

### `GET /api/v1/support/tickets`
Fetches a paginated list of support tickets for the tenant.
- Query parameters:
  - `status` (optional): `OPEN`, `IN_PROGRESS`, `WAITING_ON_CUSTOMER`, `RESOLVED`, `CLOSED`
  - `page` (default 0), `size` (default 20)

### `POST /api/v1/support/tickets`
Creates a support ticket with automated SLA timer calculation based on priority:
- `URGENT`: 4 hours SLA
- `HIGH`: 8 hours SLA
- `MEDIUM`: 24 hours SLA
- `LOW`: 48 hours SLA

```json
{
  "customerId": "8a09b21a-...",
  "customerName": "Sivasarathy V",
  "customerPhone": "9876543210",
  "category": "PAYMENTS",
  "priority": "URGENT",
  "subject": "UPI debited but chit instalment receipt not generated",
  "description": "Paid ₹5,000 for Swarna 11 month chit instalment 4 via PhonePe. Bank debited but app still shows pending."
}
```

### `GET /api/v1/support/tickets/{id}`
Returns complete ticket details and full conversation message thread.

### `POST /api/v1/support/tickets/{id}/messages`
Appends a conversation message to the ticket thread:
- Query parameters: `senderType` (`STAFF` or `CUSTOMER`), `senderName`, `senderId`
```json
{
  "message": "Payment verified via bank gateway reference. Chit passbook ledger has been updated."
}
```

### `PUT /api/v1/support/tickets/{id}/status?status={status}`
Updates ticket lifecycle status (e.g. `IN_PROGRESS` -> `RESOLVED`).

### `POST /api/v1/support/tickets/{id}/rate?rating={1-5}`
Allows the customer to submit a CSAT (Customer Satisfaction) star rating upon resolution.

### `GET /api/v1/support/faqs`
Retrieves in-app help knowledge base FAQs for customer Flutter apps and web portal:
- Query parameters: `category` (optional)

### `POST /api/v1/support/faqs`
Admin creates a new FAQ entry:
```json
{
  "category": "SCHEME_PASSBOOK",
  "question": "How do I redeem my matured savings chit?",
  "answer": "Once all 11 monthly instalments are completed, navigate to the Redeem tab in the Aurum app or visit your flagship branch to select your favourite jewellery piece.",
  "displayOrder": 1
}
```

### `DELETE /api/v1/support/faqs/{id}`
Soft deletes or removes an in-app FAQ entry.

### `POST /api/v1/support/privacy/requests`
Submits a customer privacy data request under the **Digital Personal Data Protection (DPDP) Act 2023** and GDPR:
- Request types: `EXPORT_DATA` (Right to Portability) or `DELETE_ACCOUNT` (Right to Erasure)
```json
{
  "customerId": "8a09b21a-...",
  "requestType": "EXPORT_DATA",
  "reason": "Personal records archiving"
}
```

### `GET /api/v1/support/privacy/requests`
Lists privacy and data export requests for compliance auditing.

### `POST /api/v1/support/privacy/requests/{id}/process?approved=true`
Processes the privacy data request: generates export JSON dump or approves account erasure.

### `GET /api/v1/super-admin/tenants/health`
Super Admin multi-tenant operational telemetry endpoint:
Returns platform-wide metrics across all jeweller instances:
- Tenant metadata: ID, Code, Name, Plan (`ENTERPRISE`, `PRO`, `STARTER`), Status
- Activity telemetry: Total customers, active chit passbooks, invoice volume, gross revenue in paise
- Support health: Open tickets count, urgent tickets count, SLA compliance percentage
- Quota tracking: Catalog product count, catalog quota limit, quota utilization %
- Feature adoption: Enabled feature flags list
- Last observed activity timestamp








