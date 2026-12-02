package services

import (
	"fmt"
	"math"
	"strings"
	"time"

	"paytabs-transaction-engine/models"
	"paytabs-transaction-engine/storage"
)

type TransactionService struct {
	store       *storage.MemoryStore
	cardService *CardService
}

func NewTransactionService(
	store *storage.MemoryStore,
	cardService *CardService,
) *TransactionService {
	return &TransactionService{
		store:       store,
		cardService: cardService,
	}
}

func (s *TransactionService) ProcessTransaction(
	cardNumber string,
	pin string,
	transactionType string,
	amount float64,
) (models.Transaction, error) {
	cardNumber = strings.TrimSpace(cardNumber)
	transactionType = strings.TrimSpace(transactionType)

	transaction := models.Transaction{
		TransactionID: fmt.Sprintf("TXN-%d", time.Now().UnixNano()),
		CardNumber:    cardNumber,
		Type:          transactionType,
		Amount:        amount,
		Status:        "FAILED",
		Timestamp:     time.Now().UTC(),
	}

	// Validate request fields before looking up the card.
	if cardNumber == "" || strings.TrimSpace(pin) == "" {
		return s.recordFailure(transaction, ErrRequiredFields)
	}

	if amount <= 0 || math.IsNaN(amount) || math.IsInf(amount, 0) {
		return s.recordFailure(transaction, ErrInvalidAmount)
	}

	if transactionType != "withdraw" && transactionType != "topup" {
		return s.recordFailure(transaction, ErrInvalidTransactionType)
	}

	// Validate that the card exists and is active, then verify its PIN.
	if err := s.cardService.ValidateCard(cardNumber); err != nil {
		return s.recordFailure(transaction, err)
	}

	if err := s.cardService.VerifyPIN(cardNumber, pin); err != nil {
		return s.recordFailure(transaction, err)
	}

	// Hold the write lock for the balance check and update so concurrent
	// withdrawals cannot spend the same available balance.
	s.store.Mu.Lock()
	defer s.store.Mu.Unlock()

	card, exists := s.store.Cards[cardNumber]
	if !exists {
		return s.recordFailureLocked(transaction, ErrInvalidCard)
	}

	if card.Status != "ACTIVE" {
		return s.recordFailureLocked(transaction, ErrCardBlocked)
	}

	if transactionType == "withdraw" {
		if card.Balance < amount {
			return s.recordFailureLocked(transaction, ErrInsufficientBalance)
		}
		card.Balance -= amount
	} else {
		card.Balance += amount
	}

	transaction.Status = "SUCCESS"
	transaction.Balance = card.Balance
	s.store.Transactions = append(s.store.Transactions, transaction)

	return transaction, nil
}

func (s *TransactionService) recordFailure(
	transaction models.Transaction,
	err error,
) (models.Transaction, error) {
	s.store.Mu.Lock()
	defer s.store.Mu.Unlock()

	s.store.Transactions = append(s.store.Transactions, transaction)
	return transaction, err
}

func (s *TransactionService) recordFailureLocked(
	transaction models.Transaction,
	err error,
) (models.Transaction, error) {
	s.store.Transactions = append(s.store.Transactions, transaction)
	return transaction, err
}
