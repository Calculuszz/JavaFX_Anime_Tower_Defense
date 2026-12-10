# ถึง Max — สิ่งที่ branch `feature/class-zones` แก้ (จาก taming / role A)

Branch นี้แตกจาก `main` (หลัง PR #8) มี 3 ฟีเจอร์: **Unit limit**, **Class zone**, **อัปเกรด 5 ดาว + เลือกสาย**
เทส: 281/281 ผ่าน · บอทใน `FullStageTest` เล่นชนะครบ 8 ด่าน

---

## 🔴 Priority สูง — ไฟล์ของ Max ที่ถูกแก้ (ระวังชนตอน merge)

### 1. `src/main/java/animetd/gui/GameScene.java` (+128 / ไฟล์ของ Max ทั้งไฟล์)
ถ้า Max แก้ GameScene อยู่ใน branch อื่น **จะ conflict แน่นอน** — เช็คจุดเหล่านี้:

| ส่วน | เปลี่ยนอะไร |
|---|---|
| ฟิลด์ใหม่ | `unitLimitLabels` (List<Label>), `pathBox` (HBox) |
| การ์ดยูนิต (แถบขวา) | เพิ่ม label "วางแล้ว/ลิมิต" เช่น `2/5` และการ์ดเป็นสีแดงตอน hover ถ้าเต็มลิมิต |
| `buildBottomHud()` | เพิ่ม `pathBox` = ปุ่มเลือกสาย 1 ปุ่มต่อ `UnitPath.values()` (Power / Speed / Range) ใต้ปุ่ม Upgrade/Target/Sell |
| `refreshInspector()` | หัวการ์ดเปลี่ยนจาก `Lv.x/3` เป็นดาว `★★★☆☆` + ชื่อสาย · โชว์/ซ่อน `pathBox` ตาม `unit.canChoosePath()` |
| `upgradeSelectedUnit()` | ถึง ★5 เด้ง toast "MAX stars! Choose a path below." |
| เมธอดใหม่ `chooseSelectedPath(UnitPath)` | เรียก `gameState.choosePath(...)` + เอฟเฟกต์วง/ข้อความสีชมพู |
| เมธอดใหม่ `drawZones(GraphicsContext)` | วาดช่องโซน MELEE/RANGED, ช่องนอกโซน (ฉาก) ทำสีมืด |
| hover ตอนวางยูนิต | ช่องเขียว/แดงเช็คโซนด้วย (`gameState.canPlace(type, col, row)`) |
| toast ตอนวางไม่ได้ | ข้อความใหม่สำหรับ `PlaceResult.WRONG_ZONE` และ `LIMIT_REACHED` |

### 2. `src/main/resources/data/stage1.json` – `stage8.json` (stage2–8 Max เป็นคนทำ)
- **เพิ่มแค่ฟิลด์ `"zones"`** ท้ายไฟล์ — ไม่ได้แตะ path, waves, startMoney, ชื่อด่าน
- ถ้า Max แก้ path ของด่านไหน **โซนต้องย้ายตาม** (โซนต้องติดถนนสำหรับ MELEE) ไม่งั้น `ZoneDesignTest` จะ fail และ stage อาจวางยูนิตไม่ได้
- รูปแบบ: `{ "type": "MELEE", "from": [col, row], "to": [col, row] }` หน่วยเป็นช่อง (tile) ไม่ใช่ pixel

### 3. `src/main/java/animetd/entity/Unit.java` (Max เคยแก้ 1 ครั้ง)
- `MAX_LEVEL` 3 → **5**
- `UPGRADE_DAMAGE_MULTIPLIER` 1.5 → **1.3**
- ราคาอัป: เดิม `cost × level` → ใหม่ `cost × 1.5^(level−1)` (100, 150, 225, 338)
- `cooldown` เลิกเป็น `final` (สาย SPEED ต้องแก้ค่า)
- เพิ่ม `canChoosePath()`, `choosePath(UnitPath)`, `getPath()`
- ⚠️ ถ้า GUI ที่ไหนเขียน `"/3"` หรือคิดว่า level สูงสุด = 3 ไว้ ให้ใช้ `Unit.MAX_LEVEL` แทน

### 4. `src/main/java/animetd/logic/GameState.java` (Max เคยแก้ 1 ครั้ง)
- เมธอดใหม่ที่ GUI ใช้ได้: `canPlace(UnitType, col, row)`, `getZone(col, row)`, `getPlacedCount(UnitLine)`, `getUnitLimit(UnitLine)`, `choosePath(Unit, UnitPath)`
- `placeUnit` คืนค่าใหม่ได้ 2 แบบ: `WRONG_ZONE`, `LIMIT_REACHED`

---

## 🟡 กฎเกมที่เปลี่ยน (Max ควรรู้ตอนออกแบบด่าน/GUI)

**Class zone** — ช่องนอกโซน = ฉาก **วางอะไรไม่ได้เลย**
| โซน | วางได้ |
|---|---|
| `MELEE` | Swordsman, Support |
| `RANGED` | Archer, Mage, Support |

ความยาก: ช่องโซนลดลงทีละด่าน (MELEE/RANGED) stage1 10/14 → stage8 6/9

**Unit limit** ต่อสาย เท่ากันทุกด่าน: Swordsman 5, Archer 5, Mage 3, Support 2 (`MAX_COUNT` ในแต่ละคลาส)

**อัปเกรด** ★1→★5 แล้วเลือกสาย 1 ครั้ง ฟรี (`UnitPath`):
| สาย | ผล |
|---|---|
| POWER | damage ×1.5 |
| SPEED | cooldown ×0.6 (ตีถี่ขึ้น) |
| RANGE | range ×1.3 |

---

## 🟢 ไฟล์ใหม่ / ไฟล์ของ taming (ไม่ชนกับ Max)
- ใหม่: `data/ZoneType.java`, `data/ZoneData.java`, `entity/UnitPath.java`
- แก้: `StageData`, `StageLoader`, `GridMap`, `PlaceResult`, `UnitLine`, `Swordsman/Archer/Mage/Support` (`MAX_COUNT`)
- เทสใหม่: `ZoneTypeTest`, `StageZonesTest`, `ZonePlacementTest`, `ZoneDesignTest`, `UnitLimitTest` · แก้ `UnitTest`, `PlayerActionsTest`, `FullStageTest`, `TeamTest`

## วิธี merge ที่แนะนำ
1. Max merge `main` ล่าสุดเข้า branch ตัวเองก่อน แล้วค่อย merge `feature/class-zones`
2. ถ้าชนใน `GameScene.java` — เก็บของทั้งสองฝั่ง (ของเราเป็นการ "เพิ่ม" เกือบทั้งหมด ไม่ได้ลบของเดิม)
3. รัน `.\gradlew.bat test` ต้องผ่านทั้งหมด แล้วเปิดเกมเช็คว่าเห็นโซน/ตัวนับ/ปุ่มเลือกสาย
