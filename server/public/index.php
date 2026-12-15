<?php
$apk = __DIR__ . '/downloads/ELIYSCHOOL.apk';
$has = is_file($apk);
$size = $has ? round(filesize($apk) / 1048576, 1) : 0;
$date = $has ? date('j M Y', filemtime($apk)) : '';
?><!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>ELIYSCHOOL – Learn the Cameroon curriculum</title>
<style>
  body{margin:0;font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;background:#f6f7f4;color:#1d2a22}
  main{max-width:640px;margin:0 auto;padding:48px 20px}
  h1{font-size:2rem;margin:0 0 8px;color:#0b6b3a}
  p{line-height:1.55}
  .btn{display:inline-block;background:#0b6b3a;color:#fff;text-decoration:none;padding:14px 22px;border-radius:10px;font-weight:600}
  .muted{color:#5d6b62;font-size:.92rem}
  ul{padding-left:20px;line-height:1.7}
</style>
</head>
<body>
<main>
  <h1>ELIYSCHOOL</h1>
  <p>Lessons, points to memorise and exercises for the Cameroon Anglophone curriculum, from Class 1 to Upper Sixth.</p>
  <ul>
    <li>Open a lesson once with internet, then study it offline.</li>
    <li>Practice quizzes, FSLC and GCE preparation.</li>
    <li>Private study groups that only invited members can join.</li>
  </ul>
  <?php if ($has): ?>
    <p><a class="btn" href="downloads/ELIYSCHOOL.apk">Download the Android app</a></p>
    <p class="muted">Version of <?= htmlspecialchars($date) ?> · <?= $size ?> MB. On your phone, allow installs from your browser when asked.</p>
    <p class="muted">Share this short link: <strong>eliyschool.ditconsult.net/app</strong></p>
  <?php else: ?>
    <p class="muted">The app download will appear here soon.</p>
  <?php endif; ?>
</main>
</body>
</html>
