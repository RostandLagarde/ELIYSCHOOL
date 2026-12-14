<?php
// admin.php writes config.php on first setup (or the optional deploy workflow does).
// Never commit a real config.php.
return [
    'db_host' => 'localhost',
    'db_name' => '__DB_NAME__',
    'db_user' => '__DB_USER__',
    'db_pass' => '__DB_PASSWORD__',
];
