from catalog import prices

MEMBER_DISCOUNT = 0.10


def quote(region, member=False):
    table = prices(region)
    if member:
        for name, price in table.items():
            table[name] = round(price * (1 - MEMBER_DISCOUNT), 2)
    return table
