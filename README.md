# VOID Client (Fabric 1.21.11 / Java 21)

Client-only mod: ClickGUI สีดำ/เทา/ม่วง + โมดูลฝึกซ้อม PvP สำหรับ **Singleplayer เท่านั้น**

## ความปลอดภัย (Singleplayer only)
โมดูล Combat ทั้ง 7 ตัวทำงานเฉพาะโลก Singleplayer (`isInSingleplayer()`)
บน Multiplayer / โลกที่เปิด LAN โมดูลจะ **ไม่ทำงานและไม่ส่งแพ็กเก็ตใดๆ** (HUD แสดง `inactive (singleplayer only)`)
Aim Bot / Trigger Bot / Mace Kill ไม่เลือกผู้เล่นเป็นเป้าหมาย (เฉพาะม็อบ)

## Build
ต้องมี JDK 21 และอินเทอร์เน็ต (ดาวน์โหลด Minecraft + Yarn + Fabric API)

1. ขอ Gradle wrapper: คัดลอก `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`
   จาก Fabric example mod (https://github.com/FabricMC/fabric-example-mod)
   หรือถ้าลง Gradle 9.2+ ไว้แล้วให้รัน `gradle wrapper`
2. `./gradlew build`
3. ไฟล์ได้ที่ `build/libs/void-client-1.1.0.jar` (ใช้ตัวที่ไม่มี `-sources`)

ถ้า Gradle บอกว่าไม่พบเวอร์ชันใน `gradle.properties` ให้เปิด https://fabricmc.net/develop
เลือก 1.21.11 แล้วคัดลอก `yarn_mappings`, `loader_version`, `fabric_api_version` มาแทน

## ติดตั้ง
1. ติดตั้ง Fabric Loader (0.18.1+) สำหรับ Minecraft 1.21.11 และ Fabric API
2. วาง `void-client-1.1.0.jar` ใน `.minecraft/mods`
3. เข้าโลก Singleplayer

## ใช้งาน
- **Right Shift** เปิด/ปิด GUI (เปลี่ยนได้: Client > Interface > Keybind)
- คลิกซ้ายที่ Module = เปิด/ปิด, คลิกขวา = เปิดหน้า Settings
- ลากหัวหน้าต่าง Category เพื่อย้าย, ลากรายการ HUD เพื่อย้าย (ตำแหน่งถูกบันทึก)
- ช่อง Search ด้านบนค้นหา Module
- ตั้ง Keybind: คลิกซ้ายแถว `Keybind` ใน Settings แล้วกดปุ่ม (Backspace/Delete หรือคลิกขวา = ล้างปุ่ม)
- ปรับสี Accent: Client > Interface > Accent (แถบ Hue)
- Config: `.minecraft/config/void-client.json`

## อัปเดต 1.1.0 (หน้าตา / เสียง / ภาษา)
- **เสียง**: Client > Sounds — เลือกสไตล์ได้ 10 แบบ (Soft Chime, Crystal, Bell, Harp, Pling, Xylophone, 8-Bit, Flute, Pop, Classic Click)
  ปรับความดัง เปิด/ปิดเสียงคลิก เสียงเปิด/ปิดระบบ เสียงเปิด/ปิดเมนู เสียงชี้เมาส์ (เปลี่ยนสไตล์แล้วจะเล่นตัวอย่างให้ฟัง)
  ใช้ sound event ของ vanilla ทั้งหมด ไม่ต้องมีไฟล์เสียงเพิ่ม
- **ธีมสี**: แถบสีด้านล่างเมนู คลิกเปลี่ยนทันที (ม่วง/น้ำเงิน/ฟ้า/เขียว/เขียวมะนาว/เหลือง/ส้ม/แดง/ชมพู/สายรุ้ง)
  หรือเลือก Custom แล้วลากแถบ Hue ใน Client > Interface > Accent / เปลี่ยนพื้นหลังได้ (Dark, AMOLED, Midnight, Graphite, Tinted)
- **ฟอนต์ไทย/อังกฤษ**: Sarabun (ค่าเริ่มต้น), Prompt, IBM Plex Thai หรือ Minecraft เดิม (Client > Interface > Font)
  ถ้าตัวหนังสือสูง/ต่ำไป ปรับที่ `Font Y Offset`
- **ภาษา**: ปุ่ม EN / ไทย ที่แถบล่าง หรือ Interface > Language (ชื่อระบบ คำอธิบาย และตัวเลือกแปลเป็นไทย)
- **ไอคอน**: ทุกระบบและทุกหมวดมีไอคอน pixel-art (เปิด/ปิดได้ที่ Interface > Icons)
- **ใช้งานง่ายขึ้น**: สวิตช์เปิด/ปิดมีอนิเมชัน, ลูกศรเปิด Settings, คลิกขวาหัวหน้าต่าง = ย่อ/ขยาย,
  ลูกกลิ้งเมาส์เลื่อนเมนู, คลิกขวาที่แถบตัวเลข = คืนค่าเริ่มต้น, ปุ่ม Reset to default ในแต่ละระบบ,
  ค้นหาได้ทั้งชื่อ/คำอธิบาย/ภาษาไทย, Tooltip แปลภาษา, แสงเรืองรอบหน้าต่าง (ปิดได้ที่ Interface > Glow)
- ฟอนต์ที่แถมมาใช้สัญญาอนุญาต SIL OFL 1.1 (ดู `assets/void_client/font/FONTS-LICENSE.txt`)

## โมดูล
| Module | ทำอะไร |
|---|---|
| Auto Totem | ย้าย Totem จากช่องเก็บของไป Off-hand เมื่อว่างและเลือดต่ำกว่า Health |
| Anchor Training | วัดเวลา charge → detonate ของ Respawn Anchor ที่คุณกดเอง (Last/Best/Avg/Runs) |
| Auto Crystal | วาง Crystal บนหน้าบนของ Obsidian/Bedrock ที่เล็งอยู่ และตี Crystal ที่เล็งอยู่ |
| Aim Bot | หมุนกล้องนุ่มๆ ไปหาม็อบที่ใกล้ที่สุดใน FOV ตอนกดโจมตี + แสดงค่าความคลาดเคลื่อน |
| Mace Kill | ตีม็อบที่เล็งอยู่ตอนตกพร้อม Mace + ประมาณดาเมจ |
| Auto Mace | เลือก Mace จาก Hotbar เมื่อกำลังตกลงบนม็อบ (สลับกลับเมื่อลงพื้น) |
| Trigger Bot | โจมตีม็อบที่ crosshair ชี้เมื่อ cooldown พร้อม + วัดเวลาตอบสนอง |
| Interface / HUD | ตั้งค่า GUI และรายการ Module บนจอ |

## เพิ่ม Module ใหม่
1. สร้างคลาสใน `dev.voidclient.module.<category>` ที่ `extends Module`
2. ลงทะเบียน Setting ด้วย `add(new BooleanSetting(...))` ฯลฯ
3. เพิ่มบรรทัด `add(new YourModule())` ใน `ModuleManager.init()`
GUI, Keybind, Config และ HUD จะรองรับให้อัตโนมัติ

## โครงสร้าง
```
core/     Module, Category, ModuleManager, SingleplayerGuard
setting/  Boolean / Number / Mode / Color / Keybind
config/   ConfigManager (JSON, debounce, atomic write)
input/    KeybindManager
hud/      HudManager (list, panels, toasts)
render/   Gfx, Theme, Panel
gui/      VoidScreen
module/   combat/*, client/*
```
