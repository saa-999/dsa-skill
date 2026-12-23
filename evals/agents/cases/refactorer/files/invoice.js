export function invoice(customer, items) {
  let text = '';
  let total = 0;
  for (let i = 0; i < items.length; i++) {
    const item = items[i];
    if (item.kind === 'product') {
      let discount = item.discount || customer.discount || 0;
      if (discount > 50) {
        discount = 50;
      }
      let amount = item.price * item.count;
      amount = amount - (amount * discount) / 100;
      amount = Math.round(amount * 100) / 100;
      if (customer.country === 'SA') {
        amount = Math.round(amount * 1.15 * 100) / 100;
      } else if (customer.country === 'AE') {
        amount = Math.round(amount * 1.05 * 100) / 100;
      }
      total = total + amount;
      text = text + item.name + ' x' + item.count + ': ' + amount.toFixed(2) + '\n';
    } else if (item.kind === 'service') {
      let discount = item.discount || customer.discount || 0;
      if (discount > 50) {
        discount = 50;
      }
      let amount = item.rate * item.hours;
      amount = amount - (amount * discount) / 100;
      amount = Math.round(amount * 100) / 100;
      if (customer.country === 'SA') {
        amount = Math.round(amount * 1.15 * 100) / 100;
      } else if (customer.country === 'AE') {
        amount = Math.round(amount * 1.05 * 100) / 100;
      }
      total = total + amount;
      text = text + item.name + ' ' + item.hours + 'h: ' + amount.toFixed(2) + '\n';
    } else if (item.kind === 'delivery') {
      let amount = item.price;
      if (total > 200) {
        amount = 0;
      }
      if (customer.country === 'SA') {
        amount = Math.round(amount * 1.15 * 100) / 100;
      } else if (customer.country === 'AE') {
        amount = Math.round(amount * 1.05 * 100) / 100;
      }
      total = total + amount;
      text = text + 'Delivery: ' + amount.toFixed(2) + '\n';
    }
  }
  text = text + 'Total: ' + total.toFixed(2);
  return { text: text, total: total };
}
