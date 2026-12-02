package handlers

import (
	"encoding/json"
	"errors"
	"io"
	"net/http"

	"paytabs-transaction-engine/services"
)

type TransactionHandler struct {
	service *services.TransactionService
}

func NewTransactionHandler(service *services.TransactionService) *TransactionHandler {
	return &TransactionHandler{service: service}
}

type TransactionRequest struct {
	CardNumber string  `json:"cardNumber"`
	PIN        string  `json:"pin"`
	Type       string  `json:"type"`
	Amount     float64 `json:"amount"`
}

type APIResponse struct {
	Status   string   `json:"status"`
	RespCode string   `json:"respCode"`
	Message  string   `json:"message,omitempty"`
	Balance  *float64 `json:"balance,omitempty"`
}

func writeJSON(w http.ResponseWriter, statusCode int, data any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(statusCode)
	_ = json.NewEncoder(w).Encode(data)
}

func (h *TransactionHandler) HandleTransaction(w http.ResponseWriter, r *http.Request) {
	var request TransactionRequest

	r.Body = http.MaxBytesReader(w, r.Body, 1<<20)
	decoder := json.NewDecoder(r.Body)
	decoder.DisallowUnknownFields()

	if err := decoder.Decode(&request); err != nil {
		writeJSON(w, http.StatusBadRequest, APIResponse{
			Status: "FAILED", RespCode: "12", Message: "Invalid request body",
		})
		return
	}

	// Reject a second JSON value or any malformed trailing content.
	var extra any
	if err := decoder.Decode(&extra); err != io.EOF {
		writeJSON(w, http.StatusBadRequest, APIResponse{
			Status: "FAILED", RespCode: "12", Message: "Invalid request body",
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
		responseCode := "96"
		httpStatus := http.StatusInternalServerError

		switch {
		case errors.Is(err, services.ErrRequiredFields),
			errors.Is(err, services.ErrInvalidAmount),
			errors.Is(err, services.ErrInvalidTransactionType):
			responseCode = "12"
			httpStatus = http.StatusBadRequest

		case errors.Is(err, services.ErrInvalidCard), errors.Is(err, services.ErrCardBlocked):
			responseCode = "05"
			httpStatus = http.StatusNotFound

		case errors.Is(err, services.ErrInvalidPIN):
			responseCode = "06"
			httpStatus = http.StatusUnauthorized

		case errors.Is(err, services.ErrInsufficientBalance):
			responseCode = "99"
			httpStatus = http.StatusConflict
		}

		writeJSON(w, httpStatus, APIResponse{
			Status: "FAILED", RespCode: responseCode, Message: err.Error(),
		})
		return
	}

	approvedBalance := transaction.Balance
	writeJSON(w, http.StatusOK, APIResponse{
		Status:   "SUCCESS",
		RespCode: "00",
		Message:  "Transaction processed successfully",
		Balance:  &approvedBalance,
	})
}
