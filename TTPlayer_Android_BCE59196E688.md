# Android 千千静听（TTPlayer）完整复刻开发方案

**项目定位：** Classic Full\
**开发方向：** 原生
Android，经典千千静听界面复刻，完整本地音乐播放器，支持可扩展皮肤系统。

> 核心原则：经典界面优先；皮肤驱动渲染；播放引擎与 UI
> 分离；本地音乐优先；支持皮肤导入、导出和第三方制作。

## 一、产品整体设计

### 1.1 经典千千静听界面参考

![千千静听经典主窗口、均衡器、播放列表和歌词窗口](https://www.ttplayer.co/5.9.5/upload/helpdocimage/image/allw.jpg)

*图片来源：[千千静听 5.9.5
帮助文档](https://www.ttplayer.co/5.9.5/help.php?t=12)。用于界面研究和视觉参考。*

![千千静听播放列表与均衡器界面](https://files.getquicker.net/_sitefiles/_guides/9260b229-c617-42f5-378b-08da75b5e519/2022/08/07/092448_202824_0.png)

*图片来源：[Quicker
千千静听入门向导](https://getquicker.net/Guides/Guide?id=9260b229-c617-42f5-378b-08da75b5e519&step=8578d498-30bf-4c61-09f0-08da7804fcab)。*

![千千静听皮肤选择界面](https://p.e5n.com/up/2010-2/20102229338.png)

*图片来源：[千千静听皮肤选择界面图片](https://www.cr173.com/soft/2268.html)。*

![经典 Winamp
皮肤布局参考](https://images-wixmp-ed30b8c4a887773594c2.wixmp.com/i/e35bb528-066c-4a48-b0d3-77d1fa9be290/d19xuwe-fa90e1e9-b816-4c4d-9854-29a5d35959fa.png)

*图片来源：[经典播放器皮肤展示](https://autocad123.vn/blog-2/winamp-classic-skins-vi-cb/)。此图仅作为经典皮肤设计参考。*

建议保留电脑端核心窗口结构，并在 Android 上通过独立页面或面板实现：

  电脑端模块     Android 实现
  -------------- ------------------
  主播放窗口     主播放器
  播放列表窗口   独立播放列表面板
  均衡器窗口     独立均衡器面板
  歌词窗口       歌词显示面板
  迷你模式       迷你播放器
  频谱窗口       实时频谱可视化
  皮肤设置       皮肤管理中心

### 1.2 主界面布局

主界面建议包含：

-   顶部标题栏和窗口操作区
-   歌曲名称、歌手、专辑信息
-   播放进度和时间显示
-   上一首、播放/暂停、下一首、停止
-   随机、单曲循环、列表循环
-   音量控制
-   播放列表、歌词、频谱、均衡器入口

以上为功能布局要求，最终界面由皮肤资源驱动，不固定使用某一套配色。

## 二、功能模块详细规划

### 2.1 音乐播放引擎

**必须实现：**

-   播放、暂停、停止、上一首、下一首
-   拖动播放进度、音量调节
-   随机播放、单曲循环、列表循环、顺序播放
-   播放历史、断点续播
-   淡入淡出；无缝切歌视解码器能力实现
-   耳机插拔响应、蓝牙耳机控制
-   音频焦点管理、来电暂停或降低音量

格式支持规划：

  格式              规划
  ----------------- ----------------------
  MP3               必须
  FLAC              必须
  WAV               必须
  AAC / M4A         必须
  OGG               必须
  OPUS              建议
  WMA               需要额外解码方案验证
  APE               需要额外解码方案验证
  DSD / DSF / DFF   后续扩展

Android 系统音量与播放器内部音量应分开处理，避免控制冲突。APE、WMA、DSD
等格式不能仅凭 Media3 就认定可用，必须单独验证解码器及许可条件。

### 2.2 本地音乐库

-   自动扫描指定目录
-   手动选择音乐目录
-   按歌曲、歌手、专辑、文件夹分类
-   搜索歌曲
-   重复歌曲识别
-   读取 ID3、FLAC 等音频标签
-   读取专辑封面
-   编辑歌曲标签
-   删除歌曲前确认
-   忽略指定目录

通过 MediaStore 和 Storage Access
Framework（SAF）访问音乐文件，避免申请不必要的广泛存储权限。

### 2.3 播放列表

-   新建、删除、重命名播放列表
-   添加、移除歌曲
-   拖动排序、多选操作
-   播放下一首、添加到播放队列
-   保存播放位置
-   M3U / M3U8 导入导出
-   自动保存最近播放列表

### 2.4 歌词系统

![千千静听歌词窗口参考](https://img.jbzj.com/do/uploads/litimg/180627/145S1105339.gif)

*图片来源：[千千静听歌词界面参考](https://www.jb51.net/softs/621470.html)。*

-   LRC 歌词文件
-   UTF-8、GBK 等常见编码
-   歌词自动匹配、手动加载
-   歌词时间轴同步
-   歌词偏移调整
-   字体、颜色、大小设置
-   当前行高亮、双行歌词
-   背景透明度
-   独立歌词窗口
-   可选悬浮歌词（需处理 Android 悬浮窗授权和系统限制）

### 2.5 均衡器

建议提供 10 段均衡器：

31Hz、62Hz、125Hz、250Hz、500Hz、1kHz、2kHz、4kHz、8kHz、16kHz。

预设：默认、流行、摇滚、古典、爵士、低音增强、人声、自定义。

使用 Android 音频效果 API，按设备和音频会话验证实际支持情况。

### 2.6 频谱可视化

![经典播放器频谱可视化参考](https://papersstashok.weebly.com/uploads/1/4/0/7/140703221/954994654_orig.jpg)

*图片来源：[经典 Winamp
界面参考](https://papersstashok.weebly.com/blog/123-player-for-pc)。*

-   柱状频谱
-   波形
-   频谱镜像
-   多色频谱
-   可调刷新速度、柱状数量和背景
-   可关闭频谱以降低功耗

频谱分析和绘制不应阻塞 UI 线程。

### 2.7 后台播放及系统集成

-   通知栏显示歌曲信息、封面和控制按钮
-   锁屏显示播放信息
-   蓝牙耳机、方向盘和硬件媒体按键控制
-   来电暂停或降低音量
-   拔掉耳机自动暂停
-   蓝牙设备切换时正确处理音频输出
-   保存播放队列和进度，支持恢复

采用 AndroidX Media3 的 `MediaSessionService`
承载播放器和媒体会话，界面通过 `MediaController` 控制播放。

### 2.8 皮肤引擎（核心特色）

皮肤引擎必须从底层架构开始设计，不能将皮肤写死在 Compose
的颜色、字体和布局代码中。

建议采用：

**皮肤配置文件 + 图片资源 + 控件映射 + 渲染引擎。**

建议皮肤包结构：

``` text
skins/
├── classic-blue/
│   ├── skin.json
│   ├── preview.png
│   ├── background/
│   │   ├── main.png
│   │   ├── playlist.png
│   │   └── equalizer.png
│   ├── buttons/
│   │   ├── play.png
│   │   ├── pause.png
│   │   ├── stop.png
│   │   ├── previous.png
│   │   └── next.png
│   ├── controls/
│   │   ├── progress.png
│   │   ├── volume.png
│   │   └── spectrum.png
│   └── fonts/
│       └── player.ttf
```

`skin.json` 第一版示例：

``` json
{
  "id": "classic-blue",
  "name": "Classic Blue",
  "version": 1,
  "author": "TTPlayer",
  "mainWindow": {
    "width": 360,
    "height": 220,
    "background": "background/main.png"
  },
  "controls": {
    "play": {
      "image": "buttons/play.png",
      "x": 150,
      "y": 150,
      "width": 32,
      "height": 32
    }
  }
}
```

正式配置格式还需要补齐状态图、点击区域、字体、颜色、缩放、窗口锚点等字段。

皮肤系统应支持：

  能力         说明
  ------------ ------------------------------------------
  静态图片     PNG、WebP
  多状态按钮   正常、按下、禁用；悬停状态按交互设备适配
  背景图片     主窗口、列表、歌词等
  字体         自定义字体和字号
  进度条       自定义滑块及轨道
  音量条       自定义音量控件
  频谱         自定义频谱样式
  透明度       控件及背景透明度
  缩放         适配不同手机分辨率
  动态资源     GIF 等动态素材，按性能评估

皮肤管理功能：

-   内置皮肤库、皮肤预览
-   一键应用
-   ZIP 皮肤包导入、导出
-   删除皮肤、恢复默认皮肤
-   记住当前皮肤
-   损坏皮肤检测
-   皮肤版本管理

**原版皮肤兼容策略：**

1.  第一阶段建立 Android 自有皮肤格式，保证所有界面都能换肤。
2.  第二阶段研究原版 TTPlayer
    皮肤格式，制作转换器，将可解析的图片、控件和布局转换为 Android
    皮肤包。

不能假设电脑端原版皮肤可直接运行在 Android
上。原版窗口尺寸、控件坐标、字体和脚本行为均需要适配。皮肤素材的版权和授权也需要单独确认。

### 2.9 迷你播放器

-   精简播放控制
-   显示歌曲名称、进度和封面
-   快速展开完整播放器
-   支持横屏迷你界面

### 2.10 标签及封面管理

-   读取 MP3 ID3 标签
-   读取 FLAC Vorbis Comment
-   读取内嵌封面
-   编辑歌手、专辑、标题
-   修改专辑封面
-   保存标签修改
-   显示编码信息、采样率、位深、码率

### 2.11 音频高级设置

预留：

-   播放速度、音调调整
-   ReplayGain 音量标准化
-   声道控制
-   左右声道平衡
-   淡入淡出
-   音频输出设备选择
-   高级解码器插件接口

Android
系统均衡器、设备音效和应用自身音频处理可能发生冲突，需要进行设备兼容性测试。

### 2.12 设置中心

``` text
设置
├── 常规设置
├── 播放设置
├── 音频设置
├── 均衡器设置
├── 歌词设置
├── 频谱设置
├── 皮肤设置
├── 音乐库设置
├── 播放列表设置
├── 后台播放设置
└── 关于
```

## 三、技术架构

### 3.1 技术选型

  技术       选型                     作用
  ---------- ------------------------ ----------------------
  开发语言   Kotlin                   主语言
  UI         Jetpack Compose          页面、设置、管理界面
  经典绘制   Custom View / Canvas     皮肤驱动的播放器界面
  音频引擎   AndroidX Media3          播放控制和解码
  数据库     Room                     音乐库和播放列表
  配置       DataStore                播放及皮肤配置
  图片       Coil                     封面及图片资源
  文件访问   SAF                      音乐及皮肤导入
  依赖管理   Gradle Version Catalog   统一管理依赖

Compose 负责设置、音乐库和管理页面；Custom View
负责经典播放器、按钮、频谱和滑块。两者可通过 `AndroidView` 等方式集成。

### 3.2 整体架构

``` text
Android UI 层
  ├── 主播放器
  ├── 播放列表
  ├── 歌词
  ├── 均衡器
  └── 设置
        │
        ▼
业务逻辑层
  ├── 播放管理
  ├── 音乐库
  ├── 标签管理
  ├── 歌词管理
  └── 皮肤管理
        │
        ▼
基础能力层
  ├── Media3 播放引擎
  ├── Skin Engine
  ├── Room 数据库
  └── 文件系统
```

核心原则：

-   播放器界面不能直接操作 ExoPlayer。
-   所有播放操作通过统一播放控制接口完成。
-   皮肤层只负责显示和响应控件事件，不直接操作业务逻辑。
-   播放服务与界面生命周期分离。

### 3.3 项目目录结构

``` text
TTPlayer/
│
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── kotlin/com/ttplayer/app/
│
├── core/
│   ├── player/
│   ├── database/
│   ├── model/
│   ├── common/
│   └── storage/
│
├── feature/
│   ├── player/
│   ├── playlist/
│   ├── library/
│   ├── lyrics/
│   ├── equalizer/
│   ├── spectrum/
│   ├── skins/
│   └── settings/
│
├── skin-engine/
│   ├── parser/
│   ├── renderer/
│   ├── controls/
│   ├── resources/
│   └── compatibility/
│
├── playback-service/
│   ├── PlaybackService.kt
│   ├── MediaSessionManager.kt
│   └── PlaybackNotification.kt
│
├── plugins/
│   ├── decoder-api/
│   └── tag-reader/
│
├── skins/
│   ├── default/
│   ├── classic-blue/
│   └── classic-black/
│
└── gradle/
    └── libs.versions.toml
```

## 四、数据库设计

建议至少建立以下数据表：

  表名              主要字段
  ----------------- ---------------------------------------
  Song              歌曲 ID、路径、标题、歌手、专辑、时长
  Album             专辑 ID、名称、封面
  Artist            歌手 ID、名称
  Playlist          列表 ID、名称、创建时间
  PlaylistItem      列表 ID、歌曲 ID、排序
  PlayHistory       歌曲 ID、播放时间
  Skin              皮肤 ID、名称、版本、路径
  Lyrics            歌曲 ID、歌词路径、编码
  EqualizerPreset   预设名称、频段数据
  AppSettings       播放模式、音量、皮肤 ID 等

歌曲 ID
应保持稳定，不要直接使用文件路径作为唯一标识，因为用户可能移动音乐文件。还要处理文件失效、URI
授权失效、重复扫描和数据库迁移。

## 五、Android 兼容性与权限

建议以 Android 10 及以上作为首发测试范围，重点测试 Android 12～16
的行为差异，同时尽量兼容更早版本。

  权限或机制                          用途
  ----------------------------------- --------------------
  READ_MEDIA_AUDIO                    读取共享音乐库
  SAF                                 用户授权音乐目录
  FOREGROUND_SERVICE                  后台服务
  FOREGROUND_SERVICE_MEDIA_PLAYBACK   媒体播放服务
  POST_NOTIFICATIONS                  通知权限
  SYSTEM_ALERT_WINDOW                 可选悬浮歌词
  WAKE_LOCK                           需要时保持播放唤醒

不建议为了扫描全部文件而默认申请广泛存储权限。音乐文件可通过 MediaStore
和 SAF 获取；用户选择目录后，可保存长期 URI 授权。

## 六、开发阶段与实施顺序

### 阶段 1：项目基础工程（P0）

-   创建 Android Studio 项目
-   配置 Kotlin、Gradle、Media3
-   建立多模块架构
-   建立 Room 数据库
-   建立基础导航和设置页面

**验收：** 可以正常编译、安装、启动。

### 阶段 2：经典播放器主界面（P0）

-   实现经典窗口布局
-   实现播放控制按钮
-   实现音量及进度条
-   实现播放列表面板
-   实现经典按钮多状态绘制

**验收：** 界面结构和交互逻辑基本还原电脑端。

### 阶段 3：音频播放引擎（P0）

-   本地音乐扫描
-   Media3 播放器
-   播放队列
-   播放模式
-   后台播放
-   通知栏及锁屏控制

**验收：** 锁屏、切换应用、蓝牙耳机控制均正常。

### 阶段 4：皮肤引擎（P0）

-   定义皮肤包格式
-   实现 JSON 解析器
-   实现图片资源加载
-   实现控件坐标映射
-   实现皮肤缩放
-   实现皮肤切换
-   实现 ZIP 导入和导出

**验收：** 不修改程序代码即可导入新皮肤并切换。

### 阶段 5：高级音乐功能（P1）

-   歌词同步
-   均衡器
-   实时频谱
-   标签编辑
-   专辑封面
-   音频高级设置

**验收：** 各功能可以正常使用，播放时不发生明显卡顿。

### 阶段 6：完整体验（P1）

-   迷你播放器
-   横屏模式
-   皮肤管理中心
-   原版皮肤格式研究及转换
-   播放记录恢复
-   异常恢复和兼容性优化

**验收：** 形成完整可用的音乐播放器。

### 阶段 7：测试及发布

-   多品牌手机测试
-   不同 Android 版本测试
-   大型音乐库性能测试
-   后台播放稳定性测试
-   APK / AAB 打包
-   发布文档及用户手册

**验收：** 提供可安装 APK、完整源码和构建说明。

## 七、必须提前解决的技术难点

  难点                       解决方案
  -------------------------- ----------------------------------
  经典界面在手机上比例失真   使用逻辑坐标系和等比缩放
  不同分辨率适配             支持缩放、锚点和安全区域
  原版皮肤兼容               单独开发皮肤转换器
  WMA、APE 等格式            研究额外解码器
  频谱实时刷新               独立渲染线程及数据缓冲
  歌词同步误差               以播放器实际播放位置为基准
  后台被系统杀死             MediaSessionService 和恢复机制
  大型音乐库扫描慢           分页扫描、增量更新和数据库索引
  皮肤包安全                 限制解压路径、文件大小和图片尺寸

频谱和皮肤引擎必须避免让 UI 线程承担音频分析和大量图片解码工作。

## 八、最终交付标准

  交付物                要求
  --------------------- --------------------
  Android Studio 工程   完整可编译
  Kotlin 源码           不依赖闭源核心模块
  APK                   可直接安装
  AAB                   可选发布包
  默认经典皮肤          内置
  额外皮肤              至少 3 套
  皮肤开发文档          完整
  皮肤包示例            ZIP 格式
  数据库设计文档        完整
  编译说明              完整
  使用说明              完整

初始皮肤建议：

1.  **Classic Blue：** 经典蓝色
2.  **Classic Silver：** 经典银色
3.  **Classic Black：** 经典黑色

## 九、最终技术规格

  项目       方案
  ---------- -------------------------------
  项目名称   TTPlayer Android
  开发语言   Kotlin
  UI         Jetpack Compose + Custom View
  播放引擎   AndroidX Media3
  数据库     Room
  配置       DataStore
  皮肤系统   JSON + 图片资源 + 渲染引擎
  核心模块   12 个功能模块
  初始皮肤   至少 3 套
  音乐来源   本地音乐优先
  交付       源码、APK、皮肤包及文档

## 十、官方技术文档与参考资源

-   [AndroidX Media3
    官方文档](https://developer.android.com/media/media3)
-   [Media3
    后台播放](https://developer.android.com/media/media3/session/background-playback)
-   [Android
    文件访问框架](https://developer.android.com/training/data-storage/shared/documents-files)
-   [Jetpack Compose](https://developer.android.com/develop/ui/compose)
-   [千千静听经典界面帮助文档](https://www.ttplayer.co/5.9.5/help.php?t=12)
-   [千千静听皮肤参考站点](https://www.ttplayer.cn/)
-   [千千静听皮肤及界面社区参考](https://github.com/Sonic853/TTPlayer)

## 十一、建议的实际启动顺序

正式开发时，先建立 Android Studio 完整工程骨架，优先完成：

1.  经典播放器窗口
2.  皮肤解析器和渲染引擎
3.  基础本地播放引擎
4.  播放列表和后台播放

这四项是项目的技术地基。稳定后再逐步加入歌词、均衡器、频谱、标签管理和高级解码器。

------------------------------------------------------------------------

**项目目标：**
做成一款真正具有经典千千静听操作体验、支持完整本地音乐播放、可以自由更换和扩展皮肤的
Android 音乐播放器。

**图片说明：** 本文中的图片通过 Markdown
图片链接嵌入，查看文件时需要联网加载。图片用于界面设计参考，原始图片版权归各自权利人所有；正式产品应使用获得授权的素材或自行制作的皮肤资源。
