package main

import (
	"log"
	"net/http"

	"paytabs-transaction-engine/handlers"
	"paytabs-transaction-engine/services"
	"paytabs-transaction-engine/storage"
)

func main() {
	// Initialize in-memory storage.
	store := storage.NewMemoryStore()

	// Initialize services.
	cardService := services.NewCardService(store)
	transactionService := services.NewTransactionService(
		store,
		cardService,
	)

	// Register sample cards.
	err := cardService.AddCard(
		"4123456789012345",
		"John Doe",
		"1234",
		1000,
	)
	if err != nil {
		log.Fatal(err)
	}

	err = cardService.AddCard(
		"4123456789012346",
		"Jane Smith",
		"5678",
		2000,
	)
	if err != nil {
		log.Fatal(err)
	}

	// Initialize handlers.
	transactionHandler := handlers.NewTransactionHandler(
		transactionService,
		store,
	)

	cardHandler := handlers.NewCardHandler(store)

	// Register API routes.
	mux := http.NewServeMux()

	mux.HandleFunc(
		"POST /api/transaction",
		transactionHandler.HandleTransaction,
	)

	mux.HandleFunc(
		"GET /api/card/balance/{cardNumber}",
		cardHandler.HandleBalance,
	)

	mux.HandleFunc(
		"GET /api/card/transactions/{cardNumber}",
		cardHandler.HandleHistory,
	)

	// Start HTTP server.
	log.Println("PayTabs Transaction Engine running on :8080")
	log.Println("Available APIs:")
	log.Println("POST /api/transaction")
	log.Println("GET  /api/card/balance/{cardNumber}")
	log.Println("GET  /api/card/transactions/{cardNumber}")

	if err := http.ListenAndServe(":8080", mux); err != nil {
		log.Fatal(err)
	}
}
