# ku Launcher Kotlin 重制台账（ku-ledger）

> 蓝本：`app/Launcher_ku.apk`（versionCode 1 / VA1606XM_Launcher_P600_20170830，minSdk19/target21）
> 参考（只读）：`decompiled/ku/`（apktool smali+资源）· `launcher-unified/docs/compat-ledger.md`（已核实结论复用）
> 规则来源：《重制库斯途Launcher.md》九条

## 0. 工程基线

| 项 | 取值 |
|---|---|
| 工程 | `launcher-ku/`（独立 git 仓库，与 launcher-unified 互不影响） |
| 构建 | AGP 7.4.2 + Kotlin 1.9.24 + Gradle 7.6.4 + JBR17 |
| compileOnly | 用户提供的标准 jar（源 `e:/AI/dev/launcher/jar/`，已拷入 libs/）：`autosdk.jar`（650 类，替代 dex2jar 转换产物）、`tianshuang.jar`（JGlobalKeyIF 编译桩）、`framework-patch.jar`（2026-11-20 更新：新增 android.app.ActivityManagerNative/IActivityManager、android.os.ServiceManager/ServiceManagerNative/ServiceManagerProxy、android.os.Bolt 编译桩；原含 SystemProperties/android.media.source.*）。原 `sdk.jar`（5 个自定义 AIDL 接口桩）已移除 → 改为工程内 .aidl（见 §3） |
| 第三方依赖 | support-v4 19.1.0 / nineoldandroids 2.4.0 / eventbus 2.4.0（原 APK 内置库以 maven 依赖替代，不重写） |
| 签名 | 环境变量注入：ANDROID_KEYSTORE_PATH / ANDROID_KEYSTORE_PASSWORD / ANDROID_KEY_ALIAS / ANDROID_KEY_PASSWORD（alias=android），debug+release 同签 |
| sharedUserId | debug/release 统一 `android.uid.system`（不再区分变体） |

## 1. 包规模盘点（decompiled/ku/smali，共 1506 文件）

| 包 | 类数 | 处理策略 |
|---|---|---|
| com.hsae.d531mc.launcher | 396 | Kotlin 重制（业务核心） |
| com.hsae.d531mc.airconditioner | 181 | Kotlin 重制 |
| android.support（v4） | 805 | maven 依赖替代 |
| com.nineoldandroids | 72 | maven 依赖替代 |
| de.greenrobot.event | 37 | maven 依赖替代 |
| infobank.com.{hsae2info,tmslogic}.aidl | 9 | **补 .aidl 文件**（见 §3） |
| com.baidu.mapauto | 6 | **补 .aidl 文件**（IRemoteRenderCallback / IRemoteRenderInterface） |

## 2. Manifest（逐字复刻，仅 sharedUserId 占位化）

- 6 Activity / 2 Service / 13 uses-permission / 1 permission，入口 LauncherActivity（HOME+LAUNCHER）。
- service 只有 2 个：`AirConditionerService`（action com.hsae.auto.AIR_SERVICE）、
  `LauncherService`（action com.hsae.auto.LAUNCHER_SERVICE，地图小部件 type=2002 高540）。

## 3. AIDL 判断结论（规则 5）—— 最终版

（2026-11-20 更新）原用 `libs/sdk.jar`（5 个自定义接口的编译桩）替代 .aidl；现已移除该 jar，5 个接口改为工程内 .aidl 源文件（`app/src/main/aidl/`），构建期生成桩，业务代码 import 不变：

- `com.baidu.mapauto.IRemoteRenderCallback` / `IRemoteRenderInterface`（地图远程渲染回调；Surface/MotionEvent 参数按旧版 aidl 要求显式声明 `in` 方向）
- `infobank.com.hsae2info.aidl.ITlcan2HSAEService`
- `infobank.com.tmslogic.aidl.telephony.ITmsStatusCallback` / `ITmsTelephony`

签名以 javap 从 sdk.jar 提取 1:1 还原，无自定义 parcelable。

## 4. hide API 反射清单（规则 7）

- `WindowManager.LayoutParams.type = 2019`（TYPE_NAVIGATION_BAR，@hide）→ 直写常量 2019（public int 字段赋值，无需反射）
- `android.os.ServiceManager` getService/addService → framework-patch.jar（2026-11-20 更新版）编译桩，**直调**（不再反射）
- `android.app.ActivityManagerNative` getDefault/getConfiguration/updateConfiguration → framework-patch.jar 编译桩，**直调**（不再反射）；`Configuration.userSetLocale` 字段 compileSdk 33 不可见，保留单字段反射
- `Context#startActivityAsUser` / `Context#bindServiceAsUser` / `Context#sendBroadcastAsUser` → framework-patch.jar（2026-11-20 第三次更新，新增 android.content.Context 编译桩）**直调**（不再反射）；HiddenApiBridge 已整体删除
- `UserHandle.CURRENT` / `android.app.StatusBarManager` collapsePanels/disable → framework-patch.jar（2026-11-20 第二次更新）编译桩，**直调**（不再反射）
- `tianshuang.globalkey.JGlobalKeyIF` → 用户提供 tianshuang.jar 编译桩，**直调**（不再反射）
- `android.os.SystemProperties`、`android.os.Bolt`、`android.media.source.*`（AudioSource/IAudioSource/IAudioSourceCallback/AudioSourceConst）→ 用户提供 framework-patch.jar 编译桩，**直调**（不再反射）
- 其余待扫（原 HiddenApiBridge.kt 统一收口，2026-11-20 第三次 framework-patch.jar 更新后已删除，全部调用点直调编译桩）

