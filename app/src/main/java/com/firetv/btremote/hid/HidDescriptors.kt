package com.firetv.btremote.hid

/**
 * Composite USB HID Report Descriptor for Fire TV:
 * - Report ID 1: Standard Keyboard + D-Pad Navigation (8 bytes)
 * - Report ID 2: Relative Mouse / Touchpad with Scroll Wheel (4 bytes)
 * - Report ID 3: Consumer Control (Home, Back, Volume, Mute, Play/Pause, Power) (2 bytes)
 */
object HidDescriptors {

    const val REPORT_ID_KEYBOARD: Int = 1
    const val REPORT_ID_MOUSE: Int = 2
    const val REPORT_ID_CONSUMER: Int = 3

    // Consumer Control 16-bit Usages (Fire OS compatible)
    const val CONSUMER_POWER: Int = 0x0030
    const val CONSUMER_MENU: Int = 0x0040
    const val CONSUMER_PLAY_PAUSE: Int = 0x00CD
    const val CONSUMER_MUTE: Int = 0x00E2
    const val CONSUMER_VOLUME_UP: Int = 0x00E9
    const val CONSUMER_VOLUME_DOWN: Int = 0x00EA
    const val CONSUMER_HOME: Int = 0x0223
    const val CONSUMER_BACK: Int = 0x0224

    // Keyboard HID Usage Codes
    const val KEY_ENTER: Byte = 0x28
    const val KEY_ESC: Byte = 0x29
    const val KEY_BACKSPACE: Byte = 0x2A
    const val KEY_TAB: Byte = 0x2B
    const val KEY_SPACE: Byte = 0x2C
    const val KEY_RIGHT: Byte = 0x4F
    const val KEY_LEFT: Byte = 0x50
    const val KEY_DOWN: Byte = 0x51
    const val KEY_UP: Byte = 0x52

    const val MOD_LEFT_SHIFT: Byte = 0x02

    val COMPOSITE_DESCRIPTOR: ByteArray = byteArrayOf(
        // ================= KEYBOARD (Report ID 1) =================
        0x05.toByte(), 0x01.toByte(),       // Usage Page (Generic Desktop)
        0x09.toByte(), 0x06.toByte(),       // Usage (Keyboard)
        0xA1.toByte(), 0x01.toByte(),       // Collection (Application)
        0x85.toByte(), 0x01.toByte(),       //   Report ID (1)
        0x05.toByte(), 0x07.toByte(),       //   Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0xE0.toByte(),       //   Usage Minimum (Left Control)
        0x29.toByte(), 0xE7.toByte(),       //   Usage Maximum (Right GUI)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),       //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(),       //   Report Size (1)
        0x95.toByte(), 0x08.toByte(),       //   Report Count (8)
        0x81.toByte(), 0x02.toByte(),       //   Input (Data, Variable, Absolute) - Modifiers
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x75.toByte(), 0x08.toByte(),       //   Report Size (8)
        0x81.toByte(), 0x01.toByte(),       //   Input (Constant) - Reserved
        0x95.toByte(), 0x06.toByte(),       //   Report Count (6)
        0x75.toByte(), 0x08.toByte(),       //   Report Size (8)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x65.toByte(),       //   Logical Maximum (101)
        0x05.toByte(), 0x07.toByte(),       //   Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0x00.toByte(),       //   Usage Minimum (0)
        0x29.toByte(), 0x65.toByte(),       //   Usage Maximum (101)
        0x81.toByte(), 0x00.toByte(),       //   Input (Data, Array) - Keycodes
        0xC0.toByte(),                      // End Collection

        // ================= MOUSE / TOUCHPAD (Report ID 2) =================
        0x05.toByte(), 0x01.toByte(),       // Usage Page (Generic Desktop)
        0x09.toByte(), 0x02.toByte(),       // Usage (Mouse)
        0xA1.toByte(), 0x01.toByte(),       // Collection (Application)
        0x85.toByte(), 0x02.toByte(),       //   Report ID (2)
        0x09.toByte(), 0x01.toByte(),       //   Usage (Pointer)
        0xA1.toByte(), 0x00.toByte(),       //   Collection (Physical)
        0x05.toByte(), 0x09.toByte(),       //     Usage Page (Button)
        0x19.toByte(), 0x01.toByte(),       //     Usage Minimum (Button 1)
        0x29.toByte(), 0x03.toByte(),       //     Usage Maximum (Button 3)
        0x15.toByte(), 0x00.toByte(),       //     Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),       //     Logical Maximum (1)
        0x95.toByte(), 0x03.toByte(),       //     Report Count (3)
        0x75.toByte(), 0x01.toByte(),       //     Report Size (1)
        0x81.toByte(), 0x02.toByte(),       //     Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01.toByte(),       //     Report Count (1)
        0x75.toByte(), 0x05.toByte(),       //     Report Size (5)
        0x81.toByte(), 0x01.toByte(),       //     Input (Constant) - Padding
        0x05.toByte(), 0x01.toByte(),       //     Usage Page (Generic Desktop)
        0x09.toByte(), 0x30.toByte(),       //     Usage (X)
        0x09.toByte(), 0x31.toByte(),       //     Usage (Y)
        0x09.toByte(), 0x38.toByte(),       //     Usage (Wheel)
        0x15.toByte(), 0x81.toByte(),       //     Logical Minimum (-127)
        0x25.toByte(), 0x7F.toByte(),       //     Logical Maximum (127)
        0x75.toByte(), 0x08.toByte(),       //     Report Size (8)
        0x95.toByte(), 0x03.toByte(),       //     Report Count (3)
        0x81.toByte(), 0x06.toByte(),       //     Input (Data, Variable, Relative)
        0xC0.toByte(),                      //   End Collection
        0xC0.toByte(),                      // End Collection

        // ================= CONSUMER CONTROL (Report ID 3) =================
        0x05.toByte(), 0x0C.toByte(),       // Usage Page (Consumer)
        0x09.toByte(), 0x01.toByte(),       // Usage (Consumer Control)
        0xA1.toByte(), 0x01.toByte(),       // Collection (Application)
        0x85.toByte(), 0x03.toByte(),       //   Report ID (3)
        0x19.toByte(), 0x00.toByte(),       //   Usage Minimum (0x00)
        0x2A.toByte(), 0xFF.toByte(), 0x03.toByte(), // Usage Maximum (0x03FF)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x03.toByte(), // Logical Maximum (0x03FF)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x75.toByte(), 0x10.toByte(),       //   Report Size (16)
        0x81.toByte(), 0x00.toByte(),       //   Input (Data, Array)
        0xC0.toByte()                       // End Collection
    )

