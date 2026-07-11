# Contributing / 开发与贡献指南

感谢你改进 ExamSignalScanner。提交代码前，请先理解项目的核心边界：它记录和比较无线信号，所有重点标记都只用于人工复查，不能被改写成自动违规判定。

## 开发环境

- JDK 17
- Android SDK 36
- Android Studio 或命令行 Android SDK 工具
- Git

```bash
git clone https://github.com/JiexiaoZhang1/ExamSignalScanner.git
cd ExamSignalScanner
./gradlew test
./gradlew assembleDebug
```

## 修改原则

- 保持房间之间的数据隔离；
- 新增重点规则时，写清触发条件、误报来源和用户可见措辞；
- 不把 RSSI 转换成未经校准的米数；
- 不增加隐式数据上传、分析 SDK 或外部账号依赖；
- 如果必须增加网络功能，PR 必须说明数据、目的、端点、保留和用户控制；
- Android 版本差异要通过权限分支或明确的最低版本处理；
- 数据库 schema 变化必须增加 migration 和测试；
- UI 文案优先使用“提示、可能、复查”，避免“确认、识别出作弊”等过度结论。

## 测试要求

根据修改范围执行：

```bash
./gradlew test
./gradlew assembleDebug
```

以下修改需要额外证据：

| 修改 | 建议验证 |
| --- | --- |
| Wi-Fi/BLE 扫描 | 至少一台实体 Android 设备和 logcat |
| 权限流程 | Android 11、12、13+ 的代表版本 |
| Compose 页面 | 手机尺寸截图和可滚动内容检查 |
| Room schema | Migration test 和旧数据库升级 |
| 导出格式 | CSV 转义、JSON 解析和字段兼容性 |
| 重点规则 | 正例、反例和边界阈值单元测试 |

## 隐私与素材

- 不提交真实考场导出、SSID、BSSID、BLE 地址或广播数据；
- 截图前使用模拟器或经过授权的测试标识；
- 不提交 `local.properties`、keystore、`.env`、API key、token 或证书；
- 在 PR 描述中说明测试素材是否为模拟数据；
- 日志和测试 fixture 应使用明显的虚构值。

## Pull Request 清单

- [ ] 修改范围单一，未带入 IDE、构建目录或本机配置
- [ ] 新行为有测试，或解释了无法自动测试的原因
- [ ] `./gradlew test` 通过
- [ ] `./gradlew assembleDebug` 通过
- [ ] 用户可见行为已更新中英文文档
- [ ] 没有真实无线标识、凭据或密钥
- [ ] 没有把启发式提示描述为确定结论

提交贡献表示你确认有权提交这些内容。当前仓库未授予开源许可证；接受贡献不会自动改变仓库的授权状态。

## English Notes

Keep changes scoped, preserve room isolation, test every new heuristic with positive and negative cases, and never describe a review flag as proof of misconduct. Do not add hidden uploads or analytics. Redact all real wireless identifiers and never commit local configuration, signing keys, tokens, or credentials. Run `./gradlew test` and `./gradlew assembleDebug` before opening a pull request.

