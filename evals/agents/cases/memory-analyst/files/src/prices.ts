import { EventEmitter } from 'node:events';

export interface Price { symbol: string; value: number }

export const prices = new EventEmitter();
prices.setMaxListeners(0);
