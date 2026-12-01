package handlers

import (
	"net/http"

	"paytabs-transaction-engine/storage"
)

type CardHandler struct {
	store *storage.MemoryStore
}

func NewCardHandler(store *storage.MemoryStore) *CardHandler {
	return &CardHandler{store: store}
}

// GET /api/card/balance/{cardNumber}
func (h *CardHandler) HandleBalance(
	w http.ResponseWriter,
	r *http.Request,
) {
	cardNumber := r.PathValue("cardNumber")

	h.store.Mu.RLock()
	defer h.store.Mu.RUnlock()

	card, exists := h.store.Cards[cardNumber]

	if !exists {
		writeJSON(w, http.StatusNotFound, APIResponse{
			Status:   "FAILED",
			RespCode: "05",
			Message:  "Invalid card",
		})
		return
	}

	writeJSON(w, http.StatusOK, map[string]any{
		"cardNumber": card.CardNumber,
		"cardHolder": card.CardHolder,
		"balance":    card.Balance,
		"status":     card.Status,
	})
}

// GET /api/card/transactions/{cardNumber}
func (h *CardHandler) HandleHistory(
	w http.ResponseWriter,
	r *http.Request,
) {
	cardNumber := r.PathValue("cardNumber")

	h.store.Mu.RLock()
	defer h.store.Mu.RUnlock()

	if _, exists := h.store.Cards[cardNumber]; !exists {
		writeJSON(w, http.StatusNotFound, APIResponse{
			Status:   "FAILED",
			RespCode: "05",
			Message:  "Invalid card",
		})
		return
	}

	history := make([]any, 0)

	for _, transaction := range h.store.Transactions {
		if transaction.CardNumber == cardNumber {
			history = append(history, transaction)
		}
	}

	writeJSON(w, http.StatusOK, history)
}