## 5. 行为结论复用（launcher-unified 台账，免二次逆向）

- 工具栏悬浮窗：type=2019、flags=0x840168、TRANSLUCENT、MATCH_PARENT、gravity=BOTTOM、960×130 设计区
- `Air$AirListener` 内部接口注册；controlMainBlower 普通档位 0-8 直传；setCentigradeTemper(整数,小数×10)
- switchView() 幂等 addView/removeViewImmediate + mbViewShowing；面板显示时工具栏隐藏互斥
- 真机特性：应用层 Log 被丢弃、screencap 黑屏，验证以 dumpsys/人工目检为准

## 6. 优化决策登记（规则 6）

- SourceChangedEvent/SvmStatusEvent/UserChangedEvent 构造器冗余赋值删除
- MyOpenHelper.updataItem 的 jadx "throw th" 反编译残段按原语义还原
- tianshuang.globalkey.JGlobalKeyIF/framework-patch（SystemProperties、AudioSource 等）由用户提供编译桩 → 直调（不再反射）
- LauncherModel 注册位标记 char→Int
- LauncherApplication 的 IProcessObserver：framework-patch-app.jar 新增编译桩后恢复原版结构（IProcessObserver.Stub 匿名类 + register/unregisterProcessObserver 直调）；旧自建 Binder/动态代理/反射方案已删除（2026-12-02）
- ActivityManagerNative（@hide）：getDefault+getConfiguration/updateConfiguration 改 framework-patch.jar 编译桩直调（2026-11-20，不再走 HiddenApiBridge）
- Toast.setDuration(0/1) → LENGTH_SHORT/LENGTH_LONG 映射
- IMapWidgetControl 还原为 .aidl（APK 内部手写 Binder 接口，transact 码 1/2/3 与声明一致）
- 一批 jadx 断言残段（double break、三元恒真）按语义还原
- LogUtils.d 原版空实现（固件 LOG_LEVEL=2 丢弃 d 级日志）→ 按 i/w/e 同构补 Log.d 输出（真机验证期排查需要）
- AuthorityManager 权限体系整体移除（2026-11-20，f8969bc）：所有场景默认有权限（getAuthorityStatus 原语义 1=有/-1=未注册/0=拒绝）；HiddenApiBridge 删 authority* 三函数；LauncherApplication 删轮询（mFirstGetBaiduAuthority）/监听注册/分发/权限缓存字段/权限模拟广播；各调用点 perm!=0 死分支全清；悬浮窗改为绑定成功后添加（mbWindowPending）+ 断开/死亡即移除，防无地图时拦截主页点击；bindMapService 入口 getPackageInfo 安装检查 + 全局 10 次重试上限（mbBindGaveUp，绑定成功重置）
- HomeSlidingChoose 转制丢失 EventBus @Subscribe onThemeChange/refreshView（原版 smali L4623/L3421），register 时抛 EventBusException 致 Activity 启动失败 → 对照 smali 补回（2026-11-20，f8969bc）

## 7. 转换进度（✅ 124/124 类全部完成，编译闭环通过）

- launcher 包 86 类 + airconditioner 包 36 类 + AIDL/枚举/工具类：全部转 Kotlin
- **assembleDebug + assembleRelease 双绿**（2026-11-19，d61b7d0）
- APK 产出：app-debug.apk 10.4MB / app-release.apk 9.9MB（freescale 签名）
- 代码转换已全部完成，剩余工作为 §8 行为对照 checklist（真机逐模块验证）

## 7.1 编译期决策登记

