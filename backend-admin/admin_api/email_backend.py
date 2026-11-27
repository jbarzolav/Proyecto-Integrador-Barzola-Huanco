import json
import os
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

from django.core.mail.backends.base import BaseEmailBackend


class BrevoEmailBackend(BaseEmailBackend):
    """Deliver Django emails through the Brevo transactional email API."""

    api_url = "https://api.brevo.com/v3/smtp/email"

    def send_messages(self, email_messages):
        if not email_messages:
            return 0

        api_key = os.getenv("APP_RECUPERACION_APIKEY", "").strip()
        sender_email = os.getenv("APP_RECUPERACION_REMITENTE", "").strip()
        sender_name = os.getenv("APP_RECUPERACION_REMITENTENOMBRE", "PulgaTec").strip()
        if not api_key or not sender_email:
            if self.fail_silently:
                return 0
            raise RuntimeError("Falta configurar el correo de recuperación de Django.")

        sent = 0
        for message in email_messages:
            if self._send_one(message, api_key, sender_email, sender_name):
                sent += 1
        return sent

    def _send_one(self, message, api_key, sender_email, sender_name):
        html_content = next(
            (alternative for alternative, content_type in (message.alternatives or []) if content_type == "text/html"),
            None,
        )
        payload = {
            "sender": {"email": sender_email, "name": sender_name or "PulgaTec"},
            "to": [{"email": address} for address in message.recipients()],
            "subject": message.subject,
            "textContent": message.body,
        }
        if html_content:
            payload["htmlContent"] = html_content

        request = Request(
            self.api_url,
            data=json.dumps(payload).encode("utf-8"),
            headers={
                "accept": "application/json",
                "api-key": api_key,
                "content-type": "application/json",
            },
            method="POST",
        )
        try:
            with urlopen(request, timeout=15) as response:
                if response.status not in (200, 201, 202):
                    raise RuntimeError(f"Brevo respondió con estado {response.status}.")
            return True
        except (HTTPError, URLError, TimeoutError, OSError, RuntimeError) as error:
            if self.fail_silently:
                return False
            status = getattr(error, "code", None)
            detail = f" (HTTP {status})" if status else ""
            raise RuntimeError(f"No se pudo enviar el correo de recuperación{detail}.") from error
