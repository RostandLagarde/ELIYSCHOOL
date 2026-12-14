<?php
declare(strict_types=1);
require __DIR__ . '/../lib/bootstrap.php';

set_exception_handler(function (Throwable $e) {
    error_log('ELIYSCHOOL API: ' . $e->getMessage());
    fail(500, 'server_error');
});

if (isset($_SERVER['HTTP_ACCEPT_ENCODING']) && strpos($_SERVER['HTTP_ACCEPT_ENCODING'], 'gzip') !== false
    && !ini_get('zlib.output_compression')) {
    ob_start('ob_gzhandler');
}

$method = $_SERVER['REQUEST_METHOD'] ?? 'GET';
$route = trim((string)($_GET['route'] ?? ''), '/');
$parts = $route === '' ? [] : explode('/', $route);

function decode_json_col(string $s) { return json_decode($s, true); }

function require_member(string $groupId, int $userId): array {
    if (!preg_match('/^[a-f0-9]{16}$/', $groupId)) {
        fail(404, 'not_found');
    }
    $st = db()->prepare(
        'SELECT g.*, m.role FROM study_groups g JOIN group_members m ON m.group_id = g.id '
        . 'WHERE g.id = ? AND m.user_id = ?'
    );
    $st->execute([$groupId, $userId]);
    $g = $st->fetch();
    if (!$g) {
        // Same answer whether the group exists or not: outsiders learn nothing.
        fail(404, 'not_found');
    }
    return $g;
}

function require_owner(array $g): void {
    if ($g['role'] !== 'owner') {
        fail(403, 'owner_only');
    }
}

function group_view(array $g, int $userId): array {
    $st = db()->prepare(
        'SELECT u.id, u.display_name, m.role, m.joined_at FROM group_members m '
        . 'JOIN users u ON u.id = m.user_id WHERE m.group_id = ? ORDER BY m.joined_at'
    );
    $st->execute([$g['id']]);
    $members = array_map(function ($r) {
        return ['user_id' => (int)$r['id'], 'name' => $r['display_name'], 'role' => $r['role'], 'joined_at' => $r['joined_at']];
    }, $st->fetchAll());
    $out = [
        'id' => $g['id'],
        'name' => $g['name'],
        'role' => $g['role'],
        'locked' => (bool)$g['locked'],
        'members' => $members,
        'created_at' => $g['created_at'],
    ];
    if ($g['role'] === 'owner') {
        $out['invite_code'] = $g['invite_code'];
    }
    return $out;
}

function post_system(string $groupId, int $userId, string $text): void {
    db()->prepare("INSERT INTO group_messages (group_id, user_id, kind, body) VALUES (?, ?, 'system', ?)")
        ->execute([$groupId, $userId, $text]);
}

// ---------------------------------------------------------------- curriculum
if ($route === 'health') {
    send_json(['ok' => true, 'api' => API_VERSION]);
}

if ($route === 'catalog' && $method === 'GET') {
    $levels = db()->query('SELECT id, name, stage, sort_order FROM levels ORDER BY sort_order')->fetchAll();
    $subjects = db()->query(
        'SELECT s.id, s.level_id, s.name, s.meta_json, s.sort_order, COUNT(l.id) AS lesson_count '
        . 'FROM subjects s LEFT JOIN lessons l ON l.subject_id = s.id GROUP BY s.id ORDER BY s.sort_order'
    )->fetchAll();
    $version = db()->query("SELECT v FROM meta WHERE k = 'content_version'")->fetchColumn();
    send_json([
        'ok' => true,
        'content_version' => $version ?: '',
        'levels' => $levels,
        'subjects' => array_map(function ($s) {
            $m = decode_json_col($s['meta_json']) ?: [];
            $m['id'] = $s['id'];
            $m['levelId'] = $s['level_id'];
            $m['name'] = $s['name'];
            $m['lessonCount'] = (int)$s['lesson_count'];
            return $m;
        }, $subjects),
    ]);
}

if (count($parts) >= 2 && $parts[0] === 'subjects' && $method === 'GET') {
    $sid = $parts[1];
    $st = db()->prepare('SELECT id FROM subjects WHERE id = ?');
    $st->execute([$sid]);
    if (!$st->fetch()) {
        fail(404, 'not_found');
    }
    $bundle = isset($parts[2]) && $parts[2] === 'bundle';
    $col = $bundle ? 'body_json' : 'summary_json';
    $st = db()->prepare("SELECT id, $col AS j, content_hash FROM lessons WHERE subject_id = ? ORDER BY sort_order");
    $st->execute([$sid]);
    $lessons = array_map(function ($r) {
        $j = decode_json_col($r['j']);
        $j['hash'] = $r['content_hash'];
        return $j;
    }, $st->fetchAll());
    $out = ['ok' => true, 'subject_id' => $sid, 'lessons' => $lessons];
    if ($bundle) {
        $st = db()->prepare('SELECT body_json FROM questions WHERE subject_id = ?');
        $st->execute([$sid]);
        $out['questions'] = array_map(function ($r) { return decode_json_col($r['body_json']); }, $st->fetchAll());
    }
    send_json($out);
}

