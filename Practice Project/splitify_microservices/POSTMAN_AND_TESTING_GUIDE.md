# Splitify Multi-User & Postman Testing Guide

Base URL (via API Gateway): `http://localhost:8080/api`
Frontend URL: `http://localhost:5173` (Vite dev) or `http://localhost:3000` (Docker)

---

## 1. End-to-End Multi-User Browser Workflow (Akash, Rahul, Amit)

1. **Register 3 independent accounts** (`/login` -> Register tab):
   - **Akash**: `akash@example.com` / `password123`
   - **Rahul**: `rahul@example.com` / `password123`
   - **Amit**: `amit@example.com` / `password123`
2. **Log in as Akash** (Browser 1):
   - Create group **Goa Trip**.
   - Open **Goa Trip** -> **Members** tab:
     - Search for `rahul@example.com` and click **Add to group** (or invite via email).
     - Invite `amit@example.com` via **Invite member by email / Gmail link** and copy the `/invite/<token>` link.
3. **Log in as Amit** (Incognito / Browser 2):
   - Open the `/invite/<token>` link -> Click **Accept & Join Group**.
   - Amit is redirected to **Goa Trip** and sees the group on his dashboard.
4. **Add Expenses from Multiple Users**:
   - **Akash** adds `Hotel` (`₹3000`, `EQUAL`, shared by Akash, Rahul, Amit).
   - **Rahul** (in another browser/incognito) opens **Goa Trip**, adds `Food` (`₹1500`, `EQUAL`, shared by all 3).
   - **Amit** refreshes **Goa Trip**, adds `Travel` (`₹900`, `EQUAL`, shared by all 3).
5. **Verify Balances & Notifications**:
   - All 3 users see:
     - Total Group Spend: `₹5,400.00`
     - Akash: Paid `₹3,000`, Share `₹1,800`, Net `+₹1,200` (gets back)
     - Rahul: Paid `₹1,500`, Share `₹1,800`, Net `-₹300` (owes)
     - Amit: Paid `₹900`, Share `₹1,800`, Net `-₹900` (owes)
   - Click the **Notification Bell** in the navbar to view in-app notifications, mark as read, and jump to the group.

---

## 2. Postman API Testing

> **Header required for all endpoints except `/api/auth/**` and `GET /api/groups/invites/{token}`:**
> `Authorization: Bearer <JWT_TOKEN>`

### A. Register & Login
- `POST /api/auth/register`
  ```json
  {
    "name": "Akash",
    "email": "akash@example.com",
    "phone": "9999999999",
    "password": "password123"
  }
  ```
- `POST /api/auth/login`
  ```json
  {
    "email": "akash@example.com",
    "password": "password123"
  }
  ```

### B. Create Group & Invite/Add Members
- `POST /api/groups`
  ```json
  {
    "name": "Goa Trip",
    "description": "Beach weekend"
  }
  ```
- `GET /api/users/search?query=rahul`
- `POST /api/groups/1/members`
  ```json
  { "userId": 2 }
  ```
- `POST /api/groups/1/invites`
  ```json
  { "email": "amit@example.com" }
  ```
- `POST /api/groups/invites/<TOKEN>/accept` (with Amit's JWT `Authorization: Bearer <AMIT_TOKEN>`)

### C. Create Expenses (All 4 Split Types)
- `POST /api/expenses` (**EQUAL** — as Akash):
  ```json
  {
    "groupId": 1,
    "paidBy": 1,
    "description": "Hotel",
    "category": "Hotel",
    "expenseDate": "2026-12-14",
    "notes": "2 nights stay",
    "totalAmount": 3000.00,
    "splitType": "EQUAL",
    "splits": [
      { "userId": 1 },
      { "userId": 2 },
      { "userId": 3 }
    ]
  }
  ```
- `POST /api/expenses` (**SHARES**):
  ```json
  {
    "groupId": 1,
    "paidBy": 2,
    "description": "Cab",
    "category": "Travel",
    "totalAmount": 1000.00,
    "splitType": "SHARES",
    "splits": [
      { "userId": 1, "value": 2 },
      { "userId": 2, "value": 1 },
      { "userId": 3, "value": 1 }
    ]
  }
  ```
- `PUT /api/expenses/1` (Edit expense)
- `DELETE /api/expenses/1` (Delete expense)

### D. Balances, Settlements, Reminders & Notifications
- `GET /api/balances/group/1`
- `GET /api/balances/group/1/simplified`
- `POST /api/settlements`
  ```json
  { "groupId": 1, "paidBy": 3, "paidTo": 1, "amount": 900.00 }
  ```
- `POST /api/settlements/remind`
  ```json
  { "groupId": 1, "toUserId": 2, "amount": 300.00 }
  ```
- `GET /api/notifications`
- `GET /api/notifications/unread-count`
- `PUT /api/notifications/1/read`
- `PUT /api/notifications/read-all`
