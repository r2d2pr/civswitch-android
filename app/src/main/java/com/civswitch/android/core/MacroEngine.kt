package com.civswitch.android.core

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader

object MacroEngine {

    // USB HID usage keycodes
    const val HID_KEY_A = 0x04
    const val HID_KEY_Z = 0x1D
    const val HID_KEY_1 = 0x1E
    const val HID_KEY_0 = 0x27
    const val HID_KEY_ENTER = 0x28
    const val HID_KEY_ESCAPE = 0x29
    const val HID_KEY_BACKSPACE = 0x2A
    const val HID_KEY_TAB = 0x2B
    const val HID_KEY_SPACE = 0x2C
    const val HID_KEY_MINUS = 0x2D
    const val HID_KEY_EQUAL = 0x2E
    const val HID_KEY_BRACKET_LEFT = 0x2F
    const val HID_KEY_BRACKET_RIGHT = 0x30
    const val HID_KEY_BACKSLASH = 0x31
    const val HID_KEY_SEMICOLON = 0x33
    const val HID_KEY_APOSTROPHE = 0x34
    const val HID_KEY_GRAVE = 0x35
    const val HID_KEY_COMMA = 0x36
    const val HID_KEY_PERIOD = 0x37
    const val HID_KEY_SLASH = 0x38

    const val MOD_NONE = 0x00.toByte()
    const val MOD_LSHIFT = 0x02.toByte()

    // Switch Gamepad constants
    const val SWITCH_USB_MASK_A = 1 shl 2
    const val SWITCH_USB_HAT_NOTHING = 0x08.toByte()
    const val SWITCH_USB_JOYSTICK_MID = 0x80.toByte()

    // Verified hardware timing constants (ms)
    const val KEY_HOLD_MS = 32L
    const val KEY_GAP_MS = 32L
    const val ENTER_HOLD_MS = 32L
    const val ENTER_GAP_MS = 200L
    const val PRE_A_WAIT_MS = 750L
    const val POST_A_WAIT_MS = 550L
    const val A_PRESS_MS = 50L
    const val PREAMBLE_A_COUNT = 5
    const val PREAMBLE_GAP_MS = 550L
    const val ESC_TO_A_WAIT_MS = 750L

    data class KeyMapping(val shift: Boolean, val keycode: Int)

    val ASCII_MAP: Map<Char, KeyMapping> = buildMap {
        put(' ', KeyMapping(false, HID_KEY_SPACE))
        put('\t', KeyMapping(false, HID_KEY_TAB))

        for (i in 0 until 26) {
            val lower = 'a' + i
            val upper = 'A' + i
            val code = HID_KEY_A + i
            put(lower, KeyMapping(false, code))
            put(upper, KeyMapping(true, code))
        }

        for (i in 0 until 9) {
            put('1' + i, KeyMapping(false, HID_KEY_1 + i))
        }
        put('0', KeyMapping(false, HID_KEY_0))

        put('!', KeyMapping(true, HID_KEY_1))
        put('@', KeyMapping(true, HID_KEY_1 + 1))
        put('#', KeyMapping(true, HID_KEY_1 + 2))
        put('$', KeyMapping(true, HID_KEY_1 + 3))
        put('%', KeyMapping(true, HID_KEY_1 + 4))
        put('^', KeyMapping(true, HID_KEY_1 + 5))
        put('&', KeyMapping(true, HID_KEY_1 + 6))
        put('*', KeyMapping(true, HID_KEY_1 + 7))
        put('(', KeyMapping(true, HID_KEY_1 + 8))
        put(')', KeyMapping(true, HID_KEY_0))

        put('-', KeyMapping(false, HID_KEY_MINUS))
        put('_', KeyMapping(true, HID_KEY_MINUS))
        put('=', KeyMapping(false, HID_KEY_EQUAL))
        put('+', KeyMapping(true, HID_KEY_EQUAL))
        put('[', KeyMapping(false, HID_KEY_BRACKET_LEFT))
        put('{', KeyMapping(true, HID_KEY_BRACKET_LEFT))
        put(']', KeyMapping(false, HID_KEY_BRACKET_RIGHT))
        put('}', KeyMapping(true, HID_KEY_BRACKET_RIGHT))
        put('\\', KeyMapping(false, HID_KEY_BACKSLASH))
        put('|', KeyMapping(true, HID_KEY_BACKSLASH))
        put(';', KeyMapping(false, HID_KEY_SEMICOLON))
        put(':', KeyMapping(true, HID_KEY_SEMICOLON))
        put('\'', KeyMapping(false, HID_KEY_APOSTROPHE))
        put('"', KeyMapping(true, HID_KEY_APOSTROPHE))
        put('`', KeyMapping(false, HID_KEY_GRAVE))
        put('~', KeyMapping(true, HID_KEY_GRAVE))
        put(',', KeyMapping(false, HID_KEY_COMMA))
        put('<', KeyMapping(true, HID_KEY_COMMA))
        put('.', KeyMapping(false, HID_KEY_PERIOD))
        put('>', KeyMapping(true, HID_KEY_PERIOD))
        put('/', KeyMapping(false, HID_KEY_SLASH))
        put('?', KeyMapping(true, HID_KEY_SLASH))
    }

    /**
     * Build 8-byte boot-protocol keyboard HID report.
     */
    fun createKeyboardReport(modifier: Byte = MOD_NONE, key: Int = 0): ByteArray {
        return byteArrayOf(
            modifier,
            0x00,
            key.toByte(),
            0x00, 0x00, 0x00, 0x00, 0x00
        )
    }

    /**
     * Build 8-byte Switch USB Gamepad report.
     */
    fun createGamepadReport(
        buttons: Int = 0,
        hat: Byte = SWITCH_USB_HAT_NOTHING,
        lx: Byte = SWITCH_USB_JOYSTICK_MID,
        ly: Byte = SWITCH_USB_JOYSTICK_MID,
        rx: Byte = SWITCH_USB_JOYSTICK_MID,
        ry: Byte = SWITCH_USB_JOYSTICK_MID
    ): ByteArray {
        return byteArrayOf(
            (buttons and 0xFF).toByte(),
            ((buttons shr 8) and 0xFF).toByte(),
            hat,
            lx, ly, rx, ry,
            0x00
        )
    }

    /**
     * Read payload lines from assets/payload.txt
     */
    fun loadPayloadFromAssets(context: Context, fileName: String = "payload.txt"): List<String> {
        val lines = mutableListOf<String>()
        context.assets.open(fileName).use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).useLines { sequence ->
                sequence.forEach { line ->
                    val trimmed = line.trim()
                    if (trimmed.isNotEmpty()) {
                        lines.add(trimmed)
                    }
                }
            }
        }
        return lines
    }

    /**
     * Generate 2 simple test lines for chat verification
     */
    fun getTestPayload(): List<String> {
        return listOf(
            "CIVSWITCH_TEST_LINE_1",
            "CIVSWITCH_READY_2"
        )
    }
}
