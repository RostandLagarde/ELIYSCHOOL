<?php
declare(strict_types=1);

const API_VERSION = 1;

function config(): array {
    static $cfg = null;
    if ($cfg === null) {
        $file = __DIR__ . '/config.php';
        if (!is_file($file)) {
            fail(503, 'server_not_configured');
        }
        $cfg = require $file;
    }
    return $cfg;
}

function db(): PDO {
    static $pdo = null;
    if ($pdo === null) {
        $c = config();
        $pdo = new PDO(
            'mysql:host=' . $c['db_host'] . ';dbname=' . $c['db_name'] . ';charset=utf8mb4',
            $c['db_user'],
            $c['db_pass'],
            [
                PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES => false,
            ]
        );
    }
    return $pdo;
}

function send_json($data, int $status = 200): void {
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store');
    echo json_encode($data, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

function fail(int $status, string $error): void {
    send_json(['ok' => false, 'error' => $error], $status);
}

function body(): array {
    $raw = file_get_contents('php://input');
    if ($raw === '' || $raw === false) {
        return [];
    }
    if (strlen($raw) > 65536) {
        fail(413, 'too_large');
    }
    $data = json_decode($raw, true);
    if (!is_array($data)) {
        fail(400, 'invalid_json');
    }
    return $data;
}

function client_ip(): string {
    return substr((string)($_SERVER['REMOTE_ADDR'] ?? '0.0.0.0'), 0, 45);
}

/** Admin token is derived from the DB password, so no extra secret is needed. */
function admin_token(): string {
    return hash('sha256', 'eliyschool-admin:' . config()['db_pass']);
}

function bearer_token(): ?string {
    $h = $_SERVER['HTTP_AUTHORIZATION'] ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '';
    if ($h === '' && function_exists('getallheaders')) {
        foreach (getallheaders() as $k => $v) {
            if (strcasecmp($k, 'Authorization') === 0) { $h = $v; }
        }
    }
    if (preg_match('/^Bearer\s+([A-Za-z0-9]{64})$/', trim((string)$h), $m)) {
        return $m[1];
    }
    return null;
}

function current_user(): array {
    $t = bearer_token();
    if ($t === null) {
        fail(401, 'auth_required');
    }
    $st = db()->prepare('SELECT id, display_name FROM users WHERE token_hash = ?');
    $st->execute([hash('sha256', $t)]);
    $u = $st->fetch();
    if (!$u) {
        fail(401, 'invalid_token');
    }
    db()->prepare('UPDATE users SET last_seen = NOW() WHERE id = ?')->execute([$u['id']]);
    $u['id'] = (int)$u['id'];
    return $u;
}

/** Fails with 429 when there were $max events of $kind in the last $minutes, counted per user or per IP. */
function rate_limit(string $kind, int $userId, int $max, int $minutes, bool $byIp = false): void {
    $col = $byIp ? 'ip' : 'user_id';
    $st = db()->prepare(
        "SELECT COUNT(*) FROM rate_events WHERE kind = ? AND $col = ? "
        . 'AND created_at > (NOW() - INTERVAL ' . (int)$minutes . ' MINUTE)'
    );
    $st->execute([$kind, $byIp ? client_ip() : $userId]);
    if ((int)$st->fetchColumn() >= $max) {
        fail(429, 'too_many_attempts');
    }
}

function record_event(string $kind, int $userId): void {
    db()->prepare('INSERT INTO rate_events (kind, user_id, ip) VALUES (?, ?, ?)')
        ->execute([$kind, $userId, client_ip()]);
}

function clean_text($v, int $max): string {
    $s = trim(preg_replace('/[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]/u', '', (string)$v) ?? '');
    if (function_exists('mb_substr')) {
        return mb_substr($s, 0, $max);
    }
    return substr($s, 0, $max);
}

function random_code(int $len): string {
    // Crockford-style alphabet without look-alike characters (no 0/O, 1/I/L, U).
    $alphabet = '23456789ABCDEFGHJKMNPQRSTVWXYZ';
    $out = '';
    for ($i = 0; $i < $len; $i++) {
        $out .= $alphabet[random_int(0, strlen($alphabet) - 1)];
    }
    return $out;
}
