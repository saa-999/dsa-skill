package shop

import "sync"

type line struct {
	sku   string
	count int
}

type Orders struct {
	mu    sync.Mutex
	lines map[string][]line
	stock *Stock
}

func (o *Orders) AddLine(orderID, sku string, count int) {
	o.mu.Lock()
	defer o.mu.Unlock()
	o.lines[orderID] = append(o.lines[orderID], line{sku, count})
}

// Cancel removes the order and returns its items to the stock.
func (o *Orders) Cancel(orderID string) {
	o.mu.Lock()
	defer o.mu.Unlock()
	for _, l := range o.lines[orderID] {
		o.stock.Release(l.sku, l.count)
	}
	delete(o.lines, orderID)
}
