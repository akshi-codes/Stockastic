# Security Guidance

## Secrets

Never commit passwords, access tokens, refresh tokens, private keys, certificates, database
credentials, API keys, KYC documents, or personal data.

Use environment variables or an approved secret provider for local and deployed configuration.
Use `.env.example` only for non-secret variable names and safe example values. Keep real `.env`
files outside version control.

## Sensitive data

Do not place credentials, OTP values, KYC documents, bank-account data, or personal information in
logs, test fixtures, screenshots, issue descriptions, merge requests, or generated build output.

## Reporting

Do not disclose security vulnerabilities in public issues. Report them through the project’s
approved private security channel and include reproduction details only when necessary.
