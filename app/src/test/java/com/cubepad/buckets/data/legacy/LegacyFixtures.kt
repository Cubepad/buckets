package com.cubepad.buckets.data.legacy

/**
 * Sample AsyncStorage values in the exact shapes the RN app wrote (see MIGRATION_PLAN.md §4):
 * `JSON.stringify` output of `AppSettings`, `SavedGame[]` (newest first) and `GameCategory[]`.
 */
object LegacyFixtures {

    const val SETTINGS = """{"themeMode":"dark","hapticsEnabled":false,"soundEnabled":true,"vibrationEnabled":true,"autoStartTimerOnScore":false,"showLastScorerSummary":true,"showEditHints":false,"confirmDestructiveActions":true,"showScoreProgress":true,"showHistoryCategoryFilters":false,"teamAName":"Riverside ","teamBName":""}"""

    /** Two current-format games plus one game with only the oldest optional fields. */
    const val HISTORY = """[
      {"id":"1795795200000-a1b2c3d4e5f6a","date":"Nov 27, 2026","duration":"12:34","teamAName":"Riverside","teamBName":"Team B","scoreA":5,"scoreB":3,"categoryId":"summer-league","categoryName":"Summer League",
       "scoreLog":[
         {"id":"1795794500000-9f8e7d6c5b4a3","team":"A","points":2,"timestamp":"2026-11-27T15:48:20.000Z","elapsedSeconds":0},
         {"id":"1795794560000-0a1b2c3d4e5f6","team":"B","points":3,"timestamp":"2026-11-27T15:49:20.000Z","elapsedSeconds":60},
         {"id":"1795794620000-1b2c3d4e5f6a7","team":"A","points":3,"timestamp":"2026-11-27T15:50:20.000Z","elapsedSeconds":120}
       ]},
      {"id":"1795708800000-0f1e2d3c4b5a6","date":"Nov 26, 2026","duration":"00:00","teamAName":"Team A","teamBName":"Team B","scoreA":0,"scoreB":0,"categoryId":"pickup","categoryName":"Pickup Games","scoreLog":[]},
      {"id":"1795622400000-ffffffffffff1","date":"Nov 25, 2026","teamAName":"Old","teamBName":"Format","scoreA":1,"scoreB":2}
    ]"""

    const val CATEGORIES = """[
      {"id":"summer-league","name":"Summer League","description":"Custom category"},
      {"id":"pickup","name":"Pickup Games","description":"Casual play sessions"},
      {"id":"tournament","name":"Tournaments","description":"Competitive matchups"},
      {"id":"duel","name":"1v1 Battles","description":"Head-to-head challenge"},
      {"id":"league","name":"League","description":"Season play"}
    ]"""
}
