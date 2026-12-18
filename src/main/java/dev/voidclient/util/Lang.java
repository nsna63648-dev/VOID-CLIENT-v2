package dev.voidclient.util;

import dev.voidclient.core.ModuleManager;

import java.util.HashMap;
import java.util.Map;

/**
 * English / Thai display texts. Internal names (module names, setting names, config keys) stay English so
 * saved configs keep working; only what is drawn on screen is translated through {@link #t(String)}.
 */
public final class Lang {
    private Lang() {}

    private static final Map<String, String> TH = new HashMap<>();

    private static void p(String en, String th) { TH.put(en, th); }

    static {
        // categories
        p("Combat", "ต่อสู้");
        p("Client", "ระบบ");

        // modules
        p("Auto Totem", "ออโต้โทเท็ม");
        p("Anchor Training", "ฝึกแองเคอร์");
        p("Auto Crystal", "ออโต้คริสตัล");
        p("Aim Bot", "ช่วยเล็ง");
        p("Mace Kill", "เมซกระแทก");
        p("Auto Mace", "ออโต้เมซ");
        p("Trigger Bot", "ตีตามเป้า");
        p("Interface", "หน้าตาเมนู");
        p("HUD", "รายการบนจอ");
        p("Sounds", "เสียง");

        // module descriptions
        p("Moves a totem into the off-hand when it is empty and health <= Health.",
                "ย้ายโทเท็มไปมือรองเมื่อมือรองว่างและเลือดต่ำกว่าที่ตั้งไว้");
        p("Measures your anchor charge -> detonate speed (practice stats).",
                "วัดความเร็วชาร์จแองเคอร์จนถึงระเบิด (สถิติฝึกซ้อม)");
        p("Training mode: places/breaks crystals at the block/crystal you aim at.",
                "โหมดฝึก: วาง/ทุบคริสตัลตรงบล็อกหรือคริสตัลที่เล็งอยู่");
        p("Aim trainer: smooth camera assist toward practice mobs (singleplayer).",
                "ฝึกเล็ง: หมุนกล้องเข้าหาม็อบฝึกซ้อมอย่างนุ่มนวล (ซิงเกิลเพลเยอร์)");
        p("Mace practice: smash attack on the mob you aim at while falling.",
                "ฝึกเมซ: โจมตีกระแทกม็อบที่เล็งอยู่ตอนกำลังตก");
        p("Mace practice: equips the hotbar mace when you fall onto a mob.",
                "ฝึกเมซ: สลับไปถือเมซในแถบไอเทมเมื่อตกลงใส่ม็อบ");
        p("Target training: auto-attacks the mob under your crosshair, tracks reaction time.",
                "ฝึกเป้า: ตีม็อบใต้เป้าเล็งอัตโนมัติ พร้อมจับเวลาปฏิกิริยา");
        p("VOID GUI settings. Keybind opens/closes the GUI.",
                "ตั้งค่าหน้าตาเมนู VOID ปุ่มลัดใช้เปิด/ปิดเมนู");
        p("Shows enabled modules on screen. Drag it while the GUI is open.",
                "แสดงระบบที่เปิดอยู่บนหน้าจอ ลากย้ายได้ตอนเปิดเมนู");
        p("Click, toggle and menu sounds. Pick a style and volume.",
                "เสียงคลิก เสียงเปิด/ปิด และเสียงในเมนู เลือกสไตล์และระดับเสียงได้");

        // settings
        p("Health", "เลือด");
        p("Delay (ticks)", "หน่วงเวลา (tick)");
        p("Range", "ระยะ");
        p("FOV", "มุมมอง");
        p("Smoothing", "ความนุ่มนวล");
        p("Aim Point", "จุดเล็ง");
        p("Hostile Mobs", "ม็อบดุร้าย");
        p("Passive Mobs", "ม็อบใจดี");
        p("Visible Only", "เฉพาะที่มองเห็น");
        p("Only While Attacking", "เฉพาะตอนโจมตี");
        p("Goal (ms)", "เป้าหมาย (ms)");
        p("Show Charge", "แสดงการชาร์จ");
        p("Reset Stats", "รีเซ็ตสถิติ");
        p("Mode", "โหมด");
        p("Place Delay (ticks)", "หน่วงตอนวาง (tick)");
        p("Break Delay (ticks)", "หน่วงตอนทุบ (tick)");
        p("Min Fall (blocks)", "ตกขั้นต่ำ (บล็อก)");
        p("Search Radius", "รัศมีค้นหา");
        p("Swap Back", "สลับกลับ");
        p("Min Cooldown", "คูลดาวน์ขั้นต่ำ");
        p("Require Mace", "ต้องถือเมซ");
        p("Language", "ภาษา");
        p("Theme", "ธีมสี");
        p("Accent", "สีกำหนดเอง");
        p("Background", "พื้นหลัง");
        p("Font", "ฟอนต์");
        p("Font Y Offset", "ปรับฟอนต์ขึ้น/ลง");
        p("Icons", "ไอคอน");
        p("Glow", "แสงเรือง");
        p("Animation Speed", "ความเร็วอนิเมชัน");
        p("Dim Background", "ทำฉากหลังมืด");
        p("Show Info", "แสดงข้อมูล");
        p("Show Keybind", "แสดงปุ่มลัด");
        p("Sort", "เรียงลำดับ");
        p("Style", "สไตล์เสียง");
        p("Volume", "ความดัง");
        p("Click Sound", "เสียงคลิก");
        p("Toggle Sound", "เสียงเปิด/ปิด");
        p("Hover Sound", "เสียงชี้เมาส์");
        p("Open/Close Sound", "เสียงเปิด/ปิดเมนู");
        p("Play On Keybind", "เล่นเสียงตอนกดปุ่มลัด");

        // mode values
        p("Both", "ทั้งคู่");
        p("Place", "วาง");
        p("Break", "ทุบ");
        p("Body", "ลำตัว");
        p("Eyes", "ตา");
        p("Length", "ตามความยาว");
        p("Alphabetical", "ตามตัวอักษร");
        p("Purple", "ม่วง");
        p("Blue", "น้ำเงิน");
        p("Cyan", "ฟ้า");
        p("Green", "เขียว");
        p("Lime", "เขียวมะนาว");
        p("Yellow", "เหลือง");
        p("Orange", "ส้ม");
        p("Red", "แดง");
        p("Pink", "ชมพู");
        p("Rainbow", "สายรุ้ง");
        p("Custom", "กำหนดเอง");
        p("Dark", "มืด");
        p("Tinted", "อมสี");
        p("Midnight", "เที่ยงคืน");
        p("Graphite", "เทาเข้ม");
        p("Minecraft", "มายคราฟต์");

        // ui strings
        p("ON", "เปิด");
        p("OFF", "ปิด");
        p("CLOSE", "ปิดเมนู");
        p("on", "เปิด");
        p("Keybind", "ปุ่มลัด");
        p("None", "ไม่มี");
        p("press a key...", "กดปุ่มที่ต้องการ...");
        p("Search modules...", "ค้นหาระบบ...");
        p("Reset to default", "คืนค่าเริ่มต้น");
        p("Singleplayer only", "เฉพาะซิงเกิลเพลเยอร์");
        p("inactive (singleplayer only)", "ไม่ทำงาน (เฉพาะซิงเกิลเพลเยอร์)");
        p("Sounds on", "เปิดเสียงแล้ว");
        p("Sounds off", "ปิดเสียงแล้ว");
        p("Theme: ", "ธีม: ");
        p("Language: ", "ภาษา: ");
        p("HINT", "คลิกซ้าย: เปิด/ปิด   คลิกขวา: ตั้งค่า   ลูกกลิ้งเมาส์: เลื่อน   ลากหัวข้อ/HUD: ย้าย   Esc / Right Shift: ปิด");
    }

    public static boolean thai() {
        return ModuleManager.INTERFACE != null && ModuleManager.INTERFACE.language.is("ไทย");
    }

    /** Display text for a key. Falls back to the English text if there is no translation. */
    public static String t(String en) {
        if (!thai()) return en;
        String v = TH.get(en);
        return v != null ? v : en;
    }

    /** Thai text if available (used by search so people can find modules in both languages). */
    public static String th(String en) {
        String v = TH.get(en);
        return v != null ? v : en;
    }
}
