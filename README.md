# MoreScript

一款 Axiom 附属 Mod，丰富了部分功能并添加了一些趣味功能。

An Axiom addon mod that enriches features and adds some fun functionalities.

## Lua Script API

MoreScript 为 Axiom Script 扩展了 **70+ 个 Lua 函数**和 **13 个全局变量**。

### 世界 / 方块查询

| 函数 | 说明 |
|------|------|
| `getBlock(x, y, z)` | 获取指定坐标方块的基础 ID（不含属性） |
| `getBlockState(x, y, z)` | 获取指定坐标方块的完整 BlockState ID（含属性） |
| `setBlock(x, y, z, blockId)` | 暂存方块修改，批量提交后生效 |
| `getHighestBlockYAt(x, z)` | 获取 X/Z 列最高的非空气 Y 坐标 |
| `isSolid(blockId)` | 判断方块是否为固体 |
| `isBlockTagged(blockId, tag)` | 判断方块是否属于指定 Tag（如 `"minecraft:logs"`） |
| `getBlockRGB(blockId)` | 获取方块的纹理代表色（RGB 整数） |
| `findClosestBlockToRGB(rgb, flags, index)` | 按 RGB 值查找最接近的方块 |
| `getBlockProperty(blockId, "propName")` | 读取 BlockState 的单个属性值 |
| `withBlockProperty(blockId, "prop=value")` | 设置 BlockState 的单个属性值 |
| `getBlockProperties(x, y, z)` | 读取坐标处方块的所有属性（实时世界） |

### 方块分析（BlockApi）

| 函数 | 说明 |
|------|------|
| `getNeighbors(x, y, z, includeVertical)` | 获取相邻方块的 ID 表（n/s/e/w/ne/nw/se/sw） |
| `inferStairState(x, y, z, blockId)` | 自动推断楼梯的 shape 和 facing 属性 |
| `listBlockProperties(blockId)` | 列出方块的所有可能属性及值 |
| `withBlockProperties(blockId, props)` | 批量设置 BlockState 属性（表形式） |
| `getConnectedBlocks(x, y, z, blockId)` | 6 面 BFS 查找所有相连的同类型方块 |

### 光照等级（LightLevelApi）

| 函数 | 说明 |
|------|------|
| `getLightLevel(x, y, z)` | 获取综合光照等级（0-15） |
| `getBlockLightLevel(x, y, z)` | 获取方块光照等级（0-15） |
| `getSkyLightLevel(x, y, z)` | 获取天空光照等级（0-15） |

### 颜色工具（ColorApi）

| 函数 | 说明 |
|------|------|
| `rgb(r, g, b)` | 打包 RGB 三通道为单个整数（`r<<16\|g<<8\|b`） |
| `unpackRGB(triplet)` | 解包 RGB 整数为 r, g, b（0-255） |
| `rgbToHSL(r, g, b)` | RGB 转 HSL（h: 0-360, s/l: 0-1） |
| `hslToRGB(h, s, l)` | HSL 转 RGB |
| `rgbToHSV(r, g, b)` | RGB 转 HSV |
| `hsvToRGB(h, s, v)` | HSV 转 RGB |

### 数学工具（MathApi）

| 函数 | 说明 |
|------|------|
| `lerp(a, b, t)` | 线性插值：`a + (b-a)*t` |
| `lerp3(x1,y1,z1, x2,y2,z2, t)` | 3D 线性插值 |
| `map(value, inMin, inMax, outMin, outMax)` | 范围重映射 |
| `clamp(value, min, max)` | 限制值到 [min, max] |
| `degToRad(deg)` | 角度转弧度 |
| `radToDeg(rad)` | 弧度转角度 |
| `sinDeg(deg)` | 正弦（角度制） |
| `cosDeg(deg)` | 余弦（角度制） |
| `atan2Deg(y, x)` | 反正切（返回度，-180~180） |

### 距离函数（DistanceApi）

| 函数 | 说明 |
|------|------|
| `distance(x1,y1,z1, x2,y2,z2)` | 3D 欧几里得距离 |
| `distanceSquared(x1,y1,z1, x2,y2,z2)` | 3D 欧几里得距离平方（无 sqrt） |
| `manhattanDistance(x1,y1,z1, x2,y2,z2)` | 曼哈顿距离 |
| `chebyshevDistance(x1,y1,z1, x2,y2,z2)` | 切比雪夫距离 |
| `horizontalDistance(x1,y1,z1, x2,y2,z2)` | 水平距离（忽略 Y） |
| `horizontalDistanceSquared(x1,y1,z1, x2,y2,z2)` | 水平距离平方（忽略 Y） |

### 旋转 / 变换（RotationApi）

