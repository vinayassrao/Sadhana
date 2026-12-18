package com.vinay.routine.weekly_routine_widget

import java.util.Locale

enum class SymbolCategory
{
    SACRED,
    FITNESS,
    STUDY,
    TECH,
    MIND,
    FOOD,
    HOME,
    CREATIVE,
    NATURE,
    LIFE,
}

data class RoutineSymbol(
    val key: String,
    val label: String,
    val category: SymbolCategory,
    val keywords: List<String>,
    val paths: List<String>,
)

object SymbolCatalog
{
    private val categoryKeys = linkedMapOf(
        SymbolCategory.SACRED to listOf(
            "lotus", "diya", "tulsi", "temple", "om_ring", "bell", "mala",
            "sun_dawn", "dusk_horizon", "incense", "kalasha", "shankha",
            "chakra", "tilak", "crescent", "lamp_stand", "prayer_hands",
            "star_mandala", "flame", "sacred_leaf", "mantra_scroll", "altar",
            "trident", "flower_offering", "peace_halo",
        ),
        SymbolCategory.FITNESS to listOf(
            "runner", "dumbbell", "yoga", "cycling", "swim", "stretch", "walk",
            "jump_rope", "kettlebell", "hiking", "heart_pulse", "stopwatch",
            "trophy", "medal", "stair_climb", "pushup", "plank", "boxing",
            "badminton", "cricket", "tennis", "football", "core_ring",
            "posture", "recovery",
        ),
        SymbolCategory.STUDY to listOf(
            "book", "open_book", "graduation", "notebook", "pen", "highlighter",
            "flashcards", "bookmark", "library", "microscope", "atom", "globe",
            "formula", "compass_draft", "lecture", "language", "dictionary",
            "exam_sheet", "certificate", "lightbulb", "brain", "telescope",
            "history_pillar", "quiz", "audio_course",
        ),
        SymbolCategory.TECH to listOf(
            "terminal", "code_brackets", "laptop", "bug", "git_branch",
            "database", "server", "cloud", "cpu", "keyboard", "mobile",
            "browser", "api_nodes", "shield_sec", "lock_key", "robot_ai",
            "chart_bar", "network", "rocket", "wrench", "gear", "command",
            "binary", "wifi", "deploy",
        ),
        SymbolCategory.MIND to listOf(
            "journal", "meditation", "breath", "sleep_moon", "alarm_clock",
            "sandglass", "focus_target", "eye_calm", "feather", "gratitude_heart",
            "smile", "silence", "digital_detox", "sunrise_wake", "calendar_check",
            "checklist", "spark", "balance_scale", "compass", "anchor", "mirror",
            "wave_calm", "cloud_clear", "battery_full", "streak_flame",
        ),
        SymbolCategory.FOOD to listOf(
            "water_drop", "bottle", "tea_cup", "coffee", "fruit_apple",
            "leaf_salad", "bowl_meal", "spoon_fork", "fasting_tulsi", "citrus",
            "grain", "honey_jar", "mortar", "cooking_pot", "no_sugar", "vitamin",
            "glass_milk", "seed", "berry", "herbal_infusion", "bento", "soup",
            "spice", "plate_clean", "hydrate",
        ),
        SymbolCategory.HOME to listOf(
            "house", "broom", "laundry", "bed_make", "dish_clean", "plant_water",
            "grocery_bag", "key_home", "trash_tidy", "repair_tool", "desk_clean",
            "lamp_desk", "box_organize", "mail", "phone_call", "family", "pet_paw",
            "car", "bike_commute", "umbrella", "medicine_cross", "toothbrush",
            "shower", "skincare", "clothes",
        ),
        SymbolCategory.CREATIVE to listOf(
            "music_note", "guitar", "flute", "tabla_drum", "microphone",
            "headphones", "paint_palette", "brush", "camera", "film",
            "theatre_mask", "quill", "origami", "scissors_craft", "needle",
            "pottery", "piano_keys", "podcast", "vinyl", "sketchbook",
            "color_wheel", "poem_page", "calligraphy", "star_stage", "lantern",
        ),
        SymbolCategory.NATURE to listOf(
            "tree", "mountain", "river", "ocean_wave", "rain_drop", "wind",
            "sun_full", "moon_crescent", "stars", "flower", "leaf_single", "pine",
            "cactus", "bird", "butterfly", "lotus_pond", "sunrise_hills", "rainbow",
            "campfire", "tent", "trail_sign", "map_pin", "airplane", "train",
            "suitcase",
        ),
        SymbolCategory.LIFE to listOf(
            "wallet", "piggy_bank", "coin", "chart_up", "receipt", "briefcase",
            "handshake", "email", "chat_bubble", "calendar_event", "gift", "ribbon",
            "crown", "diamond", "flag", "megaphone", "people_group",
            "volunteer_heart", "document", "signature", "savings_jar", "invoice",
            "bank_pillar", "goal_flag", "check_shield",
        ),
    )

