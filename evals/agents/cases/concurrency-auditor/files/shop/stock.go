package shop

import (
	"errors"
	"sync"
)

type Stock struct {
	mu     sync.Mutex
	items  map[string]int
	orders *Orders
}

// Reserve takes items out of stock for an order.
func (s *Stock) Reserve(orderID, sku string, count int) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	if s.items[sku] < count {
		return errors.New("not enough in stock")
	}
	s.items[sku] -= count
	s.orders.AddLine(orderID, sku, count)
	return nil
}

// Release puts items back.
func (s *Stock) Release(sku string, count int) {
	s.mu.Lock()
	defer s.mu.Unlock()
	s.items[sku] += count
}
