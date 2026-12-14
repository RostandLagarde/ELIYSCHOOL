# Putting ELIYSCHOOL on cPanel (no GitHub needed on your side)

1. cPanel → Domains: create the subdomain `eliyschool.ditconsult.net` and note its folder (e.g. `eliyschool.ditconsult.net/`).
2. cPanel → SSL/TLS Status: run AutoSSL so the subdomain has HTTPS (the app only talks over HTTPS).
3. cPanel → MySQL Databases: create a database and a user with a strong password, then add the user to the database with ALL PRIVILEGES.
4. cPanel → File Manager: open the subdomain folder, Upload `ELIYSCHOOL-server-N.zip`, right-click it → Extract, then delete the zip.
5. Open https://eliyschool.ditconsult.net/admin.php and type the database name, user and password (with the cPanel prefix). It saves them on the server and loads all lessons.
6. Check https://eliyschool.ditconsult.net/api/health shows `{"ok":true,...}`, and the home page offers the APK download.

## Updating later
Upload and extract the newer `ELIYSCHOOL-server-N.zip` over the old files (your saved settings in `lib/config.php` are not in the zip, so they stay), then open `admin.php`, type the database password and press **Update lessons**.