    private val categoryFrames = mapOf(
        SymbolCategory.SACRED to
            "M12,3 C17,3 21,7 21,12 C21,17 17,21 12,21 C7,21 3,17 3,12 C3,7 7,3 12,3 Z",
        SymbolCategory.FITNESS to
            "M12,20 C9,17 4,13 4,9 C4,5 9,4 12,8 C15,4 20,5 20,9 C20,13 15,17 12,20 Z",
        SymbolCategory.STUDY to
            "M4,5 Q8,3 12,6 Q16,3 20,5 V19 Q16,17 12,20 Q8,17 4,19 Z",
        SymbolCategory.TECH to
            "M4,5 H20 V17 H4 Z M9,20 H15 M12,17 V20",
        SymbolCategory.MIND to
            "M6,12 C6,7 9,4 12,4 C15,4 18,7 18,12 C18,16 15,19 12,20 C9,19 6,16 6,12 Z",
        SymbolCategory.FOOD to
            "M4,12 Q5,20 12,20 Q19,20 20,12 Z M7,8 Q12,5 17,8",
        SymbolCategory.HOME to
            "M3,11 L12,4 L21,11 M6,10 V20 H18 V10",
        SymbolCategory.CREATIVE to
            "M5,18 L7,7 L17,4 L20,14 L12,20 Z M8,14 L16,7",
        SymbolCategory.NATURE to
            "M3,19 L9,9 L13,14 L17,6 L21,19 Z",
        SymbolCategory.LIFE to
            "M5,21 V3 M6,4 H19 L16,9 L19,14 H6",
    )

    private val motifPaths = listOf(
        "M12,7 V17",
        "M8,8 L16,16 M16,8 L8,16",
        "M7,12 H17",
        "M8,15 L12,8 L16,15",
        "M8,9 Q12,6 16,9 Q12,12 8,9 Z",
        "M7,10 C9,7 15,7 17,10",
        "M7,14 C9,17 15,17 17,14",
        "M8,8 L12,12 L16,8 M12,12 V17",
        "M8,16 L12,12 L16,16 M12,12 V7",
        "M9,7 C15,7 17,9 17,12 C17,15 15,17 9,17 C7,17 7,7 9,7 Z",
        "M8,8 V16 M16,8 V16 M8,12 H16",
        "M9,7 H15 V17 H9 Z",
        "M12,7 L17,12 L12,17 L7,12 Z",
        "M8,8 Q12,12 16,8 M8,16 Q12,12 16,16",
        "M7,9 L11,13 L14,9 L17,13",
        "M7,12 Q9,8 12,12 Q15,16 17,12",
        "M8,12 H16 M13,9 L16,12 L13,15",
        "M16,12 H8 M11,9 L8,12 L11,15",
        "M8,9 L11,12 L8,15 M12,9 L15,12 L12,15",
        "M8,8 L16,16 M16,8 L8,16 M12,7 V17",
        "M8,16 V8 M12,16 V10 M16,16 V6",
        "M7,9 H17 M7,12 H15 M7,15 H17",
        "M12,7 L13.5,10.5 L17,12 L13.5,13.5 L12,17 L10.5,13.5 L7,12 L10.5,10.5 Z",
        "M8,8 L16,8 L16,16 L8,16 Z M10,10 L14,14",
        "M8,12 C8,9 10,7 12,7 C14,7 16,9 16,12 C16,15 14,17 12,17 C10,17 8,15 8,12 Z",
    )

