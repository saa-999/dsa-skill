<?php
require __DIR__ . '/../src/db.php';

const TABLES = ['open' => 'orders_open', 'archive' => 'orders_archive'];

$table = TABLES[$_GET['box'] ?? 'open'] ?? 'orders_open';
$sort = $_GET['sort'] ?? 'created_at';
$limit = min(100, max(1, (int) ($_GET['limit'] ?? 20)));

$query = db()->prepare("SELECT id, customer, total FROM $table WHERE shop_id = ? ORDER BY $sort DESC LIMIT $limit");
$query->execute([current_shop_id()]);
?>
<table>
<?php foreach ($query as $order): ?>
  <tr>
    <td><?= (int) $order['id'] ?></td>
    <td><?= htmlspecialchars($order['customer'], ENT_QUOTES) ?></td>
    <td><?= number_format((float) $order['total'], 2) ?></td>
  </tr>
<?php endforeach ?>
</table>