- eventbus：原 APK 用 3.0.0-beta1（@Subscribe 注解语法），2.4.0 无该注解 → 切换本地 jar（Gradle 缓存拷入 libs/）
- RoundedBitmapDrawable：support-v4 19.1.0 无此类（21+ 引入）→ 工程内精简自实现（view/widgetview/RoundedBitmapDrawable.kt）
- AuthorityManager：车机 framework 运行时类（所有 jar 均无）→ HiddenApiBridge 反射 + 动态代理 Listener
- CircleProgressBar styleable：原 attrs.xml 无 declare-styleable → 改用 R.attr 数组直取
- LauncherApplication ActivityLifecycleCallbacks / Handler.Callback / mRunnableXxx 系列：全部 object 化收敛（Kotlin 不允许 lambda this 指向 Runnable）
- （2026-11-20）framework-patch.jar 更新（新增 ActivityManagerNative/IActivityManager/ServiceManager/ServiceManagerNative/ServiceManagerProxy/Bolt）：HiddenApiBridge 中 getService/addService/updateSystemConfiguration/registerProcessObserver/unregisterProcessObserver 五个反射方法删除，调用点直调（UserInfoCollection/AutoTestControl/AirConditionerService/LauncherService/LauncherActivity）；HiddenApiBridge 仅收容编译期完全不可见符号（Context#*AsUser、UserHandle.CURRENT、AuthorityManager、StatusBarManager）
- （2026-11-20）sdk.jar 移除 → 5 个接口改工程内 .aidl（见 §3）；旧版 aidl（build-tools 30.0.3）要求同包接口显式 import、Surface/MotionEvent 参数显式 `in` 方向
- （2026-11-20）修复 IProcessObserver 注册静默失败：旧反射 getMethod("registerProcessObserver", IBinder.class) 与实际签名 IProcessObserver 不符，NoSuchMethodException 被吞，进程观察者从未注册成功；当时按运行时接口类查找方法并传动态代理实例；2026-12-02 已随新编译桩改回 Stub 直调
- （2026-11-20）framework-patch.jar 第三次更新（新增 android.content.Context 编译桩）：HiddenApiBridge 剩余 3 个反射方法（startActivityAsUser/sendBroadcastAsUser/bindServiceAsUser）改 Context 桩直调，HiddenApiBridge.kt 整体删除（调用点 LauncherUtils 3 处 + AirConditionerActivity 1 处）；修复真机 StartActivityHelper.startIconIntent() 打开 MyMenu 无反应——反射 invoke 失败被吞的嫌疑路径，编译期即可校验签名。注意：桩中混入真机 framework 的 hidden abstract 方法（createPackageContextAsUser/getBasePackageName 等 10 个）会导致 SDK Activity/Service 层级编译失败，已用 tools/StripHiddenAbstract.java（ASM）从桩剔除，工具保留在 tools/ 供后续更新 jar 复用
- （2026-11-20）LauncherModel.updateBlStatus / updateBlStatusAndDialog 改为直接放行 true：车机 BlueLinkManager.getPreCondition 前置条件接口不可靠，直接视为激活，避免 startIconIntent 中相关图标被误拦
- （2026-11-20）startIconIntent 重构：① 删除开头 updateBlStatusAndDialog(1001/1005/1006/1008) 前置判断块（BlueLink 已放行，拦截无意义）；② ku_usm/ku_quietmode/ku_drivertalk 三个独立 if 并入主 else-if 链——原先独立 if 执行后落穿主链，兜底分支用 className=null 的空 Intent 二次 startActivity 并抛异常被吞（一次点击触发两次启动的根因）；③ 外层 catch(Exception) 空体补 LogUtils.e 异常输出 + printStackTrace（保留吞异常行为，与原版对齐），供真机排查"点击无反应"
- （2026-11-20）修复转制丢失 initModel() 调用（真机日志定位）：原版 Java 构造函数末尾调用 initModel()（原版 smali LauncherPresenter 构造函数 .line 215），Kotlin 转制时该调用被丢弃，全工程无调用点，mLauncherModel 永远为 null；真机点击"我的菜单"日志显示 startIconIntent 在通话态检查 getTmsCallState（LauncherPresenter.kt:363）处 mLauncherModel!! NPE，被外层 catch 吞掉 → 点击任何图标无反应。补回 init { initModel() }（置于最后一个属性声明后），mLauncherModel 加 @Volatile（后台线程 post 赋值、UI 线程读）。副作用：LauncherModel 的 AutoCoreReceiver 注册/initProxy/地图悬浮窗绑定链路首次真正生效，与原版对齐；转制时注意核对原版构造函数末尾的初始化调用是否丢失
- （2026-11-20）修复 MyMenuActivity 退出必现 NPE（真机日志定位）：MenuDialog.onDestroy() 被转制为 `mContext = null!!`——原版 Java 为 `this.mContext = null`（释放引用），`null!!` 必然抛 NPE；点返回图标 finish() → onDestroy → menuDialog.onDestroy() 即崩（CrashHandler: Unable to destroy activity）。修复：mContext 改为 `Context?` 可空类型后正常置 null，View.inflate/Intent/startActivity 三处使用点补 `!!`（onCreate/show 阶段必然非空，与文件内既有 `!!` 风格一致）；全库 `null!!` 仅此一处；转制教训：Java 置 null 语句不可转成 `null!!`，应将属性改可空类型
- （2026-12-02）framework-patch-app.jar 新增 android.app.IProcessObserver/Stub 编译桩：LauncherApplication 删除自建 Binder（transact 码 1/2/3 手写解包）、Class.forName + 动态代理、register/unregisterProcessObserver 反射调用，恢复原版 `object : IProcessObserver.Stub()` + 直调；三个回调方法体逐字保留，版本号与 Manifest 未改；新 jar 重新带入 10 个 hidden abstract Context 方法，已用 `tools/StripHiddenAbstract.java` 再次剔除
- JADX 残段批量修复记录见上文（HomeSlidingChoose saveItemResource、DriveMsgWightView MsgRunnable、LauncherService SurfaceObject 等）

