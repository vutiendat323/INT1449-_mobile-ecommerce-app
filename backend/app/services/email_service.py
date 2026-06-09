"""Async email sending via Gmail SMTP."""

import logging
from email.mime.multipart import MIMEMultipart
from email.mime.text import MIMEText

import aiosmtplib

from app.core.config import settings

logger = logging.getLogger(__name__)


async def send_reset_otp(to_email: str, otp: str) -> None:
    """Send a 6-digit OTP to the user's email for password reset."""
    if not settings.SMTP_USER or not settings.SMTP_PASSWORD:
        logger.warning("SMTP not configured — skipping email send (OTP: %s)", otp)
        return

    subject = "Kutuku — Mã xác nhận đặt lại mật khẩu"
    html = f"""
    <div style="font-family: Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px;">
        <h2 style="color: #6C3BFF; margin-bottom: 8px;">Kutuku</h2>
        <p style="color: #333; font-size: 16px; margin-bottom: 24px;">
            Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản của bạn.
        </p>
        <div style="background: #F4F0FF; border-radius: 12px; padding: 24px; text-align: center; margin-bottom: 24px;">
            <p style="color: #555; font-size: 14px; margin: 0 0 8px;">Mã xác nhận của bạn</p>
            <p style="font-size: 40px; font-weight: bold; letter-spacing: 12px; color: #6C3BFF; margin: 0;">
                {otp}
            </p>
        </div>
        <p style="color: #888; font-size: 13px;">
            Mã có hiệu lực trong <strong>15 phút</strong>.<br>
            Nếu bạn không yêu cầu đặt lại mật khẩu, hãy bỏ qua email này.
        </p>
        <hr style="border: none; border-top: 1px solid #eee; margin: 24px 0;">
        <p style="color: #aaa; font-size: 12px; text-align: center;">
            © 2026 Kutuku E-Commerce. All rights reserved.
        </p>
    </div>
    """

    msg = MIMEMultipart("alternative")
    msg["Subject"] = subject
    msg["From"] = f"{settings.SMTP_FROM_NAME} <{settings.SMTP_USER}>"
    msg["To"] = to_email
    msg.attach(MIMEText(html, "html", "utf-8"))

    try:
        await aiosmtplib.send(
            msg,
            hostname=settings.SMTP_HOST,
            port=settings.SMTP_PORT,
            username=settings.SMTP_USER,
            password=settings.SMTP_PASSWORD,
            start_tls=True,
        )
        logger.info("Reset OTP sent to %s", to_email)
    except Exception as exc:
        logger.error("Failed to send OTP email to %s: %s", to_email, exc)
        raise
