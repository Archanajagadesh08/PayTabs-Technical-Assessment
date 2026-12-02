package handlers

import (
	"bytes"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"

	"paytabs-transaction-engine/services"
	"paytabs-transaction-engine/storage"
)

func newTestTransactionHandler(t *testing.T, initialBalance float64) (*TransactionHandler, *storage.MemoryStore) {
	t.Helper()

	store := storage.NewMemoryStore()
	cardService := services.NewCardService(store)
	if err := cardService.AddCard("4123456789012345", "John Doe", "1234", initialBalance); err != nil {
		t.Fatalf("add test card: %v", err)
	}

	transactionService := services.NewTransactionService(store, cardService)
	return NewTransactionHandler(transactionService), store
}

func performTransactionRequest(handler *TransactionHandler, body string) (*httptest.ResponseRecorder, APIResponse) {
	recorder := httptest.NewRecorder()
	request := httptest.NewRequest(http.MethodPost, "/api/transaction", bytes.NewBufferString(body))
	request.Header.Set("Content-Type", "application/json")
	handler.HandleTransaction(recorder, request)

	var response APIResponse
	_ = json.Unmarshal(recorder.Body.Bytes(), &response)
	return recorder, response
}

func TestHandleTransactionIncludesZeroBalance(t *testing.T) {
	handler, _ := newTestTransactionHandler(t, 100)
	body := `{"cardNumber":"4123456789012345","pin":"1234","type":"withdraw","amount":100}`

	recorder, response := performTransactionRequest(handler, body)
	if recorder.Code != http.StatusOK {
		t.Fatalf("expected HTTP 200, got %d: %s", recorder.Code, recorder.Body.String())
	}
	if response.RespCode != "00" || response.Status != "SUCCESS" {
		t.Fatalf("expected successful response, got %+v", response)
	}
	if response.Balance == nil {
		t.Fatal("expected balance field to be present when the resulting balance is zero")
	}
	if *response.Balance != 0 {
		t.Fatalf("expected zero balance, got %.2f", *response.Balance)
	}
}

func TestHandleTransactionValidationReturnsCode12(t *testing.T) {
	tests := []struct {
		name string
		body string
	}{
		{
			name: "missing card number",
			body: `{"pin":"1234","type":"withdraw","amount":10}`,
		},
		{
			name: "missing PIN",
			body: `{"cardNumber":"4123456789012345","type":"withdraw","amount":10}`,
		},
		{
			name: "zero amount",
			body: `{"cardNumber":"4123456789012345","pin":"1234","type":"withdraw","amount":0}`,
		},
		{
			name: "negative amount",
			body: `{"cardNumber":"4123456789012345","pin":"1234","type":"withdraw","amount":-10}`,
		},
		{
			name: "unsupported transaction type",
			body: `{"cardNumber":"4123456789012345","pin":"1234","type":"transfer","amount":10}`,
		},
	}

	for _, test := range tests {
		t.Run(test.name, func(t *testing.T) {
			handler, _ := newTestTransactionHandler(t, 100)
			recorder, response := performTransactionRequest(handler, test.body)
			if recorder.Code != http.StatusBadRequest {
				t.Fatalf("expected HTTP 400, got %d", recorder.Code)
			}
			if response.RespCode != "12" || response.Status != "FAILED" {
				t.Fatalf("expected validation response code 12, got %+v", response)
			}
		})
	}
}

func TestHandleTransactionDeclineResponseCodes(t *testing.T) {
	tests := []struct {
		name           string
		cardNumber     string
		pin            string
		amount         float64
		typeName       string
		expectedCode   string
		expectedStatus int
	}{
		{name: "invalid card", cardNumber: "4999999999999999", pin: "1234", amount: 10, typeName: "withdraw", expectedCode: "05", expectedStatus: http.StatusNotFound},
		{name: "invalid PIN", cardNumber: "4123456789012345", pin: "9999", amount: 10, typeName: "withdraw", expectedCode: "06", expectedStatus: http.StatusUnauthorized},
		{name: "insufficient balance", cardNumber: "4123456789012345", pin: "1234", amount: 101, typeName: "withdraw", expectedCode: "99", expectedStatus: http.StatusConflict},
	}

	for _, test := range tests {
		t.Run(test.name, func(t *testing.T) {
			handler, store := newTestTransactionHandler(t, 100)
			bodyBytes, _ := json.Marshal(TransactionRequest{
				CardNumber: test.cardNumber,
				PIN:        test.pin,
				Type:       test.typeName,
				Amount:     test.amount,
			})
			recorder, response := performTransactionRequest(handler, string(bodyBytes))
			if recorder.Code != test.expectedStatus {
				t.Fatalf("expected HTTP %d, got %d", test.expectedStatus, recorder.Code)
			}
			if response.RespCode != test.expectedCode || response.Status != "FAILED" {
				t.Fatalf("expected response code %s, got %+v", test.expectedCode, response)
			}
			if got := len(store.Transactions); got != 1 {
				t.Fatalf("expected failed attempt to be recorded, got %d history records", got)
			}
		})
	}
}

func TestHandleTransactionRejectsTrailingJSON(t *testing.T) {
	handler, _ := newTestTransactionHandler(t, 100)
	body := `{"cardNumber":"4123456789012345","pin":"1234","type":"withdraw","amount":10} {"second":true}`

	recorder, response := performTransactionRequest(handler, body)
	if recorder.Code != http.StatusBadRequest || response.RespCode != "12" {
		t.Fatalf("expected malformed trailing JSON to return HTTP 400/code 12, got HTTP %d response %+v", recorder.Code, response)
	}
}

func TestHandleTransactionBlockedCardReturnsCode05(t *testing.T) {
	handler, store := newTestTransactionHandler(t, 100)
	store.Mu.Lock()
	store.Cards["4123456789012345"].Status = "BLOCKED"
	store.Mu.Unlock()

	body := `{"cardNumber":"4123456789012345","pin":"1234","type":"withdraw","amount":10}`
	recorder, response := performTransactionRequest(handler, body)
	if recorder.Code != http.StatusNotFound {
		t.Fatalf("expected HTTP 404, got %d", recorder.Code)
	}
	if response.RespCode != "05" || response.Status != "FAILED" {
		t.Fatalf("expected blocked-card response code 05, got %+v", response)
	}
	if len(store.Transactions) != 1 {
		t.Fatalf("expected blocked-card attempt to be recorded, got %d history records", len(store.Transactions))
	}
}
