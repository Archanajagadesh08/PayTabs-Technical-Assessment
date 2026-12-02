
# PayTabs - Transaction Processing Engine

## 1. Project Overview

A simplified payment transaction processing engine developed using Go (Golang).

The application simulates a payment switch authorization system that processes card transactions, validates card credentials, manages balances and maintains transaction history.

## 2. Technology Stack

- Language: Go
- Backend: Go standard library (net/http)
- Storage: In-memory HashMap
- Security: SHA-256 PIN hashing
- API Testing: cURL / Postman / PowerShell
- Testing: Go testing package

## 3. Project Structure

```text
Golang-Transaction-Engine/
├── main.go
├── go.mod
├── README.md
├── handlers/
├── models/
├── services/
├── storage/
└── postman/
```

## 4. Features

- In-memory card storage.
- Card validation.
- ACTIVE / BLOCKED card status validation.
- SHA-256 PIN hashing.
- Withdrawal transactions.
- Top-up transactions.
- Insufficient balance validation.
- Transaction history.
- Unique transaction identifiers.
- Transaction timestamps.
- Failed transaction logging.
- Thread-safe in-memory storage.

## 5. Sample Card Details

| Field | Value |
|---|---|
| Card Number | 4123456789012345 |
| Card Holder | John Doe |
| PIN | 1234 |
| Initial Balance | 1000 |
| Status | ACTIVE |

A second sample card is also initialized in main.go.

PIN values are hashed before storage and are never included in API responses.

## 6. Installation

### Prerequisites

- Go installed on the system.
- PowerShell, Command Prompt or terminal.

Check Go installation:

```bash
go version
```

### Clone the repository

```bash
git clone https://github.com/Archanajagadesh08/PayTabs-Technical-Assessment.git
cd PayTabs-Technical-Assessment/Golang-Transaction-Engine
```

Navigate into the project:


### Initialize dependencies

```bash
go mod tidy
```

## 7. Running the Application

Start the server:

```bash
go run .
```

Server address:

```text
http://localhost:8080
```

## 8. API Documentation

Base URL: `http://localhost:8080`

### A. Process Transaction

Endpoint:

```http
POST /api/transaction
```

Example request:

```json
{
  "cardNumber": "4123456789012345",
  "pin": "1234",
  "type": "withdraw",
  "amount": 200
}
```

Successful response:

```json
{
  "status": "SUCCESS",
  "respCode": "00",
  "message": "Transaction processed successfully",
  "balance": 800
}
```

Supported transaction types:

- withdraw
- topup

### B. Get Card Balance

Endpoint:

```http
GET /api/card/balance/{cardNumber}
```

Example:

```http
GET /api/card/balance/4123456789012345
```

### C. Get Transaction History

Endpoint:

```http
GET /api/card/transactions/{cardNumber}
```

Example:

```http
GET /api/card/transactions/4123456789012345
```

### D. cURL Examples

The following examples use `curl`. On Windows PowerShell, call `curl.exe` to use the native cURL executable rather than the `Invoke-WebRequest` alias.

Successful withdrawal:

```bash
curl -X POST http://localhost:8080/api/transaction \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"4123456789012345","pin":"1234","type":"withdraw","amount":200}'
```

Successful top-up:

```bash
curl -X POST http://localhost:8080/api/transaction \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"4123456789012345","pin":"1234","type":"topup","amount":500}'
```

Invalid PIN (response code `06`):

```bash
curl -X POST http://localhost:8080/api/transaction \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"4123456789012345","pin":"9999","type":"withdraw","amount":100}'
```

Invalid card (response code `05`):

```bash
curl -X POST http://localhost:8080/api/transaction \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"4999999999999999","pin":"1234","type":"withdraw","amount":100}'
```

Insufficient balance (response code `99`):

```bash
curl -X POST http://localhost:8080/api/transaction \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"4123456789012345","pin":"1234","type":"withdraw","amount":99999}'
```

Invalid amount or transaction type (response code `12`):

```bash
curl -X POST http://localhost:8080/api/transaction \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"4123456789012345","pin":"1234","type":"transfer","amount":100}'
```

Get balance:

```bash
curl http://localhost:8080/api/card/balance/4123456789012345
```

Get transaction history:

```bash
curl http://localhost:8080/api/card/transactions/4123456789012345
```

### E. Postman

Import `postman/PayTabs-Transaction-Engine.postman_collection.json` into Postman. The collection contains requests for successful withdrawal and top-up, invalid PIN, invalid card, insufficient balance, invalid transaction details, balance lookup, and transaction history. Set the `baseUrl` collection variable to `http://localhost:8080` when running locally.

## 9. Response Codes

| Response Code | Description |
|---|---|
| 00 | Successful transaction |
| 05 | Invalid or blocked card |
| 06 | Invalid PIN |
| 12 | Invalid request |
| 99 | Insufficient balance |
| 96 | Other processing error |

## 10. Security

- PINs are hashed using SHA-256.
- Plaintext PINs are never stored.
- PINs are never logged.
- PIN hashes are excluded from JSON card responses.
- Card status is validated before processing.
- Shared in-memory storage is protected using read/write mutexes.

Note: SHA-256 is implemented as explicitly required by the assessment. This is a demonstration POC, not a production banking security implementation.

## 11. Testing

Run all tests:

```bash
go test ./...
```

Run detailed tests:

```bash
go test -v ./...
```

Run static analysis:

```bash
go vet ./...
```

The automated test suite covers:

- Successful withdrawal and top-up.
- A withdrawal that reduces the balance to exactly zero (the JSON response must still include `balance: 0`).
- Invalid PIN, invalid card, and blocked card.
- Insufficient balance without changing the stored balance.
- Missing required fields, invalid amount, and invalid transaction type (response code `12`).
- Rejection of malformed or trailing JSON values.
- Recording of failed transaction attempts.

## 12. Storage Information

The application uses in-memory storage.

Card details, balances and transaction history are maintained during application execution.

Data is reset when the application restarts.

## 13. Future Enhancements

- Persistent database integration.
- Enhanced authentication and authorization.
- Additional transaction types.
- Improved monitoring and logging.
- Production-grade PIN hashing.
