package com.ttplayer.skinengine.parser

class SkinIniParser {
    private val sections = mutableMapOf<String, MutableMap<String, String>>()

    fun parse(content: String) {
        sections.clear()
        var currentSection = \"\"
        
        content.lines().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith(\";\") || line.startsWith(\"#\")) {
                return@forEach
            }
            
            if (line.startsWith(\"[\") && line.endsWith(\"]\")) {
                currentSection = line.substring(1, line.length - 1).trim()
                sections.getOrPut(currentSection) { mutableMapOf() }
            } else {
                val splitIndex = line.indexOf('=')
                if (splitIndex > 0) {
                    val key = line.substring(0, splitIndex).trim()
                    val value = line.substring(splitIndex + 1).trim()
                    if (currentSection.isNotEmpty()) {
                        sections[currentSection]?.put(key, value)
                    }
                }
            }
        }
    }

    fun getValue(section: String, key: String, defaultValue: String = \"\"): String {
        return sections[section]?.get(key) ?: defaultValue
    }

    fun getInt(section: String, key: String, defaultValue: Int = 0): Int {
        return sections[section]?.get(key)?.toIntOrNull() ?: defaultValue
    }
    
    fun getSections(): Map<String, Map<String, String>> = sections
}
