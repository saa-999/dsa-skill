package shop

import "sync/atomic"

var visits atomic.Int64

func CountVisit() int64 { return visits.Add(1) }

func Visits() int64 { return visits.Load() }
