package com.seklysmorka.remote.data.entities

enum class CommandType(
    val defaultTrigger: String,
    val description: String,
    val requiresPin: Boolean = false,
    val argumentHint: String? = null
) {
    HELP("help", "List available SMS commands and usage"),
    LOCATE("where is pizza", "Get GPS location and reply with Google Maps link"),
    RING("ring loud", "Play alarm at max volume for 60 seconds"),
    RING_STOP("stop ringing", "Stop the alarm"),
    STATUS("phone status", "Reply with battery, WiFi, GPS, signal info"),
    WIFI_ON("wifi on", "Enable WiFi"),
    WIFI_OFF("wifi off", "Disable WiFi"),
    MOBILE_DATA_ON("data on", "Enable mobile data"),
    MOBILE_DATA_OFF("data off", "Disable mobile data"),
    GPS_ON("gps on", "Enable location services"),
    GPS_OFF("gps off", "Disable location services"),
    REBOOT("reboot phone", "Reboot device (requires PIN)", requiresPin = true),
    SILENT_ON("go silent", "Set ringer to silent"),
    SILENT_OFF("go loud", "Set ringer to normal"),
    LOCK("lock now", "Lock device immediately"),
    CAMERA_SNAP("take photo", "Take photo with front camera"),
    SUPER_FLASHLIGHT("kur yra telefonas", "Toggle super flashlight every second for 60 seconds"),
    CAMPLIGHT_HOLD("kur yra telefonas2", "Turn super flashlight on for 5 minutes"),
    ADD_CONTACT("add contact", "Authorize a new SMS contact (requires PIN)", requiresPin = true, argumentHint = "<phone> <name>"),
    REMOVE_CONTACT("remove contact", "Remove an authorized SMS contact (requires PIN)", requiresPin = true, argumentHint = "<phone>"),
    LIST_CONTACTS("list contacts", "List authorized SMS contacts (requires PIN)", requiresPin = true),
    ALLOW_WIPE("allow wipe", "Allow a contact to run wipe command (requires PIN)", requiresPin = true, argumentHint = "<phone>"),
    DENY_WIPE("deny wipe", "Disable a contact's wipe permission (requires PIN)", requiresPin = true, argumentHint = "<phone>"),
    TRACKING_ON("tracking on", "Start daily route recording (requires PIN)", requiresPin = true),
    TRACKING_OFF("tracking off", "Stop daily route recording (requires PIN)", requiresPin = true),
    TODAY_ROUTE("today route", "Reply with today route summary (requires PIN)", requiresPin = true),
    WIPE("wipe everything DELETE", "Factory reset (requires canWipe + PIN)", requiresPin = true)
}