✅ **launcher 包（86 类）全部完成**：
- 根：Constant、LanguageManager、ActivityManagerUtils、UsbStatusManager、LauncherActivity、LauncherApplication、MyMenuActivity、SecondaryMenuActivity、AllMenuActivity、HomeScreenView
- adapter×5、bean×3、eventtools×8、dialog×5
- model×4（ILauncherModel/LauncherModelListener/LauncherModel/LauncherWidgetListener）
- presenter：LauncherPresenter
- receiver×3
- utils×16 + HiddenApiBridge
- view 全部（基类/clock×3/menuview×2/widgetview×16/slideing×3）
- service：LauncherService（IMapWidgetControl .aidl 还原）

✅ airconditioner 已完成 36/36（launcher 包 86 类全部完成，含收尾的 AirConditionViewImpl）：
Util、Constant、IAirCleanModel、IAirConditionModel、AirCleanModelImpl、AirConditionModelImpl、AirCleanStatusManager、IAirCleanPresenter、IAirConditionPresenter、AirCleanPresenterImpl、**AirConditionPresenterImpl(134K)**、**AirConditionerService(43K)**、utils×5、IAirCleanView、IAirConditionView、ISeatPresetsControl、DialogManager、PMView、Su2CustomDialog、TipsDialog、AirStatusCallBackKu、AirConditionBaseFragment、AirConditionFragment、AirConditionOneRowFragment、AirConditionTwoRowFragment、AirConditionTwoTabFragment、SeatPresets、**AirConditionSimpleViewImpl(55K)**、**LollipopViewPager(2173 行 AOSP ViewPager 变体)**、AirCleanViewImpl、**AirConditionerActivity**

注意：LauncherService/AirConditionerService/AirConditionPresenterImpl 是 LauncherApplication/WidgetControl 的依赖，全部转换后编译闭环、运行 assembleDebug/Release。

## 8. 行为对照 checklist

（验证阶段填写，对照原 APK 逐模块打钩）

## 9. 死代码清理（2026-11-21，提交于 StartActivityHelper 缓存优化之后）

清点方式：code-explorer 对 122 个 .kt + res 全量清点，排除 Manifest 注册组件、@Subscribe、反射（IProcessObserver 动态代理）、XML 自定义 View、动态注册 Receiver 等误报源；删除前逐符号 grep 复核定稿。决策：仅删 100% 确认无引用项；**用户要求死常量（132 个）全部保留不删**。

### 已删除（41 文件，-2588 行，assembleDebug+assembleRelease 双绿）

- 死文件 8：AccountSelectDialog、GlobalCacheValue、MapAutoScreenReceiver、SourceChangedEvent、MarqueeTextview、MyFrameLayout、OnScreenChangedListener、LollipopViewPager（2137 行，AOSP ViewPager 变体，全库无引用）
- 死方法/属性 10：UsbStatusManager 6 个 getXxxStatus + HASE_DATA、SharedHelper.setLongSharedPreferences/getLongSharedPreferences/onDestroy（连带 mContext 属性）、NumberUtils.windLevelToLevelMode。注：SharePreferencesHelper.putDoubleApply/getDouble 复核发现 AirConditionPresenterImpl:769/1828 真实调用，**存活不删**
- 死资源 26 文件 + values 同步：layout 3（help_activity/gridview_item/account_select_dialog 传递死）、anim 7（anim_home_to_back + zoomin_3~8）、account_* drawable 选择器 5 + png 11、string 9（values + zh-rCN 各 9）、ids.xml 5、public.xml 40 条目同步删除（id 显式锁定，其余条目不受影响）

### 疑似项清单（本轮不删，待用户决策）

- Kotlin：SharePreferencesHelper.remove/clear/contain/all、IconBean.resource1/resource2 等字段、ScreenStatusEvent 功能性死链（MapAutoScreenReceiver 已删，HomeScreenView.onScreenStatusEvent 成为无源订阅者）
- 资源：drawable 4（seat_preset_cushion_f/r_heat_vent_level、public_first/third_icon_selector）、string 约 22（kuwo_text/kaola_text/certain/cancel 等）、drawable-mdpi-v4 约 500 个 png 未逐一核验（建议后续 gradle lint UnusedResources 收尾）

## 10. 图标列数 4/6/8 切换（2026-11-23，功能+视觉修复，待真机回归）

需求：`e:/AI/dev/launcher/202611212230_图标列数468切换需求文档.md`。口径（用户确认）：图标+文字预留区整体按 4/列数 等比缩放，行数随列数增加（4列×4行=16/页、6列×5行=30/页、8列×6行=48/页）。

