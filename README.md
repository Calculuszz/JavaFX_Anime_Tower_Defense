# JavaFX Anime Tower Defense

เกม 2D tower defense แนวอนิเมะ (top-down) เขียนด้วย Java + JavaFX สำหรับวิชา Programming Methodology
ตัวละคร ภาพ เสียง และด่านออกแบบเองทั้งหมด

## รายงานและคู่มือการใช้งาน

**[ดาวน์โหลดรายงานพร้อม JavaDoc สำหรับอ่านออฟไลน์ (ZIP)](docs/Anime-Tower-Defense-Report-and-JavaDoc.zip)**

แตกไฟล์ทั้งชุดแล้วเปิด PDF จากโฟลเดอร์ที่แตกไฟล์ไว้ คู่มืออยู่หน้า 5–10 และลิงก์ JavaDoc อยู่หน้า 11 ถ้าโปรแกรมอ่าน PDF ปิดกั้นลิงก์ในเครื่อง ให้เปิด `JavaDoc/index.html` ในเบราว์เซอร์โดยตรง

- [รายงาน PDF สำหรับอ่านแยก](docs/Anime-Tower-Defense.pdf) — ลิงก์ JavaDoc ต้องใช้โฟลเดอร์ที่อยู่ใน ZIP
- [แผนภาพ UML และผังการทำงาน](docs/uml) — แผนภาพ UML ทั้ง 7 ภาพอยู่ในภาคผนวกหน้า 27–33 ด้วย

## สิ่งที่ต้องมี
- JDK 21 ขึ้นไป (ไม่ต้องติดตั้ง Gradle เพราะใช้ `gradlew` ที่อยู่ใน repo)

## คำสั่งที่ใช้บ่อย
| คำสั่ง | ผลลัพธ์ |
| --- | --- |
| `gradlew run` | เปิดเกมจากโค้ด |
| `gradlew test` | รัน JUnit ทั้งหมด (ไม่เปิดหน้าต่าง) |
| `gradlew build` | คอมไพล์ รันเทสต์ และสร้าง `build/libs/AnimeTowerDefense.jar` |
| `gradlew javadoc` | สร้าง Javadoc ที่ `build/docs/javadoc` |

บน macOS/Linux ใช้ `./gradlew` แทน `gradlew`

## รัน jar
คัดลอก `build/libs/AnimeTowerDefense.jar` ไปไว้ในโฟลเดอร์ไหนก็ได้ แล้วดับเบิลคลิก หรือ

```
java -jar AnimeTowerDefense.jar
```

ภาพ เสียง และสไตล์ทั้งหมดโหลดจากใน jar จึงไม่ต้องคัดลอกไฟล์อื่นตามไป

เช็กเร็ว ๆ ว่า jar ใช้ได้: `java -jar AnimeTowerDefense.jar --smoke-test` จะเปิดหน้าต่าง 3 วินาทีแล้วพิมพ์ `SMOKE OK ...`

jar มี native ของ JavaFX เฉพาะระบบที่ใช้ build ถ้าต้องการ jar ที่รันได้หลายระบบ:

```
gradlew build -PjavafxPlatforms=win,mac,mac-aarch64,linux
```

## โครงสร้างแพ็กเกจ (ฝั่งหน้าจอ, phase 0)
| แพ็กเกจ | หน้าที่ |
| --- | --- |
| `animetd` | `Launcher` (main ของ jar) และ `Main` (JavaFX Application) |
| `animetd.gui` | `SceneManager` สลับหน้าจอในหน้าต่าง 1280×720, `BaseScene` คลาสแม่ของทุกหน้าจอ |
| `animetd.gui.fake` | `FakeGameState` ข้อมูลจำลองสำหรับวาดหน้าจอก่อน logic จริงเสร็จ |
| `animetd.util` | `ResourceLoader` โหลดภาพ/เสียงจากใน jar |
| `animetd.entity`, `animetd.logic` | interface กลาง `Renderable`, `GameStateView` (ห้าม import JavaFX) |

## เครดิต asset
ภาพและเสียงใน `src/main/resources/assets` ตอนนี้สร้างเองทั้งหมดด้วย `tools/make_placeholder_assets.py`
