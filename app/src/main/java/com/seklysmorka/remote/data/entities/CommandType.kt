package com.seklysmorka.remote.data.entities

enum class CommandType(val defaultTrigger: String, val description: String) {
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
    REBOOT("reboot phone", "Reboot device (requires PIN)"),
    SILENT_ON("go silent", "Set ringer to silent"),
    SILENT_OFF("go loud", "Set ringer to normal"),
    LOCK("lock now", "Lock device immediately"),
    CAMERA_SNAP("take photo", "Take photo with front camera"),
    WIPE("wipe everything DELETE", "Factory reset (requires canWipe + PIN)")
}
