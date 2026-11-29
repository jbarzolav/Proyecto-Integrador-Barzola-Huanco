#!/usr/bin/env python
import os
import sys


def main():
    # Las pruebas crean tablas temporales propias y nunca deben tocar MySQL local.
    if len(sys.argv) > 1 and sys.argv[1] == "test":
        os.environ["DJANGO_DB_ENGINE"] = "sqlite"
    os.environ.setdefault("DJANGO_SETTINGS_MODULE", "config.settings")
    from django.core.management import execute_from_command_line
    execute_from_command_line(sys.argv)


if __name__ == "__main__":
    main()