    private val extraKeywords = mapOf(
        "lotus" to listOf("padma", "flower", "devotion"),
        "diya" to listOf("lamp", "light", "prayer"),
        "tulsi" to listOf("basil", "plant", "devotion"),
        "temple" to listOf("shrine", "worship"),
        "runner" to listOf("run", "jog", "cardio"),
        "dumbbell" to listOf("weights", "strength", "lift"),
        "yoga" to listOf("asana", "stretch", "mobility"),
        "book" to listOf("reading", "learning", "study"),
        "terminal" to listOf("coding", "programming", "developer"),
        "water_drop" to listOf("water", "drink", "hydration"),
        "house" to listOf("home", "chores"),
        "music_note" to listOf("music", "sound"),
        "mountain" to listOf("hiking", "outdoors"),
        "wallet" to listOf("money", "finance"),
    )

    val all: List<RoutineSymbol> = SymbolCategory.values().flatMap(
        {
            category ->
            val keys = categoryKeys.getValue(category)
            keys.mapIndexed(
                {
                    index, key ->
                    val labelWords = ArrayList<String>()
                    for (word in key.split('_'))
                    {
                        labelWords.add(
                            word.replaceFirstChar(
                                {
                                    character -> character.titlecase(Locale.ROOT)
                                },
                            ),
                        )
                    }
                    val label = labelWords.joinToString(" ")
                    val keywords = LinkedHashSet<String>()
                    keywords.add(key.replace('_', ' '))
                    keywords.addAll(key.split('_'))
                    keywords.add(category.name.lowercase(Locale.ROOT))
                    keywords.addAll(extraKeywords[key].orEmpty())
                    RoutineSymbol(
                        key = key,
                        label = label,
                        category = category,
                        keywords = keywords.toList(),
                        paths = listOf(categoryFrames.getValue(category), motifPaths[index]),
                    )
                },
            )
        },
    )

    private val symbolsByKey: Map<String, RoutineSymbol> = createKeyMap()

    private fun createKeyMap(): Map<String, RoutineSymbol>
    {
        val result = HashMap<String, RoutineSymbol>()
        for (symbol in all)
        {
            result[symbol.key] = symbol
        }
        return result
    }

    fun byKey(key: String): RoutineSymbol?
    {
        return symbolsByKey[key.lowercase(Locale.ROOT)]
    }

    fun byCategory(category: SymbolCategory): List<RoutineSymbol>
    {
        val result = ArrayList<RoutineSymbol>()
        for (symbol in all)
        {
            if (symbol.category == category)
            {
                result.add(symbol)
            }
        }
        return result
    }

    fun search(query: String, category: SymbolCategory? = null): List<RoutineSymbol>
    {
        val tokens = query.trim().lowercase(Locale.ROOT).split(Regex("\\s+"))
            .filter(String::isNotEmpty)
        val result = ArrayList<RoutineSymbol>()
        for (symbol in all)
        {
            val matchesCategory = category == null || symbol.category == category
            val searchable = (
                listOf(symbol.key, symbol.label, symbol.category.name) + symbol.keywords
                ).joinToString(" ").lowercase(Locale.ROOT)
            if (matchesCategory && tokens.all(searchable::contains))
            {
                result.add(symbol)
            }
        }
        return result
    }
}
