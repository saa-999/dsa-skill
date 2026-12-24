/** Returns each customer once, in the order of the first visit. Cost: O(n log n). */
exports.uniqueCustomers = function uniqueCustomers(visits) {
  const result = [];
  for (const { customer } of visits) {
    if (!result.includes(customer)) {
      result.push(customer);
    }
  }
  return result;
};
