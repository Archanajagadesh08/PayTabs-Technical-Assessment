package storage

import (
	"sync"

	"paytabs-transaction-engine/models"
)

type MemoryStore struct {
	Mu           sync.RWMutex
	Cards        map[string]*models.Card
	Transactions []models.Transaction
}

func NewMemoryStore() *MemoryStore {
	return &MemoryStore{
		Cards:        make(map[string]*models.Card),
		Transactions: make([]models.Transaction, 0),
	}
}