if (count($parts) === 2 && $parts[0] === 'lessons' && $method === 'GET') {
    $st = db()->prepare('SELECT body_json, content_hash FROM lessons WHERE id = ?');
    $st->execute([$parts[1]]);
    $r = $st->fetch();
    if (!$r) {
        fail(404, 'not_found');
    }
    $lesson = decode_json_col($r['body_json']);
    $lesson['hash'] = $r['content_hash'];
    $st = db()->prepare('SELECT body_json FROM questions WHERE lesson_id = ?');
    $st->execute([$parts[1]]);
    send_json([
        'ok' => true,
        'lesson' => $lesson,
        'questions' => array_map(function ($r) { return decode_json_col($r['body_json']); }, $st->fetchAll()),
    ]);
}

if ($route === 'admin/import' && $method === 'POST') {
    $given = (string)($_SERVER['HTTP_X_ADMIN_TOKEN'] ?? '');
    if (!hash_equals(admin_token(), $given)) {
        fail(403, 'forbidden');
    }
    require __DIR__ . '/../lib/import.php';
    send_json(['ok' => true] + run_import());
}

// ---------------------------------------------------------------- accounts
if ($route === 'users' && $method === 'POST') {
    rate_limit('register', 0, 30, 60, true);
    $b = body();
    $name = clean_text($b['display_name'] ?? '', 40);
    if ($name === '') {
        fail(400, 'name_required');
    }
    $token = bin2hex(random_bytes(32));
    db()->prepare('INSERT INTO users (display_name, token_hash) VALUES (?, ?)')
        ->execute([$name, hash('sha256', $token)]);
    record_event('register', 0);
    send_json(['ok' => true, 'user_id' => (int)db()->lastInsertId(), 'token' => $token, 'display_name' => $name], 201);
}

if ($route === 'users/me') {
    $u = current_user();
    if ($method === 'POST') {
        $name = clean_text(body()['display_name'] ?? '', 40);
        if ($name === '') {
            fail(400, 'name_required');
        }
        db()->prepare('UPDATE users SET display_name = ? WHERE id = ?')->execute([$name, $u['id']]);
        $u['display_name'] = $name;
    }
    send_json(['ok' => true, 'user_id' => $u['id'], 'display_name' => $u['display_name']]);
}

