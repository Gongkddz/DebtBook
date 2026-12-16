<div align="center">

# 债簿 · DebtBook

**只属于你和债主的本地债务账簿。**

每笔欠款独立计息，月复利 10%，钱按秒往上跳。
还钱按从老到新自动分摊，利息、本金、还清还要多久，一眼看清。

[![Platform](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-MIT-C08457.svg)](LICENSE)
[![Release](https://img.shields.io/github/v/release/Gongkddz/DebtBook?color=2B3A67)](https://github.com/Gongkddz/DebtBook/releases)
[![CI](https://github.com/Gongkddz/DebtBook/actions/workflows/android.yml/badge.svg)](https://github.com/Gongkddz/DebtBook/actions/workflows/android.yml)

[下载 APK](https://github.com/Gongkddz/DebtBook/releases/latest) · [算法说明](docs/how-it-works.md) · [更新日志](CHANGELOG.md)

</div>

---

## 这是个什么东西

给「我」和「我的债主」两个人用的小账本：

- 我经常还钱，也经常又欠钱；
- 债主对**每一笔**欠的钱单独算利息，默认月复利 10%；
- 我还钱时按**从老到新**的顺序还，可能还不完一笔，也可能超出一点；
- 我只认一个数：**现在总共欠多少**，而且希望它每秒钟都在涨。

市面上没有哪个记账 App 正好长这样，所以做了这个。数据只存在手机里，**不申请任何 Android 权限、不联网、不需要登录**。

## 界面

| 概览 · 每秒跳动 | 借款 · 每笔独立计息 |
|---|---|
| ![概览](docs/screenshots/overview.png) | ![借款](docs/screenshots/debts.png) |
| **统计 · 还清模拟器** | **统计 · 图表** |
| ![统计](docs/screenshots/stats-simulator.png) | ![统计图表](docs/screenshots/stats-charts.png) |
| **还款 · 分摊明细** | **深色模式** |
| ![还款](docs/screenshots/payments.png) | ![深色](docs/screenshots/dark.png) |

## 功能

- **记借款**：金额、日期、月利率（默认 10%，每笔可不同）、债主、备注
- **记还款**：输入金额与日期，保存前实时预览「这笔钱会怎么分」；从老到新、先本后息、多还挂账
- **概览**：总欠款（精确到 6 位小数，每秒跳动）、本金/未付利息拆分、今日已增、未来四档预测（明天此刻 / 一周 / 一月 / 一年）、按债主汇总、最近还款
- **借款明细**：原始本金、未还本金、未付利息、已还本金、已付利息、每笔的还款记录
- **统计**：累计借入/还款/利息、欠款走势、近 12 个月还款、本金 vs 利息占比、按债主占比、结清进度
- **还清模拟器**：输入「每月固定还 X 元」，算出还要几个月还清、其中多少是利息；月供不够付息时直接告诉你「永远还不清」
- **备份**：导出 JSON / CSV、从 JSON 恢复（系统文件选择器，不碰网络）
- 深色 / 浅色主题跟随系统；自适应启动图标

## 计息规则（全部可验证）

月复利 `r`（默认 10%），一个月按 30 天、一年按 360 天，**连续到秒**：

```
B(t + Δ) = B(t) · (1 + r)^(Δ / 2,592,000)
```

| 借 1000 元，月息 10%，不还钱 | 欠款 |
|---|---|
| 借出瞬间 | 1000.00 |
| +1 天 | 1003.18 |
| +7 天 | 1022.49 |
| +30 天 | 1100.00 |
| +360 天 | 3138.43 |

每笔借款拆成 **未还本金 P** 和 **未付利息 I**（总欠款 B = P + I）：

- 利息实时资本化进 I，所以 B 严格按上式指数增长；
- **还款从老到新**：每笔先冲本金 P，P 清零后再冲 I；
- 一笔还不完就留在那笔上，还超出就滚到下一笔；全部结清后还有剩余 → 记为「多还余额」；
- 打开 App 时从「借款 + 还款」两张原始事实表**全量重算**，不做增量累加，所以 App 没开时利息照算，也不会漂移。

推导、对账恒等式和 14 条验收测试向量见 [docs/how-it-works.md](docs/how-it-works.md)。

## 下载

到 [Releases](https://github.com/Gongkddz/DebtBook/releases/latest) 下载 `DebtBook-vX.Y.Z.apk`，传到手机安装即可（Android 7.0+，arm64）。

> 公开构建包的签名：仓库里**不包含**发布密钥；没有 `keystore.properties` 时 release 构建会回落用 debug 签名，所以 GitHub Release 上的包能正常安装，但签名证书不是私有的。想长期自用请自己生成 keystore 重新签名。

## 构建

需要 JDK 17 和 Android SDK（platform 34 + build-tools 34）。

```bash
# 1. 指定 Android SDK（任选其一）
export ANDROID_HOME=/path/to/android-sdk
# 或者创建 local.properties: sdk.dir=/path/to/android-sdk

# 2. 测试 + 构建
./gradlew testDebugUnitTest
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease    # 签名自己的包见下
```

用自己的密钥发布：

```properties
# keystore.properties（已 gitignore，不要提交）
storeFile=/path/to/my-release.jks
storePassword=***
keyAlias=***
keyPassword=***
```

CI：已启用 [GitHub Actions](https://github.com/Gongkddz/DebtBook/actions/workflows/android.yml)（`.github/workflows/android.yml`）——push / PR 自动跑单元测试并产出 debug APK；推 `v*` tag 时构建 release APK 并发布到 GitHub Release；也可在 Actions 页手动触发。

## 项目结构

```
app/src/main/java/io/github/gongkddz/debtbook/
├── core/                 账务引擎（纯 Kotlin，无 Android 依赖，可单测）
│   ├── Interest.kt       连续复利：B(t) = B₀·(1+r)^(t/2592000)
│   ├── Engine.kt         时间线重放、FIFO 先本后息分摊、还清模拟
│   ├── Model.kt          Debt / Payment / Allocation / DebtState / Snapshot / PayoffPlan
│   └── Money.kt          BigDecimal 精度约定
├── data/Store.kt         单个 JSON 文件持久化（filesDir/ledger.json，带 version）
└── ui/                   Compose 界面：概览 / 借款 / 还款 / 统计 + 抽屉 + 自绘图表
```

- 状态：ViewModel 无，直接 `StateFlow` + Compose `remember`（数据量小）
- 图表：全部用 `Canvas` 自绘（折线 / 柱状 / 环形），没有第三方图表库
- 依赖：只有 AndroidX、Compose、Material3、JUnit。**没有网络库，没有数据库框架**

## 隐私

- Manifest 里**没有任何 `<uses-permission>`**：不联网、不读存储、不定位
- 账本存在 App 私有目录；导出/导入通过系统文件选择器由你亲手指定位置
- 仓库里不含任何个人数据、签名密钥、本机路径

## 路线图

- [ ] 利率变更历史（改利率只影响之后的计息）
- [ ] 多还余额自动抵扣下次借款
- [ ] 结息 / 还款提醒通知
- [ ] 导入旧版备份的兼容性测试

## License

[MIT](LICENSE) © 2026 Gongkddz
