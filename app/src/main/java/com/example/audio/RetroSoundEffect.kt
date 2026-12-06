package com.example.audio

enum class RetroSoundEffect(
  val id: Int,
  val displayName: String,
) {
  PIANO_80S(0, "80s PIANO"),
  CHIPTUNE_8BIT(1, "8-BIT NES"),
  FM_BELL_90S(2, "90s FM BELL"),
  ARCADE_80S(3, "80s ARCADE"),
  PIEZO_CASIO(4, "90s PIEZO"),
  MECH_KEY_90S(5, "90s CLICKY"),
  DTMF_PHONE_90S(6, "90s TONE");

  fun next(): RetroSoundEffect {
    val all = entries
    return all[(ordinal + 1) % all.size]
  }

  companion object {
    fun fromIndex(index: Int): RetroSoundEffect {
      val all = entries
      val safeIndex = ((index % all.size) + all.size) % all.size
      return all[safeIndex]
    }
  }
}
