package handlers

import (
	"encoding/json"
	"io"
	"net/http"
	"strings"

	"paytabs-transaction-engine/services"
	"paytabs-transaction-engine/storage"
)

type TransactionHandler struct {
	service *services.TransactionService
	store   *storage.MemoryStore
}

func NewTransactionHandler(
	service *services.TransactionService,
	store *storage.MemoryStore,
) *TransactionHandler {
	return &TransactionHandler{
		service: service,
		store:   store,
	}
}

type TransactionRequest struct {
	CardNumber string  `json:"cardNumber"`
	PIN        string  `json:"pin"`
	Type       string  `json:"type"`
	Amount     float64 `json:"amount"`
}

type APIResponse struct {
	Status   string  `json:"status"`
	RespCode string  `json:"respCode"`
	Message  string  `json:"message,omitempty"`
	Balance  float64 `json:"balance,omitempty"`
}

func writeJSON(w http.ResponseWriter, statusCode int, data any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(statusCode)
	_ = json.NewEncoder(w).Encode(data)
}

func (h *TransactionHandler) HandleTransaction(
	w http.ResponseWriter,
	r *http.Request,
) {
	var request TransactionRequest

	r.Body = http.MaxBytesReader(w, r.Body, 1<<20)

	decoder := json.NewDecoder(r.Body)
	decoder.DisallowUnknownFields()

	if err := decoder.Decode(&request); err != nil {
		writeJSON(w, http.StatusBadRequest, APIResponse{
			Status:   "FAILED",
			RespCode: "12",
			Message:  "Invalid request body",
		})
		return
	}

	var extra any
	if err := decoder.Decode(&extra); err != io.EOF {
		writeJSON(w, http.StatusBadRequest, APIResponse{
			Status:   "FAILED",
			RespCode: "12",
			Message:  "Invalid request body",
		})
		return
	} else if err != io.EOF {
		writeJSON(w, http.StatusBadRequest, APIResponse{
			Status:   "FAILED",
			RespCode: "12",
			Message:  "Invalid request body",
		})
		return
	}

	transaction, err := h.service.ProcessTransaction(
		request.CardNumber,
		request.PIN,
		request.Type,
		request.Amount,
	)

	if err != nil {
		respCode := "96"
		statusCode := http.StatusBadRequest

		switch {
		case strings.Contains(err.Error(), "invalid card"),
			strings.Contains(err.Error(), "card is blocked"):
			respCode = "05"
			statusCode = http.StatusNotFound

		case strings.Contains(err.Error(), "invalid PIN"):
			respCode = "06"
			statusCode = http.StatusUnauthorized

		case strings.Contains(err.Error(), "insufficient balance"):
			respCode = "99"
			statusCode = http.StatusConflict
		}

		writeJSON(w, statusCode, APIResponse{
			Status:   "FAILED",
			RespCode: respCode,
			Message:  err.Error(),
		})
		return
	}

	h.store.Mu.RLock()
	balance := h.store.Cards[transaction.CardNumber].Balance
	h.store.Mu.RUnlock()

	writeJSON(w, http.StatusOK, APIResponse{
		Status:   "SUCCESS",
		RespCode: "00",
		Message:  "Transaction processed successfully",
		Balance:  balance,
	})
}