| 函数 | 说明 |
|------|------|
| `rotateX(x,y,z, cx,cy,cz, angle)` | 绕 X 轴旋转（YZ 平面） |
| `rotateY(x,y,z, cx,cy,cz, angle)` | 绕 Y 轴旋转（XZ 平面） |
| `rotateZ(x,y,z, cx,cy,cz, angle)` | 绕 Z 轴旋转（XY 平面） |
| `rotate(x,y,z, cx,cy,cz, yaw, pitch)` | 完整旋转（先偏航再俯仰） |
| `lookVector(yaw, pitch)` | 偏航/俯仰转方向向量 |

### 编辑 / 工具（MiscApi）

| 函数 | 说明 |
|------|------|
| `closeGaps(x1,y1,z1, x2,y2,z2, iterations)` | 迭代填充内部空洞（封闭空隙） |
| `openGaps(x1,y1,z1, x2,y2,z2, iterations)` | 迭代侵蚀暴露面（扩大空隙） |
| `floodFill(x, y, z, block)` | 6 面泛洪填充同类型方块 |

### 基本噪声（BasicNoiseApi）

> 优先使用 Rust 原生引擎，自动回退到 Java 实现。

| 函数 | 说明 |
|------|------|
| `getPerlinNoise(x, y, z, seed)` | 3D Perlin 噪声（固定频率 0.1），返回 [0,1] |
| `getWhiteNoise(x, y, z, seed)` | 纯哈希白噪声，返回 [0,1] |
| `getFBMNoise(x,y,z, seed, noiseType, octaves, persistence, lacunarity)` | FBM 分形噪声 |
| `getTurbulenceNoise(x,y,z, seed, noiseType, octaves, persistence, lacunarity)` | 湍流噪声（绝对值叠加） |
| `getRidgeNoise(x,y,z, seed, noiseType, octaves, persistence, lacunarity)` | 山脊噪声（反转绝对值） |
| `getDomainWarpNoise(x,y,z, seed, noiseType, freq, strength)` | 域扭曲噪声 |
| `getCurlNoise(x,y,z, seed, noiseType, freq)` | 旋度噪声（返回 3D 向量 cx/cy/cz） |

### 细胞噪声（CellularNoiseApi）

| 函数 | 说明 |
|------|------|
| `getWorleyNoise(x,y,z, seed, freq, w1,w2,w3, jitter)` | Worley 细胞噪声（加权前 3 近点距离） |
| `getVoronoiEdgeJitter(x,y,z, seed, jitter)` | Voronoi 边缘检测噪声 |

### 频谱噪声（SpectralNoiseApi）

| 函数 | 说明 |
|------|------|
| `getGaborNoise(x,y,z, seed, freq, anisotropy, direction, kernelWidth)` | Gabor 各向异性噪声（木纹/拉丝效果） |
| `getWaveletNoise(x,y,z, seed, octaves, persistence, lacunarity)` | 小波噪声（抗锯齿频段限制） |
| `getBlueNoise(x,y,z, seed, radius)` | 蓝噪声（均匀分布、无丛聚） |
| `getLatticeConvolutionNoise(x,y,z, seed, cellSize, kernelRadius, kernelCount)` | 格点卷积噪声 |
| `getPhasorNoise(x,y,z, seed, count, freq, anisotropy, spiral)` | 相位噪声（流动波状纹理） |
| `getPinkNoise(x,y,z, seed, beta)` | 粉红噪声（1/f 频谱） |

### 聚合噪声（AggregateNoiseApi）

| 函数 | 说明 |
|------|------|
| `getMetaballNoise(x,y,z, seed, range, jitter)` | 元球噪声（blobby 效果） |
| `getSplatterNoise(x,y,z, seed)` | 飞溅噪声（散落斑点） |

### Axiom 兼容别名

| 函数 | 说明 |
|------|------|
| `getSimplexNoise(x, y, z, seed)` | 兼容 Axiom 的 Simplex 噪声（委托至原生引擎） |
| `getVoronoiEdgeNoise(x, y, z, seed, jitter)` | 兼容 Axiom 的 Voronoi 边缘噪声 |
| `isSelected()` | 兼容桩（始终返回 `true`） |

### 内置函数

| 函数 | 说明 |
|------|------|
| `import("path")` | 导入 Lua 模块（支持通配符 `*` 和 `dir.*`） |
| `print(...)` | 输出到 IDE 控制台 + 游戏聊天栏 |

### 全局变量

| 变量 | 类型 | 说明 |
|------|------|------|
| `x`, `y`, `z` | number | 当前迭代的方块坐标 |
| `index` | number | 当前迭代索引 |
| `player_x`, `player_y`, `player_z` | number | 玩家世界坐标 |
| `player_yaw`, `player_pitch` | number | 玩家偏航/俯仰角（度） |
| `activeBlockState` | number | Axiom 当前活动方块 ID |
| `blocks` | table | 方块名 → BlockState ID 映射表 |
| `gizmo_points` | table | 控制点数组 `{{x,y,z}, ...}` |
| `gizmo_count` | number | 控制点数量 |
