
# PayTabs - Transaction Processing Engine

## 1. Project Overview

A simplified payment transaction processing engine developed using Go (Golang).

The application simulates a payment switch authorization system that processes card transactions, validates card credentials, manages balances and maintains transaction history.

## 2. Technology Stack

- Language: Go
- Backend: Go standard library (net/http)
- Storage: In-memory HashMap
- Security: SHA-256 PIN hashing
- API Testing: PowerShell / cURL
- Testing: Go testing package

## 3. Project Structure

```text
Golang-Transaction-Engine/
│
├── main.go
├── go.mod
├── handlers/
│   ├── card.go
│   └── transaction.go
├── models/
│   ├── card.go
│   └── transaction.go
├── services/
│   ├── card_service.go
│   ├── transaction_service.go
│   └── transaction_service_test.go
├── storage/
│   └── memory.go
└── README.md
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
git clone YOUR_GITHUB_REPOSITORY_URL
```

Navigate into the project:

```bash
cd Golang-Transaction-Engine
```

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

- Successful withdrawal.
- Successful top-up.
- Invalid PIN.
- Insufficient balance.
- Invalid card.
- Invalid transaction type.
- Blocked card.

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