- 实现：`utils/GridColumnsManager`（持久化键 grid_columns，SP 同 LauncherUtils.SP_NAME，非法值回落 4）、`utils/ShortcutBarHelper`（快捷栏槽位动态化，第5~8槽键 slot5_title~slot8_title，默认包名 usb/bt/image/baidumap）、`eventtools/GridColumnsChangedEvent`；设置入口 MenuDialog 第三项循环 4→6→8 并发事件。跨页拖拽 +16、座椅控制 16/17、页码 15/16 均改 mPageSize；主页编辑页 HomeSlidingChoose 固定 4列×3行 不参与切换。
- 视觉修复（真机反馈 6/8 列图标左右压扁、第5~8槽偏大）：
  - 主题1 图标为 background 铺满视图，宽随槽宽/item宽缩放时高度按原始宽高比等比确定（快捷栏 220×宽/214、网格 mItemW×225/215），修复水平拉伸；`ShortcutBarHelper.resizeFixedSlot`、`buildExtraSlot` 及 AllMenu/SecondaryMenu/MyGridViewAdapter 三处 `applyItemSize` 的 isSecondStyle 分支。
  - 动态生成槽（第5~8）：主题0 图标补 scaleX/scaleY（=getScale）、两个标题字号改 `GridColumnsManager.textSize(scale)`（原硬编码 32f）。
  - 4 列时所有公式还原原始值（scale=1、图标高=固有尺寸），存量行为不变。
- 构建：assembleDebug + assembleRelease 双绿（debug 10.3MB / release 9.8MB）；待真机回归：4/6/8 × 主题0/1/2 × 首页快捷栏与三个网格页。
- 二轮细化（2026-11-23，图标分主题尺寸 + 槽位全动态生成，用户确认口径）：
  - 图标显式尺寸分主题计算：主题0/2 原图标 200×214（su2_all_menu/su2_all_menu_icon_3，底部 y≈155 起为透明文字预留带，png 实测）、主题1 原图标 214×220。弃用主题0 scaleX/scaleY 中心缩放（消除 6/8 列图形下移与文字错位）与主题1 fill_parent 背景拉伸；顶部对齐。首页槽位：主题0/2 宽 slotW×200/214、高 slotW；主题1 宽 slotW、高 slotW×220/214。网格（AllMenu/SecondaryMenu/MyGridViewAdapter 三处 applyItemSize）：主题0/2 宽 mItemW×200/214、高 mItemW；主题1 宽 mItemW、高 mItemW×220/215（修正前轮 225/215 口径）；补 scaleType=FIT_XY 使按压遮罩随视图缩放（原 XML scaleType=center 在小视图会溢出）。
  - 文字定位=比例带内（用户选定）：文字仍按原版比例位于图标底部预留带内（首页 176×slotW/214、160×slotW/214，网格主题1 116×scale、网格主题0 alignParentBottom 保留）。严格贴图标底边在 4 列基准放不下（bar 220 < 214+间隙+文字），用户确认 4 列严格不变、容器高度不动。
  - 首页快捷栏 8 槽全部动态生成：home_shortcut.xml 精简为纯容器（仅 ll_select_home_style_cute_bg，高 220 不变）；ShortcutBarHelper.apply() 循环 buildSlot 生成第 1~N 槽，第 1 槽 isFixedAllMenu 固定全部菜单入口（主题0/2 背景 su2_all_menu/su2_all_menu_icon_3、主题1 su2_all_menu_icon_2，不可编辑）；Slot.generated 改名 isFixedAllMenu；删除 resizeFixedSlot。HomeScreenView 与 HomeSlidingChoose 绑定全部迁移到 slotViews（删除约 30 个固有槽 findViewById 字段，其中 mvg*Current 四字段/llFirstIconItemOther/iconLongClickListener 为 100% 死代码一并删除）；initView/onGridColumnsChanged 后统一 attachSlotListeners 挂触摸监听；HomeSlidingChoose 的 apply 移入 initView（槽位生成后才能设标题），拖拽落点/首槽判定逻辑不变。mRunnableJudgeItemLongPress 判定改用按压视图引用（动态容器无 id，miPressId 恒为 NO_ID）。
  - 疑似死项登记（不删，待用户决策）：固有槽位 id 29 条（ids.xml L54-82 / public.xml L1072-1100 的 ll_menu_all、ll_select_* 等）在 home_shortcut.xml 精简后无引用。
  - 构建：assembleDebug + assembleRelease 双绿（debug 10.3MB / release 9.8MB）。
