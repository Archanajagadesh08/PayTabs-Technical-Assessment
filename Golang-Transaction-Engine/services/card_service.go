package services

import (
	"crypto/sha256"
	"encoding/hex"
	"errors"
	"strings"

	"paytabs-transaction-engine/models"
	"paytabs-transaction-engine/storage"
)

type CardService struct {
	store *storage.MemoryStore
}

func NewCardService(store *storage.MemoryStore) *CardService {
	return &CardService{store: store}
}

func HashPIN(pin string) string {
	hash := sha256.Sum256([]byte(pin))
	return hex.EncodeToString(hash[:])
}

func (s *CardService) AddCard(
	cardNumber string,
	cardHolder string,
	pin string,
	balance float64,
) error {

	if strings.TrimSpace(cardNumber) == "" || pin == "" {
		return errors.New("card number and PIN are required")
	}

	if strings.TrimSpace(cardHolder) == "" {
		return errors.New("card holder is required")
	}

	if balance < 0 {
		return errors.New("balance cannot be negative")
	}

	s.store.Mu.Lock()
	defer s.store.Mu.Unlock()

	if _, exists := s.store.Cards[cardNumber]; exists {
		return errors.New("card already exists")
	}

	s.store.Cards[cardNumber] = &models.Card{
		CardNumber: cardNumber,
		CardHolder: cardHolder,
		PINHash:    HashPIN(pin),
		Balance:    balance,
		Status:     "ACTIVE",
	}

	return nil
}

func (s *CardService) ValidateCard(cardNumber string) error {
	s.store.Mu.RLock()
	defer s.store.Mu.RUnlock()

	card, exists := s.store.Cards[cardNumber]

	if !exists {
		return errors.New("invalid card")
	}

	if card.Status != "ACTIVE" {
		return errors.New("card is blocked")
	}

	return nil
}

func (s *CardService) VerifyPIN(cardNumber string, pin string) error {
	s.store.Mu.RLock()
	defer s.store.Mu.RUnlock()

	card, exists := s.store.Cards[cardNumber]

	if !exists {
		return errors.New("invalid card")
	}

	if HashPIN(pin) != card.PINHash {
		return errors.New("invalid PIN")
	}

	return nil
}
