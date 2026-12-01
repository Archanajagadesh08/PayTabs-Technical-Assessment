package services

import (
	"errors"
	"fmt"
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

	transaction := models.Transaction{
		TransactionID: fmt.Sprintf("TXN-%d", time.Now().UnixNano()),
		CardNumber:    cardNumber,
		Type:          transactionType,
		Amount:        amount,
		Status:        "FAILED",
		Timestamp:     time.Now().UTC(),
	}

	// Validate required fields.
	if strings.TrimSpace(cardNumber) == "" || pin == "" {
		return s.recordFailure(transaction, errors.New("card number and PIN are required"))
	}

	if amount <= 0 {
		return s.recordFailure(transaction, errors.New("amount must be greater than zero"))
	}

	if transactionType != "withdraw" && transactionType != "topup" {
		return s.recordFailure(transaction, errors.New("invalid transaction type"))
	}

	// Validate card and PIN.
	if err := s.cardService.ValidateCard(cardNumber); err != nil {
		return s.recordFailure(transaction, err)
	}

	if err := s.cardService.VerifyPIN(cardNumber, pin); err != nil {
		return s.recordFailure(transaction, err)
	}

	// Lock storage while updating balance.
	s.store.Mu.Lock()
	defer s.store.Mu.Unlock()

	card, exists := s.store.Cards[cardNumber]

	if !exists {
		return s.recordFailureLocked(transaction, errors.New("invalid card"))
	}

	if card.Status != "ACTIVE" {
		return s.recordFailureLocked(transaction, errors.New("card is blocked"))
	}

	if transactionType == "withdraw" {
		if card.Balance < amount {
			return s.recordFailureLocked(transaction, errors.New("insufficient balance"))
		}

		card.Balance -= amount
	} else {
		card.Balance += amount
	}

	transaction.Status = "SUCCESS"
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