// ---------------------------------------------------------------- study groups
if (count($parts) >= 1 && $parts[0] === 'groups') {
    $u = current_user();
    $uid = $u['id'];

    if (count($parts) === 1 && $method === 'GET') {
        $st = db()->prepare(
            'SELECT g.*, m.role FROM study_groups g JOIN group_members m ON m.group_id = g.id '
            . 'WHERE m.user_id = ? ORDER BY g.created_at DESC'
        );
        $st->execute([$uid]);
        send_json(['ok' => true, 'groups' => array_map(function ($g) use ($uid) { return group_view($g, $uid); }, $st->fetchAll())]);
    }

    if (count($parts) === 1 && $method === 'POST') {
        rate_limit('create', $uid, 10, 60);
        $name = clean_text(body()['name'] ?? '', 60);
        if ($name === '') {
            fail(400, 'name_required');
        }
        $id = bin2hex(random_bytes(8));
        $pdo = db();
        $pdo->beginTransaction();
        for ($i = 0; $i < 5; $i++) {
            try {
                $pdo->prepare('INSERT INTO study_groups (id, name, owner_id, invite_code) VALUES (?, ?, ?, ?)')
                    ->execute([$id, $name, $uid, random_code(10)]);
                break;
            } catch (PDOException $e) {
                if ($i === 4) { throw $e; }
            }
        }
        $pdo->prepare("INSERT INTO group_members (group_id, user_id, role) VALUES (?, ?, 'owner')")->execute([$id, $uid]);
        $pdo->commit();
        record_event('create', $uid);
        post_system($id, $uid, $u['display_name'] . ' created the group');
        send_json(['ok' => true, 'group' => group_view(require_member($id, $uid), $uid)], 201);
    }

    if (count($parts) === 2 && $parts[1] === 'join' && $method === 'POST') {
        rate_limit('join_fail', $uid, 10, 60);
        rate_limit('join_fail', $uid, 100, 60, true);
        $code = strtoupper(preg_replace('/[^A-Za-z0-9]/', '', (string)(body()['code'] ?? '')));
        $st = db()->prepare('SELECT * FROM study_groups WHERE invite_code = ?');
        $st->execute([$code]);
        $g = $st->fetch();
        if (!$g || strlen($code) !== 10) {
            record_event('join_fail', $uid);
            fail(404, 'invalid_code');
        }
        if ((int)$g['locked'] === 1) {
            fail(403, 'group_locked');
        }
        $st = db()->prepare('SELECT COUNT(*) FROM group_members WHERE group_id = ?');
        $st->execute([$g['id']]);
        if ((int)$st->fetchColumn() >= (int)$g['max_members']) {
            fail(403, 'group_full');
        }
        $ins = db()->prepare("INSERT IGNORE INTO group_members (group_id, user_id, role) VALUES (?, ?, 'member')");
        $ins->execute([$g['id'], $uid]);
        if ($ins->rowCount() > 0) {
            post_system($g['id'], $uid, $u['display_name'] . ' joined');
        }
        send_json(['ok' => true, 'group' => group_view(require_member($g['id'], $uid), $uid)]);
    }

    if (count($parts) >= 2) {
        $g = require_member($parts[1], $uid);
        $gid = $g['id'];
        $action = $parts[2] ?? '';

        if ($action === '' && $method === 'GET') {
            send_json(['ok' => true, 'group' => group_view($g, $uid)]);
        }
        if ($action === '' && $method === 'DELETE') {
            require_owner($g);
            $pdo = db();
            $pdo->beginTransaction();
            $pdo->prepare('DELETE FROM group_messages WHERE group_id = ?')->execute([$gid]);
            $pdo->prepare('DELETE FROM group_members WHERE group_id = ?')->execute([$gid]);
            $pdo->prepare('DELETE FROM study_groups WHERE id = ?')->execute([$gid]);
            $pdo->commit();
            send_json(['ok' => true]);
        }
        if ($action === 'leave' && $method === 'POST') {
            if ($g['role'] === 'owner') {
                fail(409, 'owner_must_delete_or_transfer');
            }
            db()->prepare('DELETE FROM group_members WHERE group_id = ? AND user_id = ?')->execute([$gid, $uid]);
            post_system($gid, $uid, $u['display_name'] . ' left');
            send_json(['ok' => true]);
        }
        if ($action === 'remove' && $method === 'POST') {
            require_owner($g);
            $target = (int)(body()['user_id'] ?? 0);
            if ($target === $uid) {
                fail(400, 'cannot_remove_self');
            }
            $del = db()->prepare("DELETE FROM group_members WHERE group_id = ? AND user_id = ? AND role = 'member'");
            $del->execute([$gid, $target]);
            if ($del->rowCount() > 0) {
                post_system($gid, $uid, 'A member was removed by the owner');
            }
            send_json(['ok' => true, 'group' => group_view($g, $uid)]);
        }
        if ($action === 'rotate-code' && $method === 'POST') {
            require_owner($g);
            db()->prepare('UPDATE study_groups SET invite_code = ? WHERE id = ?')->execute([random_code(10), $gid]);
            send_json(['ok' => true, 'group' => group_view(require_member($gid, $uid), $uid)]);
        }
        if ($action === 'lock' && $method === 'POST') {
            require_owner($g);
            $locked = !empty(body()['locked']) ? 1 : 0;
            db()->prepare('UPDATE study_groups SET locked = ? WHERE id = ?')->execute([$locked, $gid]);
            send_json(['ok' => true, 'group' => group_view(require_member($gid, $uid), $uid)]);
        }
        if ($action === 'messages' && $method === 'GET') {
            $after = max(0, (int)($_GET['after'] ?? 0));
            $st = db()->prepare(
                'SELECT m.id, m.user_id, u.display_name, m.kind, m.body, m.created_at, UNIX_TIMESTAMP(m.created_at) AS ts FROM group_messages m '
                . 'JOIN users u ON u.id = m.user_id WHERE m.group_id = ? AND m.id > ? ORDER BY m.id LIMIT 200'
            );
            $st->execute([$gid, $after]);
            send_json(['ok' => true, 'messages' => array_map(function ($r) {
                return [
                    'id' => (int)$r['id'], 'user_id' => (int)$r['user_id'], 'name' => $r['display_name'],
                    'kind' => $r['kind'], 'body' => $r['body'], 'created_at' => $r['created_at'], 'ts' => (int)$r['ts'],
                ];
            }, $st->fetchAll())]);
        }
        if ($action === 'messages' && $method === 'POST') {
            rate_limit('message', $uid, 60, 1);
            $b = body();
            $kind = (string)($b['kind'] ?? 'chat');
            if (!in_array($kind, ['chat', 'challenge', 'score'], true)) {
                $kind = 'chat';
            }
            $text = clean_text($b['body'] ?? '', $kind === 'chat' ? 2000 : 20000);
            if ($text === '') {
                fail(400, 'empty_message');
            }
            record_event('message', $uid);
            db()->prepare('INSERT INTO group_messages (group_id, user_id, kind, body) VALUES (?, ?, ?, ?)')
                ->execute([$gid, $uid, $kind, $text]);
            send_json(['ok' => true, 'id' => (int)db()->lastInsertId()], 201);
        }
    }
}

fail(404, 'not_found');
