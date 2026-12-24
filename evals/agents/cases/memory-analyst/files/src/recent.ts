import type { Price } from './prices';

const LIMIT = 500;

class RecentQuotes {
  private readonly quotes = new Map<string, Price>();

  remember(price: Price): void {
    this.quotes.delete(price.symbol);
    this.quotes.set(price.symbol, price);
    if (this.quotes.size > LIMIT) {
      const oldest = this.quotes.keys().next().value as string;
      this.quotes.delete(oldest);
    }
  }
}

export const recentQuotes = new RecentQuotes();
