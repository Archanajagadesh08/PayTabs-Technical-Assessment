# PayTabs Java Banking System POC

A Spring Boot + React proof of concept implementing two logical banking systems, Visa-range routing, SHA-256 PIN verification, H2 in-memory storage, and role-based transaction views.

## Architecture

- **System 1 — Transaction Gateway:** `POST /transaction`; validates the request and routes only card numbers beginning with `4`.
- **System 2 — Core Banking:** `POST /process`; checks card status and SHA-256 PIN, checks balances, and performs withdrawals/top-ups.
- **Super Admin:** reads all transaction records at `GET /api/admin/transactions`.
- **Customer:** reads their own card and history at `GET /api/customer/dashboard`, and submits top-ups at `POST /api/customer/topup`.

System 1 delegates to the System 2 service boundary inside the same Spring Boot process for this single-host POC. System 2 is also exposed as the requested `/process` REST endpoint.

## Requirements

- Java 21 or newer (the project was generated for Java 21; JDK 23 is compatible)
- Maven Wrapper (included by Spring Initializr)
- Node.js 20.19+ (Node 24 recommended) and npm

## Demo credentials

| Role | Username | Password |
|---|---|---|
| Super Admin | `admin` | `Admin@12345` |
| Customer | `customer` | `Customer@12345` |

These credentials are for the local demonstration only. Change them before any non-demo deployment. HTTP Basic authentication is used for simplicity in this POC; a production implementation should use an appropriate identity provider and session/token strategy.

## Seeded demo cards

| Card number | Cardholder | Demo PIN | Starting balance |
|---|---|---:|---:|
| `4123456789012345` | Olivia Carter | `1234` | 1500.00 |
| `4123456789012346` | Ethan Davis | `5678` | 850.00 |

PINs are SHA-256 hashed before storage. Plaintext PINs are not stored in the database or transaction ledger. SHA-256 is used because the assessment explicitly requires it; a real payment system needs payment-industry-approved PIN handling and HSM-backed controls.

## Run the backend (PowerShell)

```powershell
cd Java-Banking-System\backend
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Backend URL: `http://localhost:8080`  
Health endpoint: `GET http://localhost:8080/api/health`

H2 console (development only): `http://localhost:8080/h2-console`  
JDBC URL: `jdbc:h2:mem:paytabsbank` · User: `sa` · Password: (blank)

The database is in memory and resets when the application restarts.

## Run the React frontend (second PowerShell window)

```powershell
cd Java-Banking-System\frontend
npm install
npm run dev
```

Open `http://localhost:5173`. Select Customer or Super Admin. The UI uses the demo credentials above and calls the Spring Boot REST API through the Vite development proxy.

## API examples (PowerShell)

Create headers for the two demo roles:

```powershell
$adminPair = 'admin:Admin@12345'
$adminBasic = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes($adminPair))
$adminHeaders = @{ Authorization = "Basic $adminBasic" }

$customerPair = 'customer:Customer@12345'
$customerBasic = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes($customerPair))
$customerHeaders = @{ Authorization = "Basic $customerBasic" }
```

Successful withdrawal through System 1 (admin API access):

```powershell
$body = @{ card_number='4123456789012345'; pin='1234'; amount=100; type='withdraw' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8080/transaction -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Successful top-up through System 1 (admin API access):

```powershell
$body = @{ card_number='4123456789012345'; pin='1234'; amount=250; type='topup' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8080/transaction -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Unsupported card range (must be declined by System 1 with code `62`):

```powershell
$body = @{ card_number='5123456789012345'; pin='1234'; amount=10; type='withdraw' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8080/transaction -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Invalid PIN:

```powershell
$body = @{ card_number='4123456789012345'; pin='9999'; amount=10; type='withdraw' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8080/transaction -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Direct System 2 endpoint (admin-only):

```powershell
$body = @{ card_number='4123456789012345'; pin='1234'; amount=10; type='topup' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8080/process -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Admin transaction monitoring:

```powershell
Invoke-RestMethod -Uri http://localhost:8080/api/admin/transactions -Headers $adminHeaders
```

Customer dashboard and own-card top-up API:

```powershell
Invoke-RestMethod -Uri http://localhost:8080/api/customer/dashboard -Headers $customerHeaders
$topUp = @{ amount=100; pin='1234' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8080/api/customer/topup -Method Post -Headers $customerHeaders -ContentType 'application/json' -Body $topUp
```

## Response codes

| Code | Meaning |
|---|---|
| `00` | Approved |
| `05` | Invalid/inactive card |
| `06` | Invalid PIN |
| `12` | Invalid request or transaction type |
| `51` | Insufficient balance |
| `62` | Card range not supported by gateway |

Business declines are returned as JSON with `success: false` and persisted as `DECLINED` transaction records. Bean-validation failures return HTTP 400.

## Test checklist

- [ ] Successful withdrawal with valid card/PIN
- [ ] Successful top-up with valid card/PIN
- [ ] Invalid card number
- [ ] Invalid PIN
- [ ] Insufficient balance on withdrawal
- [ ] Unsupported card range (does not begin with `4`)
- [ ] Super Admin sees all transaction rows
- [ ] Customer sees only their own balance/history and can top up
- [ ] Invalid amount and invalid transaction type are rejected

Unit tests cover SHA-256 PIN hashing and gateway card-range routing. Run `.\mvnw.cmd clean test` from the backend directory, then run the API/UI checklist for end-to-end verification.

## POC limitations

This is an educational proof of concept, not production payment software. It uses H2 in-memory storage, fixed demo accounts, HTTP Basic authentication, and a single Spring Boot process with separate gateway/core service boundaries. No real card data or real funds are processed.
