# MoreScript 多版本差异总表（基准：1.21.4）

## 基线行为 (MC 1.21.4)

| 项目 | 值 |
|------|-----|
| 线框格式 | `VertexFormats.LINES`（`[Position, Color, Normal]`） |
| DrawMode | `net.minecraft.client.render.VertexFormat.DrawMode.DEBUG_LINES` |
| Axiom 管线 | `setupPipeline(AxiomRenderPipeline)` 单参数，**无格式校验** |
| NBT | `getCompound(K)` 直接返回 `NbtCompound`，`getString(K)` 直接返回 `String` |
| WallBlock | `EAST_SHAPE`, `WEST_SHAPE`, `NORTH_SHAPE`, `SOUTH_SHAPE` |
| 粒子贴图 | `BlockStateModel.getParticleSprite()` |
| Entity 位置 | `player.getPos()` |

---

## 版本差异矩阵

| 变更点 | 1.21.4 | 1.21.5 | 1.21.8 | 1.21.10 | 1.21.11 |
|--------|--------|--------|--------|---------|---------|
| **线框 `LINES_FORMAT`** | `VertexFormats.LINES` | `POSITION_COLOR_NORMAL` | `POSITION_COLOR_NORMAL` | `POSITION_COLOR_NORMAL` | 4元素 builder |
| **格式元素** | `[Pos,Color,Normal]` | `[Pos,Color,Normal]` | `[Pos,Color,Normal]` | `[Pos,Color,Normal]` | `[Pos,Color,Normal,LineWidth]` |
| **DrawMode** | `DEBUG_LINES` | `LINES` | `LINES` | `LINES` | `LINES` |
| **Axiom 格式校验** | ❌ 无 | ✅ 有 | ✅ 有 | ✅ 有 | ✅ 有 |
| **NBT `getCompound()`** | 直接返回 | `Optional` | `Optional` | `Optional` | `Optional` |
| **NBT `getString()`** | 直接返回 | `Optional` | `Optional` | `Optional` | `Optional` |
| **WallBlock 字段** | `XXX_SHAPE` | `XXX_WALL_SHAPE` | `XXX_WALL_SHAPE` | `XXX_WALL_SHAPE` | `XXX_WALL_SHAPE` |
| **粒子贴图** | `getParticleSprite()` | `particleSprite()` | `particleSprite()` | `particleSprite()` | `particleSprite()` |
| **Entity.getPos** | ✅ | ✅ | ✅ | `getLerpedPos(1.0f)` | `getLerpedPos(1.0f)` |
| **VertexFormatElement.LINE_WIDTH** | ❌ | ❌ | ❌ | ❌ | ✅ |

---

## 影响文件清单

| 文件 | 涉及变更 |
|------|---------|
| `src/client/java/com/morescript/tools/shared/WireframeUtils.java` | LINES_FORMAT, DrawMode |
| `src/client/java/com/morescript/tools/ShapeTool.java` | LINES_FORMAT, DrawMode |
| `src/client/java/com/morescript/tools/ModellingTool.java` | LINES_FORMAT, DrawMode |
| `src/client/java/com/morescript/tools/RunTool.java` | LINES_FORMAT, DrawMode |
| `src/client/java/com/morescript/tools/shared/BlockPalette.java` | NBT API (1.21.5+) |
| `src/client/java/com/morescript/tools/shared/VoxelBlockStates.java` | WallBlock 字段 (1.21.5+) |
| `src/client/java/com/morescript/tools/shared/BlockColorPalette.java` | 方法重命名 (1.21.5+) |
| `src/client/java/com/morescript/exec/ScriptBuiltins.java` | player.getPos (1.21.10+) |

---

## 逐版本修复代码

### 1.21.11

```java
// LINES_FORMAT: 4元素自定义 builder（含 LINE_WIDTH）
private static final com.mojang.blaze3d.vertex.VertexFormat LINES_FORMAT =
    com.mojang.blaze3d.vertex.VertexFormat.builder()
        .add("Position", com.mojang.blaze3d.vertex.VertexFormatElement.POSITION)
        .add("Color", com.mojang.blaze3d.vertex.VertexFormatElement.COLOR)
        .add("Normal", com.mojang.blaze3d.vertex.VertexFormatElement.NORMAL)
        .add("LineWidth", com.mojang.blaze3d.vertex.VertexFormatElement.LINE_WIDTH)
        .build();

// DrawMode
var buf = vcp.begin(com.mojang.blaze3d.vertex.VertexFormat.DrawMode.LINES, LINES_FORMAT);

// player.getPos → getLerpedPos
player.getLerpedPos(1.0f)
```

### 1.21.10

```java
// LINES_FORMAT: 直接引用 POSITION_COLOR_NORMAL
private static final com.mojang.blaze3d.vertex.VertexFormat LINES_FORMAT =
    net.minecraft.client.render.VertexFormats.POSITION_COLOR_NORMAL;

// DrawMode
var buf = vcp.begin(com.mojang.blaze3d.vertex.VertexFormat.DrawMode.LINES, LINES_FORMAT);

// player.getPos → getLerpedPos
player.getLerpedPos(1.0f)
```

