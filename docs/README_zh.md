# Spigot 插件开发入门教程

手把手带你搭建 Minecraft 插件开发环境，从零开始，到能在本地服务器上实时调试自己的插件。

---

## 准备工作

在开始之前，需要先安装以下工具：

- [IntelliJ IDEA](https://www.jetbrains.com/zh-cn/idea/download/)（社区版免费，足够用）
- [Java 21（Eclipse Temurin 版本）](https://adoptium.net/temurin/releases/?version=21)
- Minecraft Java 版正版账号

---

## 第一步：创建项目

打开 IntelliJ IDEA，新建项目，按照下表填写各项参数：

| 字段 | 填写内容 |
|---|---|
| Group | Plugin |
| Template | Spigot |
| Build System | Maven |
| Language | Java |
| Minecraft Version | 1.21.3（或你目标服务器的版本） |
| JDK | Java 21 |

> ⚠️ **避免把项目放在 C 盘。** Windows 系统盘的权限限制可能导致服务器运行时无法写入文件（比如无法生成地图存档），报错又难排查。建议放在 D 盘或其他数据盘。

---

## 第二步：搭建本地调试服务器

### 2.1 创建服务器目录

在项目根目录下新建一个文件夹，命名为 `run`，用来放服务器的所有文件。把服务器和源代码分开，是为了避免 IDEA 误把服务器文件当作项目代码来索引，影响编辑器性能。

### 2.2 下载服务器核心

从 [SpigotMC 官方 BuildTools 页面](https://www.spigotmc.org/wiki/buildtools/) 下载对应版本的 Spigot JAR，放进 `run` 文件夹。

> 💡 **官方推荐用 BuildTools 自行编译**，这样能保证和你的目标版本完全一致。如果只是本地调试，直接下载预编译版本也没问题。

### 2.3 创建启动脚本

在 `run` 文件夹里新建一个文本文件，把下面的内容粘贴进去（**注意修改路径**）：

```bat
@echo off
:start
cd /d "D:\你的项目路径\run"
"C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot\bin\java" -jar spigot-1.21.3.jar nogui
pause
goto start
```

> ⚠️ **常见坑：** `java"` 和 `-jar` 之间必须有一个空格。漏掉这个空格，命令行会把 `"java"-jar` 当成一个整体，报"找不到命令"的错误。

把文件后缀从 `.txt` 改成 `.bat`，双击运行。

**第一次运行会直接停下来**，这是正常的——服务器需要你先同意用户协议。找到 `run/eula.txt`，用记事本打开，把：

```
eula=false
```

改成：

```
eula=true
```

保存后再次双击 `start.bat`，服务器就会正常启动并生成所有必要的文件。

### 2.4 修改服务器配置

打开 `run/server.properties`，找到以下几行，改成对应的值：

```properties
gamemode=creative
server-ip=127.0.0.1
server-port=25565
motd=本地调试服务器
```

> ⚠️ **注意：** `server.properties` 不支持行内注释。如果你在某个值后面加了 `# 备注`，这个注释会被当作值的一部分——比如服务器名称就会变成"本地调试服务器 # 备注"原样显示出来。

### 2.5 进入游戏测试

启动 Minecraft，进入**多人游戏 → 添加服务器**，地址填 `127.0.0.1:25565`，就能连接到本地服务器了。

---

## 第三步：配置 IDEA 项目

### 排除服务器目录

依次打开 **File → Project Structure → Modules**，找到 `run` 文件夹，右键标记为 **Excluded（排除）**。

这样做的原因：IDEA 默认会扫描项目下的所有文件夹，把服务器的几千个文件也纳入索引，会让编辑器变慢，搜索结果也会混入无关内容。排除之后，IDEA 就只关注你的源代码。

---

## 第四步：打包并部署插件

点开右侧的 Maven 侧边栏，按路径执行打包命令：

```
Maven → 你的项目名 → Lifecycle → package
```

打包完成后，项目里会出现一个 `target/` 目录，里面有两个 JAR 文件：

- `你的插件名.jar` ← **这个是要用的**
- `original-你的插件名.jar` ← 这个是未打包依赖的版本，忽略即可

把 `你的插件名.jar` 复制到 `run/plugins/` 文件夹下。

---

## 第五步：配置 IDEA 运行/调试

设置好运行配置之后，就能直接在 IDEA 里一键启动调试服务器，不用每次手动去双击 `.bat` 文件。

1. 点击顶部工具栏右侧的 **Edit Configurations（编辑配置）**
2. 点击 **+**，选择 **JAR Application**
3. 按照下表填写：

| 字段 | 填写内容 |
|---|---|
| Name | Spigot 1.21.3 |
| Path to JAR | `./run/spigot-1.21.3.jar` |
| Program arguments | `nogui` |
| Working directory | `./run` |

同时勾选 **Allow multiple instances** 和 **Store as project file**。

点击 **Debug（调试）** 按钮启动。服务器加载完毕后，如果你的插件 `onEnable()` 里有打印日志，就会在控制台看到对应输出，说明插件成功加载了。

---

## 项目目录结构参考

```
你的项目/
├── src/
│   └── main/
│       ├── java/             # 插件源代码
│       └── resources/
│           └── plugin.yml    # 插件元信息
├── run/                      # 本地调试服务器（已从 IDEA 索引中排除）
│   ├── plugins/              # 把编译好的 JAR 放这里
│   ├── server.properties     # 服务器配置
│   ├── eula.txt
│   └── start.bat             # 启动脚本
└── pom.xml
```

---

## 开发循环

搭建好环境之后，日常的开发流程就是：

1. 修改 `src/` 下的代码
2. 执行 `mvn package` 重新打包
3. 把新 JAR 复制到 `run/plugins/`
4. 重启服务器（或使用 `/reload confirm` 热重载，但热重载有坑，重启更稳）
5. 在游戏里验证效果

---

## 常见问题

**Q：服务器启动后报 `Error: Unable to access jarfile`**
A：检查 `start.bat` 里的 JAR 文件名是否和 `run/` 目录里的文件名完全一致，包括版本号。

**Q：插件加载了但命令不生效**
A：检查 `plugin.yml` 里是否正确注册了命令，`commands:` 节点的缩进必须正确。

**Q：每次都要手动复制 JAR，太麻烦了**
A：可以在 `pom.xml` 里配置 Maven 的 `copy` 插件，让打包后自动把 JAR 复制到 `run/plugins/`。