    /**
     * Maps an ASCII character to (modifier, keycode) for US keyboard layout.
     */
    fun charToHidKey(c: Char): Pair<Byte, Byte>? {
        return when (c) {
            in 'a'..'z' -> Pair(0x00.toByte(), (0x04 + (c - 'a')).toByte())
            in 'A'..'Z' -> Pair(MOD_LEFT_SHIFT, (0x04 + (c - 'A')).toByte())
            in '1'..'9' -> Pair(0x00.toByte(), (0x1E + (c - '1')).toByte())
            '0' -> Pair(0x00.toByte(), 0x27.toByte())
            ' ' -> Pair(0x00.toByte(), KEY_SPACE)
            '\n' -> Pair(0x00.toByte(), KEY_ENTER)
            '\t' -> Pair(0x00.toByte(), KEY_TAB)
            '-' -> Pair(0x00.toByte(), 0x2D.toByte())
            '_' -> Pair(MOD_LEFT_SHIFT, 0x2D.toByte())
            '=' -> Pair(0x00.toByte(), 0x2E.toByte())
            '+' -> Pair(MOD_LEFT_SHIFT, 0x2E.toByte())
            '[' -> Pair(0x00.toByte(), 0x2F.toByte())
            '{' -> Pair(MOD_LEFT_SHIFT, 0x2F.toByte())
            ']' -> Pair(0x00.toByte(), 0x30.toByte())
            '}' -> Pair(MOD_LEFT_SHIFT, 0x30.toByte())
            '\\' -> Pair(0x00.toByte(), 0x31.toByte())
            '|' -> Pair(MOD_LEFT_SHIFT, 0x31.toByte())
            ';' -> Pair(0x00.toByte(), 0x33.toByte())
            ':' -> Pair(MOD_LEFT_SHIFT, 0x33.toByte())
            '\'' -> Pair(0x00.toByte(), 0x34.toByte())
            '"' -> Pair(MOD_LEFT_SHIFT, 0x34.toByte())
            ',' -> Pair(0x00.toByte(), 0x36.toByte())
            '<' -> Pair(MOD_LEFT_SHIFT, 0x36.toByte())
            '.' -> Pair(0x00.toByte(), 0x37.toByte())
            '>' -> Pair(MOD_LEFT_SHIFT, 0x37.toByte())
            '/' -> Pair(0x00.toByte(), 0x38.toByte())
            '?' -> Pair(MOD_LEFT_SHIFT, 0x38.toByte())
            '!' -> Pair(MOD_LEFT_SHIFT, 0x1E.toByte())
            '@' -> Pair(MOD_LEFT_SHIFT, 0x1F.toByte())
            '#' -> Pair(MOD_LEFT_SHIFT, 0x20.toByte())
            '$' -> Pair(MOD_LEFT_SHIFT, 0x21.toByte())
            '%' -> Pair(MOD_LEFT_SHIFT, 0x22.toByte())
            '^' -> Pair(MOD_LEFT_SHIFT, 0x23.toByte())
            '&' -> Pair(MOD_LEFT_SHIFT, 0x24.toByte())
            '*' -> Pair(MOD_LEFT_SHIFT, 0x25.toByte())
            '(' -> Pair(MOD_LEFT_SHIFT, 0x26.toByte())
            ')' -> Pair(MOD_LEFT_SHIFT, 0x27.toByte())
            else -> null
        }
    }
}
