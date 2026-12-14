<?php
// ELIYSCHOOL setup and lesson update page.
// First visit (no lib/config.php yet): enter the database name, user and password created in cPanel.
// Later visits: enter the database password to reload data/curriculum.json into the database.
declare(strict_types=1);

require __DIR__ . '/lib/bootstrap.php';
require __DIR__ . '/lib/import.php';

header('Content-Type: text/html; charset=utf-8');
header('Cache-Control: no-store');
header('X-Frame-Options: DENY');

$configFile = __DIR__ . '/lib/config.php';
$configured = is_file($configFile);
$message = '';
$ok = false;

function h(string $s): string { return htmlspecialchars($s, ENT_QUOTES, 'UTF-8'); }

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $pass = (string)($_POST['db_pass'] ?? '');
    if (!$configured) {
        $cfg = [
            'db_host' => trim((string)($_POST['db_host'] ?? '')) ?: 'localhost',
            'db_name' => trim((string)($_POST['db_name'] ?? '')),
            'db_user' => trim((string)($_POST['db_user'] ?? '')),
            'db_pass' => $pass,
        ];
        try {
            new PDO('mysql:host=' . $cfg['db_host'] . ';dbname=' . $cfg['db_name'] . ';charset=utf8mb4',
                $cfg['db_user'], $cfg['db_pass'], [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]);
            $php = "<?php\nreturn " . var_export($cfg, true) . ";\n";
            if (file_put_contents($configFile, $php, LOCK_EX) === false) {
                $message = 'Could not write lib/config.php. Check the folder permissions in File Manager.';
            } else {
                @chmod($configFile, 0600);
                $configured = true;
                $r = run_import();
                $ok = true;
                $message = 'Setup complete. Lessons loaded: ' . (int)($r['lessons'] ?? 0) . '.';
            }
        } catch (Throwable $e) {
            sleep(2);
            $message = 'Could not connect to the database. Check the name, user and password (cPanel adds a prefix, e.g. account_eliy).';
        }
    } else {
        if (hash_equals((string)config()['db_pass'], $pass)) {
            $r = run_import();
            $ok = true;
            $message = 'Lessons updated. Lessons in database: ' . (int)($r['lessons'] ?? 0) . ', changed: ' . (int)($r['lessons_changed'] ?? 0) . '.';
        } else {
            sleep(3);
            $message = 'Wrong password.';
        }
    }
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex">
<title>ELIYSCHOOL server admin</title>
<style>
body{font-family:system-ui,sans-serif;max-width:480px;margin:40px auto;padding:0 16px;color:#1b2a22}
h1{font-size:1.4rem}label{display:block;margin:12px 0 4px;font-weight:600}
input{width:100%;padding:10px;border:1px solid #9aa;border-radius:8px;box-sizing:border-box;font-size:1rem}
button{margin-top:18px;padding:12px 18px;border:0;border-radius:8px;background:#1f7a4d;color:#fff;font-size:1rem}
.msg{padding:12px;border-radius:8px;margin:16px 0}.ok{background:#e3f5ea}.err{background:#fde8e8}
small{color:#556}
</style>
</head>
<body>
<h1>ELIYSCHOOL server</h1>
<?php if ($message !== ''): ?><div class="msg <?= $ok ? 'ok' : 'err' ?>"><?= h($message) ?></div><?php endif; ?>
<?php if (!$configured): ?>
<p>First-time setup. Enter the MySQL database details you created in cPanel.</p>
<form method="post" autocomplete="off">
  <label for="db_name">Database name</label><input id="db_name" name="db_name" required>
  <label for="db_user">Database user</label><input id="db_user" name="db_user" required>
  <label for="db_pass">Database password</label><input id="db_pass" name="db_pass" type="password" required>
  <label for="db_host">Database host</label><input id="db_host" name="db_host" value="localhost">
  <button type="submit">Save and load lessons</button>
</form>
<?php else: ?>
<p>To load new lessons: upload the new <code>data/curriculum.json</code> in File Manager, then enter the database password here.</p>
<form method="post" autocomplete="off">
  <label for="db_pass">Database password</label><input id="db_pass" name="db_pass" type="password" required>
  <button type="submit">Update lessons</button>
</form>
<p><small>Server check: <a href="api/health">api/health</a></small></p>
<?php endif; ?>
</body>
</html>
