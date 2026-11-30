import os
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
PROJECT_ENV_FILE = BASE_DIR.parent / ".env"


def _load_project_env():
    """Load local project settings without replacing variables set by the shell."""
    if not PROJECT_ENV_FILE.is_file():
        return
    for raw_line in PROJECT_ENV_FILE.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#"):
            continue
        if line.startswith("export "):
            line = line[7:].lstrip()
        key, separator, value = line.partition("=")
        if not separator:
            continue
        key = key.strip()
        value = value.strip()
        if len(value) >= 2 and value[0] == value[-1] and value[0] in ("\"", "'"):
            value = value[1:-1]
        if key:
            os.environ.setdefault(key, value)


_load_project_env()

SECRET_KEY = os.getenv("DJANGO_SECRET_KEY", "local-development-only-change-before-deploy")
DEBUG = os.getenv("DJANGO_DEBUG", "false").lower() == "true"
ALLOWED_HOSTS = [host.strip() for host in os.getenv("DJANGO_ALLOWED_HOSTS", "localhost,127.0.0.1,testserver,10.0.2.2").split(",")]
ROOT_URLCONF = "config.urls"
INSTALLED_APPS = [
    "admin_api",
    "config.admin_config.PulgaTecAdminConfig",
    "django.contrib.auth",
    "django.contrib.contenttypes",
    "django.contrib.sessions",
    "django.contrib.messages",
    "django.contrib.staticfiles",
    "rest_framework",
    "corsheaders",
]
MIDDLEWARE = [
    "django.middleware.security.SecurityMiddleware",
    "corsheaders.middleware.CorsMiddleware",
    "django.contrib.sessions.middleware.SessionMiddleware",
    "django.middleware.common.CommonMiddleware",
    "django.middleware.csrf.CsrfViewMiddleware",
    "django.contrib.auth.middleware.AuthenticationMiddleware",
    "django.contrib.messages.middleware.MessageMiddleware",
]
CORS_ALLOWED_ORIGINS = os.getenv(
    "CORS_ALLOWED_ORIGINS", "http://localhost:5173,http://127.0.0.1:5173"
).split(",")
TEMPLATES = [
    {
        "BACKEND": "django.template.backends.django.DjangoTemplates",
        "APP_DIRS": True,
        "OPTIONS": {
            "context_processors": [
                "django.template.context_processors.request",
                "django.contrib.auth.context_processors.auth",
                "django.contrib.messages.context_processors.messages",
            ],
        },
    },
]
STATIC_URL = "/static/"
STATIC_ROOT = BASE_DIR / "staticfiles"
PASSWORD_RESET_TIMEOUT = 900
_mail_ready = all(
    os.getenv(name, "").strip()
    for name in ("APP_RECUPERACION_APIKEY", "APP_RECUPERACION_REMITENTE")
)
EMAIL_BACKEND = os.getenv(
    "DJANGO_EMAIL_BACKEND",
    "admin_api.email_backend.BrevoEmailBackend" if _mail_ready else "django.core.mail.backends.console.EmailBackend",
)
DEFAULT_FROM_EMAIL = os.getenv("APP_RECUPERACION_REMITENTE", "no-reply@pulgatec.local")

# En desarrollo unificado, Django y Spring usan el mismo esquema MySQL.
# SQLite queda disponible solo para las pruebas aisladas y migraciones antiguas.
DATABASES = {"default": {"ENGINE": "django.db.backends.sqlite3", "NAME": BASE_DIR / "db.sqlite3"}}
SHARED_DB_ALIAS = "default"
if os.getenv("DJANGO_DB_ENGINE", "sqlite").lower() == "mysql":
    DATABASES["default"] = {
        "ENGINE": "django.db.backends.mysql",
        "NAME": os.getenv("DB_NAME", "BD_Pulgatec"),
        "USER": os.getenv("DB_USER", ""),
        "PASSWORD": os.getenv("DB_PASSWORD", ""),
        "HOST": os.getenv("DB_HOST", "localhost"),
        "PORT": os.getenv("DB_PORT", "3306"),
        "OPTIONS": {"charset": "utf8mb4", "connect_timeout": 5},
    }

LANGUAGE_CODE = "es"
TIME_ZONE = "America/Lima"
USE_TZ = True
DEFAULT_AUTO_FIELD = "django.db.models.BigAutoField"
REST_FRAMEWORK = {
    "DEFAULT_AUTHENTICATION_CLASSES": [],
    "DEFAULT_PERMISSION_CLASSES": ["rest_framework.permissions.AllowAny"],
    "UNAUTHENTICATED_USER": None,
}
USER_API_BASE_URL = os.getenv("USER_API_BASE_URL", "http://localhost:9000").rstrip("/")
INTERNAL_ADMIN_API_KEY = os.getenv("INTERNAL_ADMIN_API_KEY", "")
