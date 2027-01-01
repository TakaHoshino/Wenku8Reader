# 贡献指南

## 提交信息规范（Conventional Commits）

版本号由 GitHub Actions 根据提交信息和手动触发时的 `version_bump` 策略计算，请遵循以下前缀：

| 前缀 | 触发版本升级（默认 `auto`） | 示例 |
|---|---|---|
| `feat:` | 修订号 +1（1.0.0 → 1.0.1）；**小功能不再自动升次版本** | `feat: 新增阅读统计` |
| `fix:` / `perf:` | 修订号 +1（1.0.0 → 1.0.1） | `fix(reader): 修复音量键方向` |
| `BREAKING CHANGE` / `feat!:` | 主版本 +1（1.x → 2.0.0） | `feat!: 重构数据层` |
| 其他（docs/refactor/style/test/chore/ci） | 不触发自动发布 | `docs: 更新 README` |

规则：
- 单行提交：`类型(可选范围): 描述`，如 `feat(bookcase): 新增排序`。
- 提交描述用中文，简洁明了。
- `minor`（次版本 Y）只在手动运行工作流时明确选择；普通 `feat:` 不会触发。
- 未按规范提交不会导致构建失败，但对应内容不会进入自动发布的更新日志。

## 发布流程（手动触发）

在 GitHub **Actions** 中手动运行 `Release`（详见 `VERSIONING.md` 与 `.github/workflows/release.yml`）：

1. 选择 `version_bump`：
   - `auto`（默认）：破坏性变更升主版本；`feat` / `fix` / `perf` 只升修订号；其余提交跳过发布
   - `patch` / `minor` / `major`：明确指定升级级别；计划内阶段版本才选择 `minor`
2. 构建并校验正式签名 APK（versionCode 为时间基准分钟偏移值）
3. 打 `vX.Y.Z` 标签并推送
4. 生成更新日志并发布 GitHub Release（附 APK）

`Dev Build` 同样为手动触发，并采用相同的版本规则与 `-dev.<N>` 后缀。无需手动改 `build.gradle.kts` 版本号；本地构建回退使用 `gradle.properties` 的 `VERSION_NAME` / `VERSION_CODE`。
