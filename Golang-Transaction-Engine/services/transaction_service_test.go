package services_test

import (
	"testing"

	"paytabs-transaction-engine/services"
	"paytabs-transaction-engine/storage"
)

func setupTest() (
	*services.CardService,
	*services.TransactionService,
	*storage.MemoryStore,
) {
	store := storage.NewMemoryStore()

	cardService := services.NewCardService(store)
	transactionService := services.NewTransactionService(
		store,
		cardService,
	)

	err := cardService.AddCard(
		"4123456789012345",
		"John Doe",
		"1234",
		1000,
	)

	if err != nil {
		panic(err)
	}

	return cardService, transactionService, store
}

func TestSuccessfulWithdrawal(t *testing.T) {
	_, transactionService, store := setupTest()

	_, err := transactionService.ProcessTransaction(
		"4123456789012345", "1234", "withdraw", 200,
	)

	if err != nil {
		t.Fatalf("Expected successful withdrawal, got: %v", err)
	}

	store.Mu.RLock()
	balance := store.Cards["4123456789012345"].Balance
	store.Mu.RUnlock()

	if balance != 800 {
		t.Fatalf("Expected balance 800, got %.2f", balance)
	}
}

func TestSuccessfulTopUp(t *testing.T) {
	_, transactionService, store := setupTest()

	_, err := transactionService.ProcessTransaction(
		"4123456789012345", "1234", "topup", 500,
	)

	if err != nil {
		t.Fatalf("Expected successful top-up, got: %v", err)
	}

	store.Mu.RLock()
	balance := store.Cards["4123456789012345"].Balance
	store.Mu.RUnlock()

	if balance != 1500 {
		t.Fatalf("Expected balance 1500, got %.2f", balance)
	}
}

func TestInvalidPIN(t *testing.T) {
	_, transactionService, store := setupTest()

	_, err := transactionService.ProcessTransaction(
		"4123456789012345", "9999", "withdraw", 100,
	)

	if err == nil {
		t.Fatal("Expected invalid PIN error")
	}

	store.Mu.RLock()
	balance := store.Cards["4123456789012345"].Balance
	store.Mu.RUnlock()

	if balance != 1000 {
		t.Fatalf("Balance changed unexpectedly: %.2f", balance)
	}
}

func TestInsufficientBalance(t *testing.T) {
	_, transactionService, store := setupTest()

	_, err := transactionService.ProcessTransaction(
		"4123456789012345", "1234", "withdraw", 5000,
	)

	if err == nil {
		t.Fatal("Expected insufficient balance error")
	}

	store.Mu.RLock()
	balance := store.Cards["4123456789012345"].Balance
	store.Mu.RUnlock()

	if balance != 1000 {
		t.Fatalf("Balance changed unexpectedly: %.2f", balance)
	}
}

func TestInvalidCard(t *testing.T) {
	_, transactionService, _ := setupTest()

	_, err := transactionService.ProcessTransaction(
		"4999999999999999", "1234", "withdraw", 100,
	)

	if err == nil {
		t.Fatal("Expected invalid card error")
	}
}

func TestInvalidTransactionType(t *testing.T) {
	_, transactionService, _ := setupTest()

	_, err := transactionService.ProcessTransaction(
		"4123456789012345", "1234", "transfer", 100,
	)

	if err == nil {
		t.Fatal("Expected invalid transaction type error")
	}
}

func TestBlockedCard(t *testing.T) {
	_, transactionService, store := setupTest()

	store.Mu.Lock()
	store.Cards["4123456789012345"].Status = "BLOCKED"
	store.Mu.Unlock()

	_, err := transactionService.ProcessTransaction(
		"4123456789012345", "1234", "withdraw", 100,
	)

	if err == nil {
		t.Fatal("Expected blocked card error")
	}
}
