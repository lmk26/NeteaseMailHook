# NeteaseMailHook

针对网易邮箱大师（`com.netease.mail`）与网易邮箱（`com.netease.mobimail`）的 Xposed / LSPosed 界面优化模块。

> 说明：`com.netease.mail` 与 `com.netease.mobimail` 为网易同一代码库按不同品牌/渠道构建的包（同版本同签名，业务代码一致），本模块已同时适配两者。

## 已适配宿主与版本

- 网易邮箱大师 `com.netease.mail`（`7.27.3` / versionCode `468`）
- 网易邮箱 `com.netease.mobimail`（`7.27.3` / versionCode `468`）

## 功能列表

- **侧边栏**
  - **去掉推荐工具卡片**：隐藏侧边栏中的「推荐工具」卡片（邮件追踪、替身邮箱、企业邮箱、皮肤设置、好运签），且不留空白占位。
  - **去掉邮积分卡片**：隐藏侧边栏顶部的「邮积分（赚积分赢会员）」卡片。
  - **侧边栏底部设置入口**：在邮箱侧边栏最底部增加「UI 优化设置」入口，支持按分类独立开关各项功能，切换后实时生效，无需重启宿主。
- **「我」页面**
  - **去掉会员卡片**：隐藏顶部「开通超级会员 / 会员中心」横幅卡片。
  - **去掉签到卡片**：隐藏动态出现的签到 / 邮积分任务卡片。
  - **去掉邮箱会员卡片**：隐藏邮箱大师会员、网易邮箱会员、VIP 邮箱与企业邮箱卡片。
- **邮件列表**
  - **隐藏底部筛选栏文字说明**：隐藏筛选栏下方的引导提示文字，并自动收紧底部间距。
  - **禁止滚动时隐藏顶部标题栏**：滚动列表时保持顶部标题栏与分组筛选栏固定显示。
  - **禁止滚动时隐藏底部导航栏**：滚动列表时保持底部导航栏固定显示，并自动上移底部筛选栏避免被导航栏覆盖。
  - **底部筛选栏常驻**：使底部筛选栏始终常驻显示，自动联动调整「写邮件」悬浮按钮位置，并在多选模式下自动让位。
- **静态作用域**：基于 LibXposed Modern API 102（`META-INF/xposed/scope.list` + `staticScope=true`）声明静态作用域，同时保留 Legacy Xposed API 82 兼容入口。

## 安装与使用

1. 安装本模块 APK（`app-debug.apk` 或 `app-release.apk`）。
2. 打开 **LSPosed 管理器**，启用「NeteaseMailHook」（静态作用域已自动锁定 `com.netease.mail` 与 `com.netease.mobimail`，无需手动勾选）。
3. 强制停止并重新打开网易邮箱大师或网易邮箱。
4. 打开侧边栏，点击最底部的「UI 优化设置」即可开关各项功能。

## 开发与扩展

1. 在 `app/src/main/java/io/github/lmk26/neteasemailhook/Features.kt` 的 `Features.ALL` 中追加新的 `Feature` 项，设置界面会自动生成对应开关。
2. 在 `DrawerHooks.kt` 中根据 `Features.isEnabled(context, feature)` 实现对应界面逻辑，并通过 `DrawerHooks.onSettingsChanged()` 支持即时刷新。
3. 本模块针对易盾加固宿主设计，仅 Hook Android 框架层（如 `LayoutInflater.inflate`）配合按 `HostInfo.packageName` 动态解析宿主资源 ID，不直接引用宿主类。
