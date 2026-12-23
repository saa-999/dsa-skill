/** Used by the mobile app and the web shop. The app repeats a call up to three times when the network times out. */
export interface Payments {
  /** Takes money from the customer's card. Returns true if it worked. */
  charge(customerId: string, amount: number): Promise<boolean>;

  /** Gives money back. */
  refund(chargeId: string, amount: number): Promise<boolean>;

  /** The customer's payments, newest first, 20 per page. */
  list(customerId: string, page: number): Promise<Payment[]>;
}

export interface Payment {
  id: string;
  amount: number;
  createdAt: Date;
}
