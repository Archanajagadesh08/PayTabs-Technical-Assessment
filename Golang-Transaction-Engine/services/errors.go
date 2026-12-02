package services

import "errors"

// Sentinel errors keep API response mapping independent of error text.
var (
	ErrRequiredFields         = errors.New("card number and PIN are required")
	ErrInvalidAmount          = errors.New("amount must be greater than zero")
	ErrInvalidTransactionType = errors.New("invalid transaction type")
	ErrInvalidCard            = errors.New("invalid card")
	ErrCardBlocked            = errors.New("card is blocked")
	ErrInvalidPIN             = errors.New("invalid PIN")
	ErrInsufficientBalance    = errors.New("insufficient balance")
)
