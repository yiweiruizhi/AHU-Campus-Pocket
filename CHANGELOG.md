# 安大课间 · Android 更新日志

共 23 个版本，从移除学院主题的 0.6.0 起收录。点击版本号下载对应的原版 APK。

- **主线**：同包名、同签名，建议直接升级到 [0.7.7](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.7.apk)。Android 通常不支持直接降级。
- **独立**：0.6.0、0.7.4-preview、0.7.5-lake 与主线分开安装，数据不互通。
- 历史版本仅供回顾，旧版教务登录可能已不适用。[查看 SHA-256 校验值](SHA256SUMS.txt)

## 0.7.x

| 下载 APK | 类型 | 更新内容 |
| --- | --- | --- |
| [0.7.7](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.7.apk) | 主线 | **水镜** · 首页加入动态水纹、校徽时钟和下课倒计时。底栏支持拖动切页与回弹；新增安排按钮移到头像旁，六套主题同步调整。 |
| [0.7.6](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.6.apk) | 主线 | **湖畔合入主线** · 合并 0.7.4 的体积和刷新优化、0.7.5 的湖畔界面。沿用主线签名和本地数据格式。 |
| [0.7.5-lake](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.5-lake.apk) | 独立 | **湖畔 · 独立版** · 首页换成校园湖景和随时间变化的钟楼，重新设计电量卡、日程时间线和底栏。独立安装。 |
| [0.7.4-preview](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.4-preview.apk) | 独立 | **性能优化 · 预览版** · 图片改用无损 WebP，安装包缩小约 35%。后台暂停首页定时更新，内容不变时避免重绘。 |
| [0.7.3](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.3.apk) | 主线 | **按类别查看课程** · 取消独立的未修课程汇总，在各类别内展开课程并筛选状态。区分教务未返回明细和没有课程。 |
| [0.7.2](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.2.apk) | 主线 | **未修课程** · 按必修、选修、性质待确认整理未修课程，展示代码和学分，扩展表格导入字段。 |
| [0.7.1](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.1.apk) | 主线 | **独立培养方案页** · 底栏增加培养方案，切换栏目不触发同步。调整已登录门户中的学生端跳转。 |
| [0.7.0](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.7.0.apk) | 主线 | **培养方案** · 从成绩页查看学分进度、课程类别及状态。新增方案同步、本地保存和表格导入。 |

## 0.6.x

| 下载 APK | 类型 | 更新内容 |
| --- | --- | --- |
| [0.6.14](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.14.apk) | 主线 | **保持教务会话** · 跟随实际登录成功的教务站点读取课表、成绩和考试，避免在直连与 WebVPN 会话之间反复切换。 |
| [0.6.13](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.13.apk) | 主线 | **学生端单点登录** · 跟随学校门户提供的学生端单点登录入口，等待学校完成重定向。 |
| [0.6.12](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.12.apk) | 主线 | **识别教务路径** · 识别学生端根路径和同步项目对应的读取页。诊断记录路径类别，不写入查询参数。 |
| [0.6.11](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.11.apk) | 主线 | **新窗口跳转** · 兼容先打开空窗口、再设置教务地址的门户操作。 |
| [0.6.10](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.10.apk) | 主线 | **学生端卡片** · 识别卡片内可单独点击的图标，并区分点击目标和新窗口请求。 |
| [0.6.9](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.9.apk) | 主线 | **手机门户** · 适配校园信息首页、九宫格折叠菜单和手机应用目录。 |
| [0.6.8](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.8.apk) | 主线 | **宽屏应用目录** · 窄屏门户停在业务系统时尝试宽屏布局，补充布局诊断。 |
| [0.6.7](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.7.apk) | 主线 | **业务目录** · 区分栏目标题和可点击入口；业务捷径未展开时继续查找应用中心。 |
| [0.6.6](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.6.apk) | 主线 | **门户往返** · 在智慧安大门户寻找新版教务系统及应用目录，调整 WebVPN 跳转判断。 |
| [0.6.5](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.5.apk) | 主线 | **二次认证** · 区分 WebVPN 登录和教务认证，增加第二步认证状态与失败提示。 |
| [0.6.4](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.4.apk) | 主线 | **学生角色入口** · 识别学生角色选择和学校中转页，增加跳转诊断和 L14 提示。 |
| [0.6.3](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.3.apk) | 主线 | **新版登录按钮** · 适配新版教务登录页的统一认证按钮。 |
| [0.6.2](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.2.apk) | 主线 | **教务入口诊断** · 区分等待登录、等待入口和认证跳转。超时提示 L13，保留本地课表。 |
| [0.6.1](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.1.apk) | 主线 | **主线覆盖更新** · 合入中英文独立切换，兼容原石溪主题的语言设置，保留主线数据和小组件。 |
| [0.6.0](https://github.com/yiweiruizhi/AHU-Campus-Pocket/raw/refs/heads/apk/AHU-0.6.0.apk) | 独立 | **语言与主题分离 · 独立版** · 移除学院主题，保留基础配色与安珑箐主题。界面可单独切换中英文，课程名称保留原文。 |