- 三轮细化（2026-11-23，真机反馈两项修复）：
  - 网格主题0/2 文字底边对齐图标底边：三处 applyItemSize 主题0/2 分支非 4 列时动态改 tv_name 规则（清除 ALIGN_PARENT_BOTTOM，加 ALIGN_BOTTOM 锚 R.id.tv_icon）——item 高按 4/行数 缩而图标高按 4/列数 缩，alignParentBottom 使文字悬在图标下方 41/46px；对齐后文字回到图标底部预留带内（与首页观感一致）。4 列 early-return 原版不动；主题1（卡片内 116×scale）与首页不动。
  - 全部菜单页分页圆点残留：initAdapter L381 的 group.removeAllViews/圆点重建包在 if (totalPage > 1) 内，列数切到单页（totalPage==1）时旧圆点残留（"1 页内容却显示 2 个分页"）；totalPage 重算链路本身无误，改为无条件 removeAllViews（对齐 MyMenuActivity 写法）。
  - 次生隐患登记（不改，待用户决策）：AllMenuActivity 座椅图标插入 add(mPageSize+1) 硬编码相对位置且只 notifyDataSetChanged 不重算 totalPage（跨页条件性触发）；judgeToSaveCurrentPageNum 页号 0/1 两页假设且列数切换不刷新 map（onNewIntent 可能跳错页）；DragGridView 拖拽翻页 mIndex==16 等硬编码两页假设；AllMenuActivity EventBus 注册受座椅重试延迟（初始化 ~1s 窗口内切换事件丢失，非 sticky）；MyMenuActivity 单页时 onPageSelected 引用未初始化 ivPoints（触发条件苛刻）。
  - 构建：assembleDebug + assembleRelease 双绿（debug 11.9MB / release 9.8MB）。
- 四轮细化（2026-11-23，入口迁移：MenuDialog 项 → 首页第 1 槽长按弹窗，用户确认）：
  - 移除 MenuDialog 列数切换项：MenuDialog.kt 删 item_columns 字段/监听/onClick 分支/updateColumnsText 及无用 import；menu_dialog.xml 删该条目与分隔线、高度 250→172px。FM/图标两项与 grid_columns_setting 字符串、GridColumnsManager 不动。
  - 新增 `dialog/GridColumnsSelectDialog` + `layout/grid_columns_select_dialog.xml`：仿 Su2CustomDialog 居中弹窗（R.style.dialog、type 2008、gravity 17、dimAmount 0.6、失焦即 dismiss），标题"显示图标"，选项 "4 x 4"/"6 x 5"/"8 x 6"（新增中英字符串 grid_columns_dialog_title/option_4/6/8），无左/中/右按钮仅右上角关闭按钮；选中即 setColumns + 发 GridColumnsChangedEvent + dismiss；可空 Context + onDestroy() 防泄漏（仿 MenuDialog）。
  - HomeScreenView 接入：新增 mGridColumnsDialog 字段与 showGridColumnsDialog()（惰性创建）；mRunnableJudgeItemLongPress 第 1 槽（slotIndex==0）分支由启动 AllMenuActivity 改为弹该对话框（蜂鸣反馈不变）；单击第 1 槽仍开全部菜单；onDestroy() 释放对话框。
  - 构建：assembleDebug + assembleRelease 双绿；待真机回归弹窗交互与各页即时切换。
  - 修复轮一（2026-12-03，真机反馈弹窗点击被地图悬浮层拦截）：尝试弹窗 type 2008→2003，真机验证无效（弹窗渲染在地图悬浮层之上但点击仍落到地图窗），已还原为 2008。事实澄清：厂商定制 WMS 的输入层级中地图悬浮窗(2002)压过 2008/2003 弹窗，不能按 AOSP layer 推演；空调条(2019)当时在显示且按钮正常，排除其拦截；弹窗改 2019 不可行（TYPE_NAVIGATION_BAR 单例、要求 STATUS_BAR_SERVICE、PWM 强制改写 frame）。
  - 修复轮二（2026-12-03，第二轮修复）：模态期间禁用地图悬浮窗触摸——LauncherServiceBridge/AppApi 新增 setMapWindowTouchable(enable)，LauncherService 实现仅增删 FLAG_NOT_TOUCHABLE(0x10)+updateViewLayout（不触碰 Surface 显隐/重建链路），LauncherApplication 仿 mapControl 委托桥接；HomeScreenView.showGridColumnsDialog 弹窗前禁用、setOnDismissListener 恢复、onDestroy 兜底恢复。GridColumnsSelectDialog 增加 dispatchTouchEvent 诊断日志（若仍不可点可据此判定触摸是否到达弹窗）。构建 assembleDebug + assembleRelease 双绿；待真机回归：弹窗可点、关闭后点地图恢复进地图、地图渲染不中断。

## 11. 第三方应用支持（2026-11-23，待真机回归）

依据《202611212128_StartActivityHelper研究与第三方应用支持需求.md》《关于第三方应用图标.md》；修改说明 `e:/AI/dev/launcher/202611231825_launcher-ku第三方应用支持修改说明.md`。

