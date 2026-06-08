package com.example.cobuild

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class SynonymRef(
    val word: String,
    val label: String? = null,
)

@Serializable
data class VariantInfo(
    val word: String? = null,
    val region: String? = null,
    val note: String = "",
)

@Serializable
data class Sense(
    val num: String? = null,
    val parts_of_speech: String? = null,
    val derived_forms: String? = null,
    val definition: String? = null,
    val examples: List<String> = emptyList(),
    val style: String? = null,
    val synonym: String? = null,
    val synonyms: List<SynonymRef> = emptyList(),
    val antonym: String? = null,
    val xref: FlexStringList? = null,
    val variant: VariantInfo? = null,
    val title: String? = null,
    val image_id: Int? = null,
)

@Serializable
data class DictEntry(
    val headword: String,
    val pronunciation: String? = null,
    val frequency: Int? = null,
    val has_sound: Boolean = false,
    val comment: String? = null,
    val reason: String? = null,
    val senses: List<Sense> = emptyList(),
    val record_index: Int = 0,
    @JsonNames("parts_of_speech")
    val partsOfSpeech: PartsOfSpeech? = null,
)

/** Flexible holder — JSON can be a string or list of strings. */
@Serializable(with = PartsOfSpeechSerializer::class)
data class PartsOfSpeech(val values: List<String>)

/** Same idea, generic name. Accepts string | array | null. */
@Serializable(with = FlexStringListSerializer::class)
data class FlexStringList(val values: List<String>)

@Serializable
data class DictionaryData(
    val source: String = "",
    val format: String = "",
    val build_date: String? = null,
    val entry_count: Int = 0,
    val total_senses: Int = 0,
    val total_examples: Int = 0,
    val entries: List<DictEntry> = emptyList(),
)

enum class TabId(
    val label: String,
    val short: String,
    val icon: String,
    val file: String,
    val colorHex: Long,
) {
    DICTIONARY("Dictionary", "Dict",  "📖", "cobuild_dictionary.zip", 0xFF1E3A5F),
    THESAURUS ("Thesaurus",  "Thes",  "🔗", "cobuild_thesaurus.zip",  0xFF6D28D9),
    USAGE     ("Usage",      "Usage", "✍️", "cobuild_usage.zip",      0xFFB45309),
    GRAMMAR   ("Grammar",    "Gram",  "📐", "cobuild_grammar.zip",    0xFF047857),
    WORDBANK  ("Wordbank",   "Bank",  "🏦", "cobuild_wordbank.zip",   0xFFBE185D),
}
