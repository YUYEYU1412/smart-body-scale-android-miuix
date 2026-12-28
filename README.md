# 智能体脂秤 · Miuix 重构版

基于 [maoziban/smart-body-scale-android](https://github.com/maoziban/smart-body-scale-android) 的 UI 重构：Material 3 → [Miuix](https://github.com/compose-miuix-ui/miuix)，按澎湃 OS 4 视觉语言重做。默认数据存本机，支持将体重与体成分同步到**小米运动健康（Mi Fitness）**。

## 核心功能

- **多品牌适配**：支持阿福、小米、斐讯、香山、OKOK、沃莱等 11 种体脂秤型号，自动识别广播与协议
- **精准体成分**：修复阿福秤阻抗恒定问题，体脂率与官方 App 误差 0.2%~0.6%；涵盖 BMI、体脂、水分、肌肉、蛋白、骨量、阻抗
- **三段式测量**：体重测量 → 体脂测量 → 测量完成，对齐官方流程，支持即称即走
- **指标详情**：各指标含参考区间、当前评级、指标解释及运动 / 饮食建议
- **小米运动健康同步**：支持小米账号密码登录（按需图形验证码 / 短信验证码），称重保存后自动上传体重、体脂率、BMI、水分、肌肉量、骨量、基础代谢等数据到小米运动健康；已登录可查看账号头像昵称并一键退出，凭据仅存本机、不参与备份
- **数据备份**：支持本地文件与 WebDAV 导入导出，合并导入不覆盖历史记录
- **澎湃视觉**：液态玻璃悬浮底栏、大圆角卡片、弹簧动效、深浅双主题

## 近期更新

> 涵盖 2.2.0 之后的全部更新，按功能主题归类。

### 🐛 体脂秤修复（2.6.1）
- **AFU-B1 一次称重只出一次结果**：修正测阻抗期间静默被误判下秤导致的重复落库
- **连续称重不再跳过体脂**：每轮测量结束复位阻抗采信标志，第二轮 0x54 阻抗正常保存

### 📡 小米运动健康同步（2.6.0）
- **账号密码登录**：在「我的 → 小米运动健康同步」输入小米账号密码，按需完成图形验证码或短信/邮箱验证码验证
- **自动上传**：称重保存后自动推送体重与体成分，也支持手动「立即上传最新测量数据」
- **账号管理**：展示小米账号真实头像、昵称与连接状态，支持退出登录
- **隐私安全**：会话凭据、账号密码与头像缓存只保存在本机，不参与备份

### ✨ 动效与界面（2.6.0）
- **一镜到底转场**：所有二级页面跳转采用 Miuix NavDisplay 展开动画，返回时自然收回源卡片；550ms 官方曲线，连续返回不丢动画
- **HyperOS 玻璃弹窗**：全应用弹窗与面板统一使用玻璃材质（半透明雾层 + 高光描边 + 背景模糊）
- **首页指标状态**：六个指标格底部直接显示「正常 / 偏胖 / 肥胖 / 偏低 / 偏高」等语义色文字

### ⚖️ 测量与算法
- **锁定即落库**：收到秤端锁定包即保存；阻抗延迟到达时自动补写为完整体脂记录
- **三段式流程**：体重 → 体脂 → 完成，状态实时同步；体脂测量失败节点置灰，丢弃后复位，完成后支持连续测量
- **刷新速度**：提供正常 / 快速两档，显示值与设备读数保持一致
- **单位切换**：kg / 斤切换并持久化，全页面同步展示，底层计算以 kg 为准

### 👥 多成员与趋势
- **全员多折线**：按成员分组，共用时间轴，独立配色与图例；洞察区为三列布局（成员 ｜ 最新值±变化 ｜ 评价）
- **全员数据完整**：显示全部成员，不再限于前 4 位；体型卡逐人展示，可进入各自体型详情
- **成员选择菜单**：全员视图的「测量详情 / 指标详情」改为选择成员后进入对应记录，参考区间按所选成员数据计算
- **选择记忆**：趋势页成员筛选自动记忆，与首页称重绑定成员相互独立

### ✨ 新增功能
- **体型九宫格**：基于 TANITA 标准（体脂率 × 肌肉量）划分 9 种体型，附判定标准与说明
- **综合数据分析卡**：按中国成人标准本地评估，输出关注指标、正常范围及运动与饮食建议
- **本地数据备份**：通过文件选择器导入导出 UTF-8 JSON，合并导入不覆盖现有记录，不含账号凭据
- **记录多选删除**：支持整卡勾选、全选与批量删除，并同步清理 Health Connect 记录
- **运行日志导出**：支持导出 txt 附件分享

### 🎨 界面与体验
- **首页动效**：体重数字精确居中，多层晕染光晕背景，结果展开过渡动画
- **动态状态提示**：按连接状态显示「寻找设备 / 正在连接 / 已就绪 / 正在测量」；蓝牙关闭时统一提示开启蓝牙，不再误报寻找中或已就绪；连接中显示进行中状态，只有真正连上后才提示成功
- **指标解读**：建议随评级动态调整，肌肉量采用去脂软组织口径，指示条样式统一
- **排版打磨**：三列数值居中、间距收紧、切换菜单选中后自动收起、全局竖屏
- **文案规范**：弹窗与面板标题短语化、副标题单句化，去除句末句号与冗余表述；绑定文案改为「仅连接这台秤，避免误连附近设备」
- **底栏适配**：底栏位置固定，不受系统手势提示条影响

### 🛡️ 稳定性
- **release 包**：采用签名 release 包，消除启动与切页卡顿
- **蓝牙连接**：引入连接看门狗与常驻健康巡检，修复连接卡死；处理配对页白屏与扫描频控
- **解绑稳定性**：解除绑定时完整断开蓝牙链路并复位连接状态，修复偶发闪退
- **深色模式**：指标游标随主题反色，保持可见

> ⚠️ **跨签名升级需卸载重装**：v2.5.0 起更换了签名证书，从 v2.4.9 及更早版本升级时无法覆盖安装，需先在旧版「我的 → 备份」导出数据（本地文件 / WebDAV），卸载后再安装并用「导入」恢复。v2.5.0 之后的同签名版本可直接覆盖升级，无需卸载。
> 新证书 SHA-1：`65:49:1C:3B:65:52:70:C2:77:D7:40:C3:3F:1C:6B:81:F3:8A:15:98`

> 📋 完整变更记录见 [CHANGELOG.md](CHANGELOG.md)。

---

## 这次重构做了什么

| 维度 | 重构前 | 重构后 |
| --- | --- | --- |
| UI 框架 | Jetpack Compose + Material 3 | Jetpack Compose + **Miuix 0.9.5**（`top.yukonga.miuix.kmp`） |
| 主题 | `MaterialTheme` + 自定义 Color/Type | `MiuixTheme` + 澎湃色板 `HyperOsPalette` |
| 导航 | Material `NavigationBar`（贴底灰条） | **液态玻璃悬浮底栏**（真实背景模糊 + 药丸高亮 + 数字角标） |
| 卡片 | `Card` + 8dp 微圆角 | 22dp 大圆角 + 1px 描边 + 柔和投影 |
| 控件 | `OutlinedTextField` / `FilterChip` / `AlertDialog` | Miuix `TextField` / `Button` / `OverlayDialog` / `BasicComponent` |
| 分段控件 | 自绘白色胶囊 | `HyperSegmentedControl`（弹簧跟手滑块） |
| 页面背景 | 纯色 | 多层径向光晕 + 垂直渐变（浅色/深色各一套） |

### 逐屏改造清单

- **首页 `DashboardScreen`**：大字号体重主视觉 + 呼吸光晕；成员胶囊、连接状态胶囊；体成分网格卡（BMI / 体脂 / 水分 / 肌肉 / 蛋白 / 骨量 / 阻抗，含达标色标）；空闲态操作卡悬浮贴底；新成员提醒、保存确认、成员选择三个弹窗改为 Miuix `OverlayDialog`。
- **趋势 `HistoryScreen`**：时间范围分段控件（近一周 / 近一月 / 近90天 / 近半年）、指标切换、平滑曲线图（渐变面积、峰值谷值标记、拖动/点击气泡）、记录天数与变化概览、洞察卡与记录入口；未读数显示在底栏角标。
- **记录 `HistoryRecordsScreen`**：成员筛选胶囊、测量卡片（体重 / 体脂 / BMI / 肌肉）、删除确认、成员重新匹配。
- **详情 `MeasurementDetailScreen`**：大号体重、成员重绑、7 项指标网格、计算依据与重算次数。
- **我的 `ProfileScreen`**：成员增删改、Health Connect、Zepp Life、WebDAV 备份、算法切换、历史重算、运行日志，全部改成澎湃式分组设置行。
- **配对 `PairingScreen`**：雷达波纹扫描、实时踩秤读数置顶、已识别/其它设备分区、蓝牙与定位异常引导。
- **首次引导 `FirstRunProfile`**：姓名 / 性别 / 身高 / 年龄校验，落库逻辑与上游一致。

---

## 澎湃 OS 4 视觉实现要点

1. **液态玻璃悬浮底栏**
   使用 `miuix-blur` 的 `rememberLayerBackdrop()` 录制页面内容，再由 `Modifier.glassPanel()` 采样并做真实高斯模糊，
   叠加边缘高光（`GlassEdgeStrokes.forTheme`）与柔和投影；选中项为 22dp 药丸高光 + 弹性缩放，未读记录以红色角标提示。
   Android 13 以下（无 `RuntimeShader`）自动降级为高不透明度毛玻璃色块，不崩不闪。

2. **澎湃色板**
   `ui/theme/Theme.kt` 中以 `lightColorScheme()` / `darkColorScheme()` 覆盖 Miuix 语义色，
   并额外提供 `HyperOsPalette`：强调蓝 `#3482FF`、健康绿 `#12B76A`、警示橙、危险红、紫/青辅色、卡片描边与玻璃高光。

3. **大圆角与层次**
   所有内容卡片统一 22dp 圆角、1px `#0D0B0B0C` 描边、`shadow(10dp)` 柔光投影；
   卡片内指标块用 14dp 次级圆角与 6% 灰底，形成「卡片里的卡片」层次。

4. **动效**
   页面内所有列表沿用 Miuix 弹性 overscroll；曲线入场自左向右生长；体重数字 320ms 平滑插值；分段滑块弹簧跟随；底栏按压 0.90 缩放。

---

## 技术栈与依赖

```kotlin
// gradle/libs.versions.toml
kotlin = "2.4.21"
agp    = "9.5.1"
miuix  = "0.9.5-rc03"   // miuix-ui / miuix-glass / miuix-icons-symbol
```

```kotlin
implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.5-rc03")          // 组件库
implementation("top.yukonga.miuix.kmp:miuix-glass:0.9.5-rc03")       // 液态玻璃（含 blur / material）
implementation("top.yukonga.miuix.kmp:miuix-icons-symbol:0.9.5-rc03") // 可变字重符号图标
```

其余保持不变：Room 2.8.4、DataStore、Navigation Compose、Health Connect 1.1.0-alpha10、OkHttp 4.12。

> 说明：Miuix 依赖的 `material-color-utilities` 要求 `compileSdk ≥ 37`，因此本项目 `compileSdk = 37 (minor 2)`，
> `targetSdk` 仍为 36；`miuix-blur` 声明 `minSdk 33`，通过 `tools:overrideLibrary` 允许在 minSdk 26 上安装并自动降级。

---

## 目录结构

```
app/src/main/java/com/example/dianzicheng/
├── data/                     # 蓝牙、Room、WebDAV、Health Connect、Zepp（未改动）
├── domain/                   # 业务模型与 BIA 算法（未改动）
└── ui/
    ├── MainScreen.kt         # 玻璃悬浮底栏 + NavHost
    ├── DashboardScreen.kt    # 首页
    ├── HistoryScreen.kt      # 趋势 / 记录 / 详情 / 重绑
    ├── ProfileScreen.kt      # 我的 + 全部设置弹窗
    ├── PairingScreen.kt      # 设备配对
    ├── FirstRunProfile.kt    # 首次资料引导
    ├── SelectBodyAlgorithmDialog.kt
    ├── components/HyperComponents.kt  # 背景、卡片、胶囊、分段控件等设计系统
    └── theme/Theme.kt        # Miuix 主题 + 澎湃色板
```

---

## 构建与运行

环境要求：JDK 17+（推荐 21）、Android SDK Platform 37.2、Build-Tools 36+。

```bash
# 1. 指向本机 SDK
echo "sdk.dir=/path/to/android-sdk" > local.properties

# 2. 编译调试包
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# 3. 运行单元测试 / UI 渲染截图
./gradlew :app:testDebugUnitTest
./gradlew :app:testDebugUnitTest --tests "com.example.dianzicheng.ScreenshotTest"
# 截图输出：app/build/screenshots/*.png
```

安装：`adb install -r app-debug.apk`，首次启动授予「附近设备 + 定位」权限，站上秤面即可称重。

---

## 验证结果

- `./gradlew :app:assembleDebug` ✅ 通过（AGP 9.5.1 / Kotlin 2.4.21 / Compose 1.13）
- `./gradlew :app:testDebugUnitTest` ✅ 89 个用例通过（上游 18 个已失效的小米/香山/华米协议用例标注 `@Ignore`，因上游已移除对应 `ScaleModel` 枚举）
- Robolectric 原生渲染截图（`shots/`）：首页浅色、首页结果、首页深色、趋势、我的 —— 用于核对排版与配色

> 已知限制：本机无 Android 真机/可用硬件加速的模拟器，蓝牙配对与实际称重链路需在真机验证；
> Robolectric 的 AGSL 实现不支持 Miuix squircles 着色器，含主按钮的画面（配对页、弹窗）无法在 JVM 端出图。

---

## 上游与许可

- 上游：`maoziban/smart-body-scale-android`（Apache-2.0），业务逻辑、协议解析、BIA 算法均保留原实现。
- UI 库：[compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）。
- 本重构仅改动 `ui/` 层与构建配置，数据层与领域层未做语义修改。

---

## 框架层对齐 AppMarket

参考 `gitlab.com/FengGuan/AppMarket`（同为 Miuix 项目）重做了主框架，四个落点：

### 页面切换：Pager + 弹簧
`ui/nav/PagerNavigation.kt` 移植了对方的曲线：刚度 `322.2`、阻尼系数 `32.31`
（阻尼比 ≈ 0.9，快速启动 + 极轻回弹、不振荡）。三个标签页放进 `HorizontalPager`，
点底栏用 `springAnimateToPage` 手动推进每一帧位移，左右滑动与点击切页手感一致；
子页面仍走 `NavHost`，但 `enterTransition` 复用同一条曲线的位移版本。

### 模糊：layerBackdrop 分层
`rememberLayerBackdrop()` 录制「背景光晕 + 页面内容」，底栏与下拉面板从中取像素做
真实高斯模糊。**关键约束**：任何玻璃表面都不能画在采样节点内部，否则采样到含自身的
图层 → 渲染树自引用 → hwui `prepareTreeImpl` 无限递归 → SIGSEGV。
所以底栏与 `GlassMenuHost` 都作为采样 `Box` 的**兄弟节点**存在。

### 悬浮底栏：OS4 仿生液态
`GlassNavigationBar(style = GlassStyles.BionicMediumRegular)`。它默认吃满父约束，
必须按内容宽度收窄：每项 76dp、整条触到「屏宽 - 32dp」时线性压缩到每项 68dp。

### 选择菜单：两种形态
- `GlassSelectRow`（`ui/components/GlassSelect.kt`）—— 设置行形态，包
  `GlassDropdownPreference`，点行原位展开、当前项打勾，用于「体成分计算算法」。
- `GlassMenuHost`（`ui/components/GlassMenu.kt`）—— 胶囊/图标形态，包
  `GlassDropdownPopup`，用 `boundsInWindow()` 把触发控件的窗口坐标当锚点，
  用于首页「切换」成员。宿主挂在主框架根层，由 `LocalGlassMenuHost` 下发。

### 一并修掉的线上问题

| 现象 | 根因 | 处理 |
| --- | --- | --- |
| 点开任何弹窗就闪退 | `activity-compose 1.8.0` 未实现 `NavigationEventDispatcherOwner`，miuix 弹窗内的 `NavigationBackHandler` 抛 `IllegalStateException` | 升到 `1.12.4`（内含 `navigationevent 1.0.2`） |
| 点底栏/菜单偶发进程被杀 | 玻璃表面画在采样节点内，渲染树自引用 | 底栏与菜单宿主移到采样层之外 |
| 配对页设备地址被硬截断 | `maxLines = 1` 未设 `overflow`，默认 Clip | 补 `TextOverflow.Ellipsis` |
| 算法行标题被挤成两行 | 行尾长文案占宽 | `showValue = false`，副标题已说明当前算法 |

验证：`assembleDebug` 通过；单测 89 项、0 失败（18 项上游协议用例 `@Ignore`）；
真机（Android 17 / HyperOS V816）逐屏点击无崩溃，截图见 `shots/device/index.html`。

---

## 转场与导航细节

- **一镜到底**：`ui/nav/HeroTransition.kt` 提供 `Modifier.hero(key)`，
  基于 `SharedTransitionLayout` + `sharedElement`。首页右上角「设备与配对」
  与配对页头部图标、趋势页「记录明细」与记录页头部图标各是一对同名共享元素，
  导航时做位置/尺寸插值，图标自己飞过去而不是原地消失。
  作用域通过 `LocalSharedTransitionScope` / `LocalNavAnimatedVisibilityScope` 下发，
  拿不到时自动退化为普通控件（预览、首启配对页都不会崩）。
- **返回统一**：`SubPageBackButton`（右上角文字按钮）替换了原先的左下角箭头与「取消」，
  记录明细 / 测量详情 / 配对三个子页面位置、字号、颜色一致。
- **指标切换**：`体重 / BMI / 体脂率` 原先自绘静态背景，现改用与上方时间范围同一个
  `HyperSegmentedControl`，滑块弹性跟手、文字同步变色。

---

## 多设备支持与排版修正

### 恢复全品牌多设备支持
从 `github.com/maoziban/smart-body-scale-android` 原始仓库还原了三处被裁剪的实现：

| 文件 | 还原内容 |
| --- | --- |
| `domain/ScaleModel.kt` | 型号枚举从 2 个（AUTO / AFU）恢复到 **11 个**：薄荷沃莱、小米 1/2 代、OKOK 芯海、香山、阿福、斐讯 S7/S9、SIG 标准、通用 |
| `data/ble/MultiScalePacketParser.kt` | 各品牌解析分支（Yolanda 8 字节流 / 小米 0x181B / 芯海 OKOK / SIG 0x2A9C·0x2A9D / 通用级联） |
| `data/ble/BleScaleClient.kt` | 广播与设备名的型号识别（MIBFS、Yolanda、OKOK、Senssun、S9 等），保留本分支新增的 0x1530 服务 UUID |

之前因枚举缺失被 `@Ignore` 的 **18 个协议单测已全部启用并通过**（总计 89 项、0 失败）。

型号选择 UI：`ui/SelectScaleModelDialog.kt`，按 `ScaleModel.grouped()` 的品牌分类分组，
选中项显示打勾与「唤醒方式」，与「体成分计算算法」弹窗同一套圆角选项块样式；
入口是「我的 → 应用设置 → 体脂秤型号与品牌」，选择结果持久化到 DataStore。

### 测量详情页排版
- 头部改用 `HyperPageHeroHeader`，与记录明细、配对页统一为「图标块 + 26sp 标题 + 右上返回」
- 数值 / `kg` / 成员胶囊收进同一行基线：`kg` 紧跟数字，成员胶囊靠右，卡片内容由居中改左对齐
- 卡片内与头部重复的时间戳移除
- 指标区从 `3+3+1`（电阻抗单独占一格、右侧留两个空格）改为整齐的 **3×2**，
  电阻抗作为原始传感读数并入「计算依据」行（`… · 阻抗 1344Ω`）

---

## AFU 阻抗修复与三段式测量流程

### 核心：修复阿福体脂秤阻抗恒为 1344Ω

此前体脂率等指标完全错误（曾算出 34.2%，官方为 27.7%）。对照社区逆向项目 `WeighTrace` 与实测日志逐字节定位并修复：

- AFU 协议用 `byte[18]` 的 opcode 区分帧（`D5` 体重 / `D6` 阻抗 / `D8` 历史 / `DF` 设置），旧代码只认 `byte[2]`，把携带真实阻抗的 D6 帧丢了。
- 去掉会让秤进入「仅体重」模式的 `FD 37` 握手包，改为只发 20 字节 `AC 27 profileCommand`（性别/年龄/身高/时区）。
- D5 体重帧的 `byte[8/9]`（`05 40`=1344Ω）是占位常量，不再当作阻抗；真实阻抗只来自 D6 帧的多路 ADC。
- 秤是「先测体重 → 固定数值 → 再测体脂」的两阶段流程，阻抗帧比体重锁定晚 6~7 秒，改为真实阻抗到达后覆盖保存。

**真机效果**：阻抗从恒定 1344Ω 变为真实值（446/459/461Ω 等），体脂率 27.1%~27.5%，与官方 App 27.7% 误差 0.2%~0.6%。

### 三段式测量进度条

首页新增与官方阿福 App 一致的进度条：**体重测量 → 体脂测量 → 测量完成**，Miuix 风格（居中收敛、小节点、细连接线、进行中呼吸动效）。新增 `weightStable` 状态，只有体重真正稳定保持才进入体脂测量阶段；修复「一碰秤就完成」；体脂测量中下秤立即兜底保存体重，支持只量体重即称即走。

### 其它修复

- 配对页底部两按钮样式统一并加间距；首页「还未绑定体脂秤」卡片不再遮挡进度条。
- WebDAV 恢复时同名成员合并，测量记录 `memberId` 同步重映射。
- Zepp Life 上传接口改为 `api-mifit.zepp.com` 的 `weightRecords`（旧接口 404）；登录体系迁移到小米账号尚未实施。
- 修复小米体脂秤 2 控制位偏移（稳定/阻抗/斤/离秤标志在 byte1）。

### 验证
单元测试 103 项通过；真机完成完整称重链路验证。

---

## 指标详情与真机问题修复

### 指标详情与健康参考
- 首页体成分卡、历史趋势洞察卡、测量详情里的 BMI / 体脂率 / 水分 / 肌肉量 / 蛋白质 / 骨量均可点击进入统一的指标详情页。
- 详情页展示分段参考区间、当前评级、指标解释、分析、运动建议与饮食建议；BMI 采用中国标准 18.5 / 24 / 28，体脂率按性别区分。
- 历史趋势洞察卡同步显示彩色参考区间条与当前评级；游标改为细竖线，不再遮挡彩色条。

### 真机问题修复
- 冷启动时 BLE 推 `0.0` 不再被误判为「离秤」，首页不再一打开就显示「测量完成」。
- 指标详情页卡片内容改为纵向排列，修复文字/数值/区间条全部重叠的问题；顶部七项指标 tab 可点击切换。
- 记录明细里的成员胶囊文字不再变成空圆点；超长成员名省略且不会顶走相邻控件。
- 体重差异 ≥5kg 的确认弹窗推迟到阻抗到达或下秤最终保存阶段，不再在体重稳定刚结束时弹出。

### 验证
构建与单元测试通过；真机验证首屏阶段、指标详情跳转与 tab 切换、成员胶囊显示。

---

## 数据备份与体验优化

- **本地数据备份导入导出**：SAF 文件选择器、UTF-8 JSON、合并导入、不含账号凭据。
- **称重数字优化**：去补间动画、真实值节流、锁定即对齐秤值，并新增「刷新速度」正常 / 快速开关。
- **独立正式签名**：使用独立正式 release 签名密钥（凭据存于仓库外 `local.properties`，不进 Git）。