### 1.21.8 / 1.21.5

```java
// LINES_FORMAT: 直接引用 POSITION_COLOR_NORMAL
private static final com.mojang.blaze3d.vertex.VertexFormat LINES_FORMAT =
    net.minecraft.client.render.VertexFormats.POSITION_COLOR_NORMAL;

// DrawMode
var buf = vcp.begin(com.mojang.blaze3d.vertex.VertexFormat.DrawMode.LINES, LINES_FORMAT);
```

### 1.21.5+ 通用修复

```java
// BlockPalette.java — NBT
NbtCompound palette = tag.getCompoundOrEmpty(NBT_KEY);      // 原: tag.getCompound(NBT_KEY)
String s = palette.getString("slot" + i, "");               // 原: palette.getString("slot" + i)

// VoxelBlockStates.java — WallBlock
WallBlock.EAST_WALL_SHAPE   // 原: WallBlock.EAST_SHAPE
WallBlock.WEST_WALL_SHAPE   // 原: WallBlock.WEST_SHAPE
WallBlock.NORTH_WALL_SHAPE  // 原: WallBlock.NORTH_SHAPE
WallBlock.SOUTH_WALL_SHAPE  // 原: WallBlock.SOUTH_SHAPE

// BlockColorPalette.java
mc.getBlockRenderManager().getModel(state).particleSprite()
// 原: mc.getBlockRenderManager().getModel(state).getParticleSprite()
```

---

## 1.21.4 / 1.21.3 / 1.21.1（无需修改的版本）

```java
// 原始代码，无需变更
var buf = vcp.begin(net.minecraft.client.render.VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.LINES);
```

Axiom 5.4.2 for 1.21.4 使用 `setupPipeline(AxiomRenderPipeline)` 单参数签名，不校验格式。1.21.3 与 1.21.1 同理。

---

## Axiom 格式校验原理 (1.21.5+)

`AxiomRenderer.setupPipeline(AxiomRenderPipeline, VertexFormat, DrawMode)` 构建管线后：

```java
if (!pipeline.getVertexFormat().equals(userVertexFormat)) {
    throw IllegalStateException("RenderPipeline has ..., expected ...");
}
```

使用 `VertexFormat.equals()` 比较（值比较，非引用）。必须使用与 Axiom 管线**完全一致**的 `VertexFormat` 常量引用。

---

## 26.x 版本 (MC 26.1 / 26.2)

### 命名系统切换：yarn → mojmap

26.x 使用 Mojang 官方映射（mojmap），所有类名和方法名与 1.21.x (yarn) 不同。

| 类别 | 1.21.x (yarn) | 26.x (mojmap) |
|------|--------------|---------------|
| 顶点格式类 | `VertexFormats` | `DefaultVertexFormat` |
| 画制模式类 | `VertexFormat.DrawMode` | 26.1: `VertexFormat.Mode` / 26.2: `PrimitiveTopology` |
| Block 包 | `net.minecraft.block.*` | `net.minecraft.world.level.block.*` |
| NBT 包 | `net.minecraft.nbt.NbtCompound` | `net.minecraft.nbt.CompoundTag` |
| Vec3 | `net.minecraft.util.math.Vec3d` | `net.minecraft.world.phys.Vec3` |
| Identifier | `net.minecraft.util.Identifier` | `net.minecraft.resources.Identifier` |
| BlockPos | `net.minecraft.util.math.BlockPos` | `net.minecraft.core.BlockPos` |
| 客户端 | `MinecraftClient` | `Minecraft` |
| PoseStack | `.push()` `.pop()` `.peek()` | `.pushPose()` `.popPose()` `.last()` |
| Vec3.scalar | `.multiply(double)` | `.scale(double)` |
| 属性操作 | `.with(prop, val)` `.get(prop)` | `.setValue(prop, val)` `.getValue(prop)` |
| BlockState默认 | `.getDefaultState()` | `.defaultBlockState()` |
| 方块实体接口 | `BlockEntityProvider` | `EntityBlock` |
| 光线查询 | `world.getLightLevel(pos)` | `level.getLightEngine().getRawBrightness(pos, 0)` |
| 玩家消息 | `player.sendMessage()` | `player.sendSystemMessage()` |
| 语言设置 | `mc.options.language` | `mc.getLanguageManager().getSelected()` |
| 资源读取 | `resource.getInputStream()` | `resource.open()` |
| 注册中心迭代 | `Registries.BLOCK` | `net.minecraft.core.registries.BuiltInRegistries.BLOCK` |
| gradle.properties | `yarn_mappings=...` | **删除此行**（mojmap 自动处理） |
| Java 版本 | 21 | **25** |

### 26.1 vs 26.2 差异