- 新增：`utils/ThirdPartyAppManager`（单线程后台扫描 MAIN+LAUNCHER、黑名单 string-array 过滤 66 项、Collator 拼音排序、条目缓存、isInstalled 兜底）、`utils/ThirdPartyIconFactory`（三主题合成：theme0=200×214 透明+100×100 offset(50,50)；theme1=icon_bg_theme_1(214×220)+80×80 offset(67,47)；theme2=icon_bg_theme_2(200×214)+64×64 offset(69,64)；LruCache 按 pkg-theme；异常降级背景图/应用图标；列数切换不重合成由适配器 setBounds 缩放）、`eventtools/ThirdPartyAppsChangedEvent`、`res/values/third_party_blacklist.xml`、`drawable-nodpi/icon_bg_theme_1/2.png`（自 work/icons/ 复制）。
- IconBean 扩展：iconType（0 内置/1 第三方）、iconDrawable。
- StartActivityHelper：initData/initAllMenuData 末尾 appendThirdPartyIcons()（缓存未就绪触发后台扫描，完成发事件）；initMyMenuData 死代码删除（用户确认）；startIconIntent 第三方直启分支 startThirdPartyApp() 绕过 contains("com") 判断，失败弹 showCustomDialogStartActivityError。
- UI/兼容：MyGridViewAdapter 与 HomeScreenView/HomeSlidingChoose 槽位渲染第三方分支（渲染统一走 factory.getIcon(pkg, 当前主题)，主题切换 iconMap 不重建也正确）；judgeResetDefault/getTitleDefault/getTitle/第 5~8 槽校验以 isInstalled 兜底，修复"iconMap 未含第三方导致持久化槽位被还原默认"问题；第三方 notEnable 恒可用、不受 isAvcDevice optional 限制、不进通话拦截名单。
- 动态刷新：LauncherActivity 动态注册 PACKAGE_ADDED/REMOVED/REPLACED（dataScheme=package，覆盖安装去重）→ invalidate + 后台重扫 + 发事件；AllMenuActivity(refreshView(true))、MyMenuActivity/MyMenuSlidingChoose(重跑 initDbListRunnable)、HomeSlidingChoose(updateFirstMenuIcon，仅全量视图)、HomeScreenView(清 map→重建→refreshIcons) 订阅。
- 持久化核实：首页槽位 SP（*_title）与"我的菜单"DB（my_menu_grid_list.item_package）均已按 packageName 存取，无需迁移；灰显匹配（setTransparency/positionList）按 packageName 天然兼容。
- 疑似项登记（不改，待用户决策）：第三方包名与内置包名同名会覆盖 map 内置项（黑名单已含内置包，理论场景）；分页容量随第三方数量增长未单独适配（沿用 mPargerSize）；同包多入口仅取第一个 launcher 入口。
- 构建：assembleDebug + assembleRelease 双绿（freescale 签名）。
- 修复轮（2026-11-23，b51611a 之后，修改说明 e:/AI/dev/launcher/202611231841_launcher-ku第三方图标修复说明.md）：
  - AllMenuActivity 第三方图标空白：真机反馈全部菜单页无第三方图标。根因=内部类 `MyGridViewAdpter`（与外部 MyGridViewAdapter 是两个类） getView 无条件 setBackgroundResource(resource*)，第三方 resource=0 清空背景只剩 selector 覆盖图；三处（主题0/2/1）增加第三方分支走 ThirdPartyIconFactory.getIcon(pkg, themeTag) 工厂取图、主题0/2 不设 selector。数据链路（initDbList size 不等→mListCurrent=list）本就含第三方，无需改。注意：第三方数量变化会触发 list.size!=dbList.size 清 DB 重置排序（沿用原版行为，登记待评估）。
  - PM 未就绪空扫描被永久缓存（用户判断正确）：queryIntentActivities 早期返回空 List（非 null），原 scan() 把空结果也落缓存，appendThirdPartyIcons 以 getEntries()==null 判重扫导致永不重扫，第三方图标直到下次包广播才出现。修复：空结果且从未成功时不落缓存（保留 entries==null 语义）+ scanAsync 3s×5 有界延迟重试（retryPending 防堆积、成功归零 retryCount、invalidate 重置）；耗尽后接受空结果回调一次。
- 修复轮（2026-11-24，第三方图标全部禁用不可点击）：真机反馈所有 GridView 第三方图标变暗（alpha=0.2）且点击无效，系统图标正常。根因=notEnable 历史语义反转（true=可用，各消费端以 notEnable==true 为可点条件：AllMenuActivity.kt:728/767 压暗、:786/:817 alpha==1.0f+notEnable 双门吞点击；MyGridViewAdapter.kt:73/96-116/195/240；MyMenuActivity.kt:262），而 ThirdPartyAppManager.buildIconBeans 按字面写 bean.notEnable=false。修复=改为 notEnable=true 并注释反转语义；startIconIntent 第三方直启分支无需改。
- 疑似项登记（不改，待用户决策）：MyGridViewAdapter.setTransparency（按 mBottomPkgList/listPosition 匹配覆盖 alpha，第三方不在列表时 else 强制 1.0f）位于 notEnable 压暗之后执行、可覆盖其结果——对系统图标是既有行为；修复后第三方恒可用，不再触发不一致场景，仅登记。

## 12. VCRM 采集精简（2026-11-28）

