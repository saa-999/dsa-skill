<?php
function db(): PDO
{
    static $connection = null;
    return $connection ??= new PDO(getenv('DATABASE_DSN'), getenv('DATABASE_USER'), getenv('DATABASE_PASSWORD'), [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_EMULATE_PREPARES => false,
    ]);
}

function current_shop_id(): int
{
    session_start();
    return (int) ($_SESSION['shop_id'] ?? 0);
}
