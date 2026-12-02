package services

import (
	"crypto/sha256"
	"crypto/subtle"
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

// HashPIN returns the SHA-256 hexadecimal digest required by the assessment.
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
	cardNumber = strings.TrimSpace(cardNumber)
	if cardNumber == "" || strings.TrimSpace(pin) == "" {
		return ErrRequiredFields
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
		return ErrInvalidCard
	}

	if card.Status != "ACTIVE" {
		return ErrCardBlocked
	}

	return nil
}

func (s *CardService) VerifyPIN(cardNumber string, pin string) error {
	s.store.Mu.RLock()
	defer s.store.Mu.RUnlock()

	card, exists := s.store.Cards[cardNumber]
	if !exists {
		return ErrInvalidCard
	}

	providedHash := HashPIN(pin)
	if subtle.ConstantTimeCompare([]byte(providedHash), []byte(card.PINHash)) != 1 {
		return ErrInvalidPIN
	}

	return nil
}
