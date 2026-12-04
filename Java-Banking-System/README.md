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

PINs are SHA-256 hashed before storage. Plaintext PINs are not stored in the database or transaction ledger. Card numbers are encrypted at rest with AES-256-GCM; a keyed HMAC-SHA256 fingerprint is used for lookup, and the transaction ledger/API display only masked card numbers. SHA-256 is used because the assessment explicitly requires it; a real payment system needs payment-industry-approved PIN handling and HSM-backed controls.


## Card-number encryption keys (PowerShell)

The backend requires two independent, Base64-encoded 32-byte keys for AES-256-GCM card encryption and HMAC-SHA256 card lookup.

Generate the keys in the same PowerShell window used to run the backend. Never commit these keys or share them.

```powershell
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()

$aesKey = New-Object byte[] 32
$hmacKey = New-Object byte[] 32

$rng.GetBytes($aesKey)
$rng.GetBytes($hmacKey)

$env:CARD_ENCRYPTION_KEY = [Convert]::ToBase64String($aesKey)
$env:CARD_LOOKUP_KEY = [Convert]::ToBase64String($hmacKey)

$rng.Dispose()
```

For this local demo, generate fresh keys before each application start. The H2 database is in memory and resets when the application restarts.

A persistent database must reuse the same securely managed keys. Losing the keys makes previously encrypted card numbers unreadable.


### Card-number encryption keys (Linux / macOS)

Generate two independent Base64-encoded 32-byte keys in the same terminal session used to run the backend.

```bash
export CARD_ENCRYPTION_KEY="$(openssl rand -base64 32)"
export CARD_LOOKUP_KEY="$(openssl rand -base64 32)"
```

Verify that both environment variables are set without displaying their values:

```bash
test -n "$CARD_ENCRYPTION_KEY" && echo "Encryption key configured"
test -n "$CARD_LOOKUP_KEY" && echo "Lookup key configured"
```

Generate the keys and run the backend commands in the same terminal session. The environment variables are session-specific and will not automatically carry over to a new terminal.
Never commit, print, or share these keys. For this in-memory H2 demo, generate fresh keys before each application start. A persistent database must reuse the original securely managed keys.


### Run the backend (Windows PowerShell)

Run these commands from the repository root, after generating the encryption keys:

Navigate to the backend directory:

```powershell
cd .\Java-Banking-System\backend
```

Run the automated tests:

```powershell
.\mvnw.cmd clean test
```

If all tests pass, start the backend:

```powershell
.\mvnw.cmd spring-boot:run
```

The backend will be available at `http://localhost:8081`.

### Run the backend (Linux / macOS)

Run these commands from the repository root after generating the encryption keys. Keep the same terminal session open so the backend can access the environment variables.

Navigate to the backend directory:

```bash
cd Java-Banking-System/backend
```

Run the automated tests:

```bash
./mvnw clean test
```

If all tests pass, start the backend:

```bash
./mvnw spring-boot:run
```

The backend will be available at `http://localhost:8081`.


## Run the React frontend (second PowerShell window)

```powershell
cd Java-Banking-System\frontend
npm install
npm run dev
```

Open `http://localhost:5173`. Select Customer or Super Admin. The UI uses the demo credentials above and calls the Spring Boot REST API through the Vite development proxy at `http://localhost:8081`.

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
Invoke-RestMethod -Uri http://localhost:8081/transaction -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Successful top-up through System 1 (admin API access):

```powershell
$body = @{ card_number='4123456789012345'; pin='1234'; amount=250; type='topup' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8081/transaction -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Unsupported card range (must be declined by System 1 with code `62`):

```powershell
$body = @{ card_number='5123456789012345'; pin='1234'; amount=10; type='withdraw' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8081/transaction -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Invalid PIN:

```powershell
$body = @{ card_number='4123456789012345'; pin='9999'; amount=10; type='withdraw' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8081/transaction -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Direct System 2 endpoint (admin-only):

```powershell
$body = @{ card_number='4123456789012345'; pin='1234'; amount=10; type='topup' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8081/process -Method Post -Headers $adminHeaders -ContentType 'application/json' -Body $body
```

Admin transaction monitoring:

```powershell
Invoke-RestMethod -Uri http://localhost:8081/api/admin/transactions -Headers $adminHeaders
```

Customer dashboard and own-card top-up API:

```powershell
Invoke-RestMethod -Uri http://localhost:8081/api/customer/dashboard -Headers $customerHeaders
$topUp = @{ amount=100; pin='1234' } | ConvertTo-Json
Invoke-RestMethod -Uri http://localhost:8081/api/customer/topup -Method Post -Headers $customerHeaders -ContentType 'application/json' -Body $topUp
```

## API examples (cURL)

Import `docs/PayTabs-Banking.postman_collection.json` into Postman for ready-to-run requests. The collection uses the local demo credentials and `http://localhost:8081` by default.

Successful withdrawal:

```bash
curl -u 'admin:Admin@12345' -H 'Content-Type: application/json' \
  -d '{"card_number":"4123456789012345","pin":"1234","amount":100,"type":"withdraw"}' \
  http://localhost:8081/transaction
```

Successful top-up:

```bash
curl -u 'admin:Admin@12345' -H 'Content-Type: application/json' \
  -d '{"card_number":"4123456789012345","pin":"1234","amount":250,"type":"topup"}' \
  http://localhost:8081/transaction
```

Invalid PIN (expected response code `06`):

```bash
curl -u 'admin:Admin@12345' -H 'Content-Type: application/json' \
  -d '{"card_number":"4123456789012345","pin":"9999","amount":10,"type":"withdraw"}' \
  http://localhost:8081/transaction
```

Insufficient balance (expected response code `51`):

```bash
curl -u 'admin:Admin@12345' -H 'Content-Type: application/json' \
  -d '{"card_number":"4123456789012345","pin":"1234","amount":999999,"type":"withdraw"}' \
  http://localhost:8081/transaction
```

Unsupported card range (expected response code `62`):

```bash
curl -u 'admin:Admin@12345' -H 'Content-Type: application/json' \
  -d '{"card_number":"5123456789012345","pin":"1234","amount":10,"type":"withdraw"}' \
  http://localhost:8081/transaction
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

- [x] Successful withdrawal with valid card/PIN
- [x] Successful top-up with valid card/PIN
- [x] Invalid PIN
- [x] Insufficient balance on withdrawal
- [x] Unsupported card range (does not begin with `4`)
- [x] Super Admin transaction visibility
- [x] Customer dashboard and own-card top-up
- [x] React frontend production build

Automated tests: 18 passed, 0 failures, 0 errors, 0 skipped.

Manual API and UI verification was performed locally. The H2 database is in memory and resets when the backend restarts.

## POC limitations

This is an educational proof of concept, not production payment software. It uses H2 in-memory storage, fixed demo accounts, HTTP Basic authentication, and a single Spring Boot process with separate gateway/core service boundaries. No real card data or real funds are processed.