| 项目 | 26.1 | 26.2 |
|------|------|------|
| Axiom 版本 | 5.4.2 | 5.5.0 |
| DrawMode API | `VertexFormat.Mode.LINES` | `PrimitiveTopology.LINES` |
| Axiom wireframe | `renderPipeline(..., mesh, false)` 直传 MeshData | 需 `AxiomDrawBuffer` 包装 |
| 染色玻璃板 | `Blocks.LIGHT_GRAY_STAINED_GLASS_PANE` | `Blocks.STAINED_GLASS_PANE.lightGray()` (ColorCollection) |
| axiomclientapi | 从 Axiom jar 内 `META-INF/jars/` 提取 | 同 |

### 26.x 线框修复代码

```java
// 26.1
private static final VertexFormat LINES_FORMAT = DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH;
var buf = vcp.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.LINES, LINES_FORMAT);

// 26.2
private static final VertexFormat LINES_FORMAT = DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH;
var buf = vcp.begin(com.mojang.blaze3d.PrimitiveTopology.LINES, LINES_FORMAT);
// 需要 AxiomDrawBuffer 包装:
var drawBuf = new AxiomDrawBuffer(AxiomBufferUsage.STATIC_READ);
drawBuf.upload(mesh);
AxiomRenderer.renderPipeline(pipeline, (RenderTarget) null, drawBuf);
```

---

## NBT 保留修复 (26.x)

### 问题

体素化放置方块时，`CustomBlockState` 中的 NBT（如命令方块指令、箱子内容）在转换为 `BlockState` 后被丢弃。

```java
// 旧：NBT 丢失
CustomBlockState cbs = widgets[slot].getBlockState();
return cbs.getVanillaState(); // ← NBT 丢弃
```

### 修复

1. **`BlockPalette.getNbtForSlot(int slot)`** — 从序列化的 `CustomBlockState` 字符串中解析 NBT CompoundTag
2. **`VoxelizationHelper.executeVoxel()`** — 在体素化循环中收集每个方块的 NBT，压缩为 `CompressedBlockEntity`，存入 `Long2ObjectMap`
3. 通过 `RegionHelper.pushBlockRegionChange(region, nbtMap, ...)` 将 NBT 随方块变更一起提交

### 影响文件

| 文件 | 变更 |
|------|------|
| `BlockPalette.java` | 新增 `getNbtForSlot(int)` 方法 |
| `VoxelizationHelper.java` | `executeVoxel()` 方法签名增加 `BlockPalette palette` 参数；内部收集 NBT map；`pushBlockRegionChange` 改用 NBT 感知重载 |
| `ImportTool/ModellingTool/ShapeTool.java` | `executeVoxel` 调用增加 `palette` 参数（非调色板工具传 `null`） |

---

## 墙/玻璃板连接属性修复 (26.x)

### 问题

26.x 迁移时，`VoxelBlockStates.buildWallStates()` 和 `buildPaneStates()` 被临时简化为全默认状态，导致体素化生成的墙和玻璃板没有任何连接属性。

### 修复代码

```java
// WallBlock — 26.x mojmap
states[i] = Blocks.COBBLESTONE_WALL.defaultBlockState()
    .setValue(WallBlock.EAST,  pats[i][0] ? WallSide.TALL : WallSide.NONE)
    .setValue(WallBlock.WEST,  pats[i][1] ? WallSide.TALL : WallSide.NONE)
    .setValue(WallBlock.NORTH, pats[i][2] ? WallSide.TALL : WallSide.NONE)
    .setValue(WallBlock.SOUTH, pats[i][3] ? WallSide.TALL : WallSide.NONE)
    .setValue(WallBlock.UP, false);

// IronBarsBlock (玻璃板) — 26.x mojmap
states[i] = Blocks.LIGHT_GRAY_STAINED_GLASS_PANE.defaultBlockState()   // 26.1
states[i] = Blocks.STAINED_GLASS_PANE.lightGray().defaultBlockState()   // 26.2
    .setValue(IronBarsBlock.EAST,  pats[i][0])
    .setValue(IronBarsBlock.WEST,  pats[i][1])
    .setValue(IronBarsBlock.NORTH, pats[i][2])
    .setValue(IronBarsBlock.SOUTH, pats[i][3]);
```

> **注意**：`BlockPalette.DEFAULT_BLOCKS[6]`（PANE 槽位默认方块）也必须改为淡灰色玻璃板，否则有调色板时会被覆盖。

### 影响文件

| 文件 | 变更 |
|------|------|
| `VoxelBlockStates.java` | 恢复 `buildWallStates()` / `buildPaneStates()` 完整实现；新增 `import IronBarsBlock` |
| `BlockPalette.java` | `DEFAULT_BLOCKS[6]` 改为淡灰色玻璃板 |

---

## BlockColorPalette 简化 (26.x)

MC 26.x 中 `BlockFamilies` / `BlockFamily` 数据生成 API 已移除，`BlockColorPalette` 中依赖此 API 的代码被注释。`averageTextureColor()` 块渲染纹理采样暂未适配 26.x 新 API，返回 `null`（调色板仍可按 block ID 配色）。
