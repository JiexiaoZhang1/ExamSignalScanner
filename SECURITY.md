# Security Policy / 安全说明

## Supported version

The current public demo line is `0.1.x`. This is an evaluation project, not a production-certified security product.

当前公开 demo 版本线为 `0.1.x`。它是评估项目，不是经过生产安全认证的产品。

## Reporting a vulnerability

Please use GitHub's private vulnerability reporting for this repository when available. Do not open a public issue containing an exploit, signing material, real exam-room exports, SSIDs, BSSIDs, BLE addresses, or personal data.

如果需要报告漏洞，请优先使用仓库的 GitHub Private Vulnerability Reporting。不要在公开 issue 中提交利用细节、签名材料、真实考场导出、SSID、BSSID、BLE 地址或个人信息。

Include:

- affected version and Android version;
- device model or emulator image;
- minimal reproduction steps;
- expected and observed behavior;
- redacted logs or screenshots;
- impact and any known workaround.

请提供受影响版本、Android 版本、设备型号、最小复现步骤、预期与实际行为、脱敏日志/截图、影响和临时规避方式。

## Secrets policy

This project requires no API key. Never commit:

- GitHub tokens or personal access tokens;
- `.env`, `secrets.properties`, or credential files;
- Android keystores, signing passwords, or certificates;
- cloud service configuration containing usable credentials;
- real inspection exports.

The repository `.gitignore` blocks common local and signing files, but contributors must still inspect staged changes before every commit.

## Release warning

The `v0.1.0` APK is debug-signed and intended only for demonstration and testing. A production build requires a controlled release keystore, disabled debugging, backup-policy review, dependency review, and physical-device security testing.

