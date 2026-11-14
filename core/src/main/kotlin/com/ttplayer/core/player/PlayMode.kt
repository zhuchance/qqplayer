package com.ttplayer.core.player

/**
 * 播放模式。顺序播放、列表循环、单曲循环、随机播放。
 *
 * 界面只需要调用 [next] 循环切换，具体映射由 [PlaybackManager] 负责。
 */
enum class PlayMode(val label: String) {
    SEQUENCE("顺序播放"),
    LOOP_ALL("列表循环"),
    LOOP_ONE("单曲循环"),
    SHUFFLE("随机播放");

    fun next(): PlayMode {
        val all = values()
        return all[(ordinal + 1) % all.size]
    }
}
