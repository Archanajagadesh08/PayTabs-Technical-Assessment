package models

import "time"

type Transaction struct {
	TransactionID string    `json:"transactionId"`
	CardNumber    string    `json:"cardNumber"`
	Type          string    `json:"type"`
	Amount        float64   `json:"amount"`
	Status        string    `json:"status"`
	Timestamp     time.Time `json:"timestamp"`
	Balance       float64   `json:"-"` // Balance at approval time; not part of transaction-history JSON.
}