- 删除：`utils/UserInfoCollection.kt`（654 行，整类仅服务 VCRM 采集）；`LauncherActivity` 的 VcrmManager 主题/生命周期上报 3 处；`LauncherApplication` 的 init/destroy、`UserInfoBroadcastMessageListener` 接口/字段/setter 与两个广播回调分支（分支保留为空并注明采集回调已移除）；8 个调用方文件的采集调用与 import（AllMenuActivity / HomeScreenView / LauncherPresenter / StartActivityHelper / WeatherWightView / AirConditionModelImpl / AirConditionPresenterImpl / LauncherApplication）。
- 关键保真：`AirConditionPresenterImpl` 中 8 个座椅预设 `if (mModel.toggleXxx(open)) { 采集 }` 改为直接 `mModel.toggleXxx(open)`，保留模型调用副作用；`onModelChangeAirCleanStatus` 保留状态赋值与派发；四个座椅延时 Runnable 保留 Air 控制与 `RemoteException` 处理；语言切换仍由 `LauncherActivity` 的 `LanguageReceiver` 处理。
- 疑似项登记（按「常量保留、疑似项待决策」偏好不删）：`res/values/arrays.xml` 的 `menu_icon_tag_array` / `menu_icon_number` / `home_widget_number` 及 `values/public.xml` 三条 public 声明；`values/third_party_blacklist.xml` 的 `com.hsae.collector`（删掉会让采集应用进入应用列表）；`libs/framework-patch.jar` 的 `ServiceManager` 桩（AirConditionerService / LauncherService / AutoTestControl 仍用）。
- 版本号未动：仍为 `Launcher_Touka_Edition_v1.0.0` / versionCode 1，按 AGENTS.md 发布时再更新。
- 构建：assembleDebug + assembleRelease 双绿（freescale 签名，debug 12M / release 9.4M）；待真机回归：主题切换、空调风速/模式/温度/开关/循环、座椅预设与通风、天气页点击、首页快捷栏与全部菜单编辑保存。
- 非项目产出：根目录 10 份 md + `docs/launcher-ku-history.md` 归档至 `e:/AI/dev/launcher/work/docs/`；计划副本 `e:/AI/dev/launcher/work/plans/202611280045_vcrm采集精简计划.md`；修改说明 `e:/AI/dev/launcher/work/docs/202611280045_vcrm采集精简修改说明.md`。


## 13. 四模块拆分（2026-12-02）

- 目标：将原单模块 `:app` 拆为 `app`（Application/Manifest/签名）、`core`（AppState/契约/bean/event/纯工具）、`ui`（Activity/View/主题/全部资源）、`service`（Service/AIDL/数据源）；依赖方向 `app → service → ui → core`，无环。
- 包名：app 保持 `com.hsae.d531mc.launcher`；core/ui/service 使用 `…launcher.core` / `…launcher.ui` / `…launcher.service` 子包；`applicationId`、`sharedUserId`、签名、versionCode/versionName 未动。
- LauncherApplication：不再被 ui/service 直接引用；core 新增 `AppApi`/`AppState`，由 app 实现并注入；监听器接口下沉 `core.contract`；服务类型用 `LauncherServiceBridge`/`AirConditionerServiceBridge` 隔离；LauncherModel 改为 `LauncherModelProvider` 工厂创建。
- DriveMsgWightView 拆分：AIDL 绑定/轮询/取数/兜底迁入 `service/TlcanDriveMsgDataSource`，core 新增 `DriveMsgDataSource`/`DriveMsgSnapshot`/`DriveMsgDataSourceProvider`，ui 的 View 只做快照渲染；app 启动时注册数据源工厂。View 的 `onDestroy()` 补 `unbind()` 清理绑定。
- 迁移脚本（非项目产出）：`e:/AI/dev/launcher/work/tools/202612020900_split_modules.py`、`202612020910_fix_imports.py`、`202612020920_add_imports.py`。
- 构建：`clean assembleDebug assembleRelease` 双绿（freescale 签名）；debug 10.4MB / release 9.9MB；静态检查 ui 无 AIDL import、core 无 R 引用；合并 Manifest 组件类名全部落到新包。
- 待真机回归：包广播/第三方图标、主题切换、空调悬浮条与空调界面、地图 widget 与 AIDL、行驶信息 widget 数据刷新与 Binder 死亡重绑、4/6/8 列切换。
- 补齐轮（2026-12-02）：修复 `AppState.mUserId/mCameraType/mDayNightMode` 与 LauncherApplication 内部赋值不同步的问题，改为 AppState 单一权威；将 `DefaultTransformer`/`FuzzyManager` 从 core 迁到 ui，core 去除 support-v4；Service/AIDL 组件声明从 app Manifest 迁到 service Manifest（`<service>` 包在 `<application>` 内）；修正资源 XML/字符串/代码常量中的旧包类名（空调 Activity/PMView/SeatPresets、DragGridView/CustomeClockView/CircleProgressBar/VerticalViewPager/AutoFitTextView）；合并 Manifest 权限集与旧版一致，资源文件集合 654 项完全一致，`assembleDebug`/`assembleRelease` 双绿。
