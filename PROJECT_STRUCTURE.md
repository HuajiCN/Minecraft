# AI Miner Plugin - 项目结构

```
AI-Miner-Source/
├── pom.xml                           # Maven构建配置
├── README.md                         # 项目说明文档
└── src/
    └── main/
        ├── java/
        │   └── com/
        │       └── aiminer/
        │           ├── ai/           # AI决策系统
        │           │   ├── AIDecisionEngine.java    # AI决策引擎
        │           │   └── OreIdentifier.java       # 矿石识别器
        │           ├── mining/       # 挖矿机器人
        │           │   ├── MiningRobot.java          # 挖矿机器人核心
        │           │   └── MiningRobotManager.java   # 机器人管理器
        │           ├── pathfinding/  # 路径规划
        │           │   └── PathFinder.java           # A*路径规划器
        │           ├── plugin/       # 插件主类
        │           │   └── AIMinerPlugin.java        # 插件入口
        │           └── safety/       # 安全系统
        │               └── DangerDetector.java       # 危险检测器
        └── resources/
            ├── config.yml            # 配置文件
            └── plugin.yml            # 插件描述文件
```

## 文件说明

### 核心模块
- **AIDecisionEngine.java**: AI决策引擎，整合所有AI功能
- **MiningRobot.java**: 挖矿机器人核心类，实现自主挖矿逻辑
- **PathFinder.java**: A*路径规划算法实现
- **DangerDetector.java**: 危险感知与避障系统

### 辅助模块
- **OreIdentifier.java**: 矿石识别与价值评估
- **MiningRobotManager.java**: 机器人生命周期管理
- **AIMinerPlugin.java**: 插件主类，处理命令和事件

### 配置文件
- **pom.xml**: Maven项目配置，定义依赖和构建参数
- **plugin.yml**: Spigot插件描述文件
- **config.yml**: 插件运行时配置

## 构建说明

```bash
# 使用Maven构建
mvn clean package

# 生成的JAR文件位于
target/AI-Miner-Plugin-1.0.0.jar
```

## 功能模块

1. **AI决策系统**: 智能矿石识别、价值评估、决策制定
2. **路径规划系统**: A*算法、避障、最优路径寻找
3. **安全系统**: 岩浆检测、怪物检测、虚空检测
4. **挖矿系统**: 自动挖矿、工具选择、物品管理
5. **命令系统**: 玩家命令处理、状态查询、配置管理