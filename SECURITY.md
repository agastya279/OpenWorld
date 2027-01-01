# Security Policy

## 🛡️ OpenWorld Security Policy

The security of OpenWorld and its users is important. This document explains which versions receive security support and how to report potential vulnerabilities.

## 1. Supported Versions

OpenWorld is currently an alpha-stage project. Security support is as follows:

| Version | Security Support |
|---|---|
|Alpha  v1.4.x | ✅ Supported |
| Alpha 1.3 | ⚠️ Legacy saves readable; no security updates |
| Alpha 1.2 | ❌ Not supported |

## 1.1 Security Measures in v1.4

- **Save integrity:** `.ow` saves carry a magic header, payload length and SHA-256 digest.
  Modified or truncated saves are rejected before being opened.
- **Safe deserialization:** a strict `ObjectInputFilter` allowlist restricts deserialized
  objects to OpenWorld data types and a small set of JDK value/collection classes,
  preventing malicious save files from instantiating arbitrary Java classes.
- **Resource limits:** save files are capped at 64 MB with depth, reference and array
  limits during deserialization.
- **Path safety:** world names are sanitized against path traversal and Windows reserved
  names; deletions are restricted to the configured saves directory.
- **Input validation:** command input length, numeric coordinates and spawn counts are bounded.
- **Verified distribution:** the Windows package has no unsigned self-extracting `.exe`
  (which triggers Windows Defender). `Play OpenWorld.bat` verifies `OpenWorld.jar`
  against a pinned SHA-256 hash before launching the bundled signed Temurin JRE.
  Verify the downloaded ZIP against `downloads/SHA256SUMS.txt`.

Reports concerning unsupported versions are still welcome, but fixes are not guaranteed.

## 2. Reporting a Vulnerability

If you discover a potential security vulnerability, please report it through one of the following channels:

- **GitHub Discussions:** Use the official Security Vulnerability Reporting discussion category.
- **Email:** agastya27naik@gmail.com

For sensitive reports, email is preferred over a public discussion.

Please do not publish sensitive vulnerability details before the developer has had an opportunity to investigate.

## 3. What to Include in Your Report

To help investigate the issue, include as much of the following information as possible:

- **Vulnerability title:** A short summary.
- **Affected version:** The OpenWorld version involved.
- **Description:** Explain the potential security issue.
- **Impact:** Describe what could happen if the issue were exploited.
- **Reproduction steps:** Provide clear, safe steps to reproduce the issue.
- **Evidence:** Include relevant screenshots, logs or error messages.

Please avoid including personal information, passwords or other confidential data.

## 4. What Happens After Reporting?

After receiving a report, the developer will:

1. Review the submitted information.
2. Attempt to verify the reported vulnerability.
3. Assess its potential impact.
4. Decide whether a fix or other action is appropriate.
5. Provide an update when possible.

Submitting a report does not guarantee that the issue will be accepted or fixed.

## 5. Responsible Disclosure

Security researchers and users are requested to:

- Report vulnerabilities responsibly.
- Avoid accessing, modifying or deleting another person's data.
- Avoid disrupting services or systems.
- Avoid sharing working exploits publicly.
- Give the developer a reasonable opportunity to investigate before public disclosure.

Please do not conduct security testing against systems or accounts you do not own or have permission to test.

## 6. Scope

This policy primarily covers security issues affecting the OpenWorld project, including:

- Game files and application behaviour.
- World saving and loading.
- Player data and saved-world integrity.
- Game commands and input handling.
- Build and distribution files.
- Other security-related issues within the project.

General gameplay bugs, feature requests and performance problems should be submitted through the appropriate GitHub issue or discussion categories.

## 7. Contact Information

**Developer:** Agastya Naik

**Email:** agastya27naik@gmail.com

**Repository:** https://github.com/agastya279/OpenWorld

Thank you for helping improve the security, reliability and quality of OpenWorld.

*OpenWorld is an independently developed project. Security reports and responsible disclosures are appreciated.*
