<?php
declare(strict_types=1);

const LEVEL_ORDER = [
    'CLASS_1' => ['Class 1', 'Primary'], 'CLASS_2' => ['Class 2', 'Primary'], 'CLASS_3' => ['Class 3', 'Primary'],
    'CLASS_4' => ['Class 4', 'Primary'], 'CLASS_5' => ['Class 5', 'Primary'], 'CLASS_6' => ['Class 6', 'Primary (FSLC)'],
    'FORM_1' => ['Form 1', 'Lower Secondary'], 'FORM_2' => ['Form 2', 'Lower Secondary'], 'FORM_3' => ['Form 3', 'Lower Secondary'],
    'FORM_4' => ['Form 4', 'Secondary (O Level)'], 'FORM_5' => ['Form 5', 'Secondary (O Level)'],
    'LOWER_SIXTH' => ['Lower Sixth', 'High School (A Level)'], 'UPPER_SIXTH' => ['Upper Sixth', 'High School (A Level)'],
];

function run_import(): array {
    $file = __DIR__ . '/../data/curriculum.json';
    if (!is_file($file)) {
        fail(404, 'no_data_file');
    }
    @set_time_limit(300);
    @ini_set('memory_limit', '512M');
    $raw = file_get_contents($file);
    $data = json_decode($raw, true);
    if (!is_array($data) || !isset($data['subjects'], $data['lessons'], $data['questions'])) {
        fail(400, 'bad_data_file');
    }
    $pdo = db();
    foreach (array_filter(array_map('trim', explode(';', file_get_contents(__DIR__ . '/schema.sql')))) as $sql) {
        $pdo->exec($sql);
    }

    $pdo->beginTransaction();
    $pdo->exec('DELETE FROM levels');
    $insLevel = $pdo->prepare('INSERT INTO levels (id, name, stage, sort_order) VALUES (?, ?, ?, ?)');
    $i = 0;
    $usedLevels = array_unique(array_column($data['subjects'], 'classLevel'));
    foreach (LEVEL_ORDER as $id => $info) {
        $i++;
        if (in_array($id, $usedLevels, true)) {
            $insLevel->execute([$id, $info[0], $info[1], $i]);
        }
    }

    $pdo->exec('DELETE FROM subjects');
    $insSubj = $pdo->prepare('INSERT INTO subjects (id, level_id, name, meta_json, sort_order) VALUES (?, ?, ?, ?, ?)');
    foreach ($data['subjects'] as $n => $s) {
        $insSubj->execute([$s['id'], $s['classLevel'], $s['name'], json_encode($s, JSON_UNESCAPED_UNICODE), $n]);
    }

    // Lessons: keep updated_at for unchanged rows so the app can tell what changed.
    $existing = [];
    foreach ($pdo->query('SELECT id, content_hash FROM lessons') as $r) {
        $existing[$r['id']] = $r['content_hash'];
    }
    $ins = $pdo->prepare('INSERT INTO lessons (id, subject_id, title, sort_order, summary_json, body_json, content_hash) VALUES (?, ?, ?, ?, ?, ?, ?)');
    $upd = $pdo->prepare('UPDATE lessons SET subject_id = ?, title = ?, sort_order = ?, summary_json = ?, body_json = ?, content_hash = ?, updated_at = NOW() WHERE id = ?');
    $seen = [];
    $changed = 0;
    foreach ($data['lessons'] as $l) {
        $body = json_encode($l, JSON_UNESCAPED_UNICODE);
        $hash = isset($l['hash']) && is_string($l['hash']) && $l['hash'] !== '' ? substr($l['hash'], 0, 40) : sha1($body);
        $summary = json_encode([
            'id' => $l['id'], 'subjectId' => $l['subjectId'], 'orderIndex' => $l['orderIndex'],
            'title' => $l['title'], 'durationMinutes' => $l['durationMinutes'] ?? 40,
        ], JSON_UNESCAPED_UNICODE);
        $seen[$l['id']] = true;
        if (!isset($existing[$l['id']])) {
            $ins->execute([$l['id'], $l['subjectId'], $l['title'], (int)$l['orderIndex'], $summary, $body, $hash]);
            $changed++;
        } elseif ($existing[$l['id']] !== $hash) {
            $upd->execute([$l['subjectId'], $l['title'], (int)$l['orderIndex'], $summary, $body, $hash, $l['id']]);
            $changed++;
        }
    }
    $removed = 0;
    $del = $pdo->prepare('DELETE FROM lessons WHERE id = ?');
    foreach ($existing as $id => $_) {
        if (!isset($seen[$id])) {
            $del->execute([$id]);
            $removed++;
        }
    }

    $pdo->exec('DELETE FROM questions');
    $insQ = $pdo->prepare('INSERT INTO questions (id, subject_id, lesson_id, body_json) VALUES (?, ?, ?, ?)');
    foreach ($data['questions'] as $q) {
        $insQ->execute([$q['id'], $q['subjectId'], $q['lessonId'] ?? null, json_encode($q, JSON_UNESCAPED_UNICODE)]);
    }

    $version = sha1($raw);
    $pdo->prepare("REPLACE INTO meta (k, v) VALUES ('content_version', ?)")->execute([$version]);
    $pdo->commit();

    return [
        'content_version' => $version,
        'levels' => count($usedLevels),
        'subjects' => count($data['subjects']),
        'lessons' => count($data['lessons']),
        'lessons_changed' => $changed,
        'lessons_removed' => $removed,
        'questions' => count($data['questions']),
    ];
}
