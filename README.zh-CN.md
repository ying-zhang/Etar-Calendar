# Etar Calendar 中文版

这是 [Etar Calendar](https://github.com/Etar-Group/Etar-Calendar) 的中文本地化与适配 fork，源码仓库为 [ying-zhang/Etar-Calendar](https://github.com/ying-zhang/Etar-Calendar)。应用包名是 `cn.ying.etar`，基于 Android Calendar Provider 工作，可以读取系统中其他日历应用提供的日历。

## 功能

- 月、周、日和日程视图，以及日历小组件
- 中英文界面和 Material 主题
- 离线日历、CalDAV 日历和 ICS 导入导出
- 中国农历、节气、传统节日、节假日和调休显示
- 日期推算工具
- 节假日在线数据按个人接口、Apple iCloud、小米 MIUI 顺序尝试，失败时使用 APK 内置规则

节假日数据项目：[ying-zhang.cn/jiejiari/](https://ying-zhang.cn/jiejiari/)。原始整理项目为 [NateScarlet/holiday-cn](https://github.com/NateScarlet/holiday-cn)，其数据和 MIT 许可文件分别保留在个人数据仓库与应用中。

## 项目质量评估

Etar 上游是成熟的开源日历应用，使用 GPLv3，保留 AOSP 和 Etar 的版权声明，具备较完整的单元测试、Gradle 构建和多语言资源。当前 fork 已通过本机 debug 构建和 release 构建，并保留上游测试代码。

当前版本的主要维护注意点：

- release 构建默认不启用 R8 混淆，便于排查中文适配问题；发布前应单独评估体积和反编译风险。
- Gradle lint 的 `abortOnError` 按上游兼容设置关闭，构建成功不等于没有全部 lint 提示。
- 节假日联网刷新是 best effort，网络不可用时仍依赖内置规则。
- 当前版本包含 LineageOS 分支的界面改动，与 Etar 上游的抽屉日历集成存在差异；上游变更记录见 [UPSTREAM_REVIEW.md](UPSTREAM_REVIEW.md)。

## 本地构建

需要 Android SDK API 36、JDK 21 和网络可用的 Gradle wrapper。当前独立 fork 的 CI 构建基线为 API 36；本机测试包可以使用更高的 SDK：

```sh
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

release 签名配置读取 `.local/signing/release.properties`，该目录已被忽略，私钥不应提交到仓库。GitHub Actions release 工作流使用仓库加密 secrets 恢复同一签名文件。

## GitHub Actions

- `android.yml`：push、pull request 和手动触发 debug 构建。
- `release.yml`：推送 `v*` 标签或手动触发 release 构建，并上传签名 APK artifact。

## 许可证

日历应用主体使用 GPLv3，上游许可证和版权声明保留。农历库使用 MIT，许可证文件位于 `app/src/main/assets/licenses/`。Android/AOSP 部分文件继续保留 Apache 2.0 声明。

签名证书指纹见 [signing/release-certificate.json](signing/release-certificate.json)。仓库不保存私有 keystore。
