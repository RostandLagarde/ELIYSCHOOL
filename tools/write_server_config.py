"""Write server/public/lib/config.php from the sample, using DB_* environment variables (GitHub secrets)."""
import os, sys

def php_str(v: str) -> str:
    return v.replace("\\", "\\\\").replace("'", "\\'")

src, dst = sys.argv[1], sys.argv[2]
text = open(src, encoding="utf-8").read()
for key, env in (("__DB_NAME__", "DB_NAME"), ("__DB_USER__", "DB_USER"), ("__DB_PASSWORD__", "DB_PASSWORD")):
    value = os.environ.get(env, "")
    if not value:
        sys.exit(f"{env} is not set")
    text = text.replace(key, php_str(value))
host = os.environ.get("DB_HOST", "localhost")
text = text.replace("'db_host' => 'localhost'", "'db_host' => '" + php_str(host) + "'")
with open(dst, "w", encoding="utf-8") as fh:
    fh.write(text)
os.chmod(dst, 0o600)
