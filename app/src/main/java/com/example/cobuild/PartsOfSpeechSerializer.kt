package com.example.cobuild

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonPrimitive

/** Accepts either "noun" or ["noun","verb"] in source JSON. */
object PartsOfSpeechSerializer : KSerializer<PartsOfSpeech> {
    private val listSer = ListSerializer(String.serializer())
    override val descriptor: SerialDescriptor = listSer.descriptor

    override fun deserialize(decoder: Decoder): PartsOfSpeech {
        val input = decoder as? JsonDecoder ?: error("PartsOfSpeechSerializer requires Json")
        val element = input.decodeJsonElement()
        return when (element) {
            is JsonPrimitive -> PartsOfSpeech(listOf(element.content))
            is JsonArray -> PartsOfSpeech(element.mapNotNull { (it as? JsonPrimitive)?.content })
            else -> PartsOfSpeech(emptyList())
        }
    }

    override fun serialize(encoder: Encoder, value: PartsOfSpeech) {
        val output = encoder as? JsonEncoder ?: error("PartsOfSpeechSerializer requires Json")
        output.encodeJsonElement(JsonArray(value.values.map { JsonPrimitive(it) }))
    }
}

/** Same dual-shape handling as above for fields like `xref` that may be string OR list. */
object FlexStringListSerializer : KSerializer<FlexStringList> {
    private val listSer = ListSerializer(String.serializer())
    override val descriptor: SerialDescriptor = listSer.descriptor

    override fun deserialize(decoder: Decoder): FlexStringList {
        val input = decoder as? JsonDecoder ?: error("FlexStringListSerializer requires Json")
        val element = input.decodeJsonElement()
        return when (element) {
            is JsonPrimitive -> FlexStringList(listOf(element.content))
            is JsonArray -> FlexStringList(element.mapNotNull { (it as? JsonPrimitive)?.content })
            else -> FlexStringList(emptyList())
        }
    }

    override fun serialize(encoder: Encoder, value: FlexStringList) {
        val output = encoder as? JsonEncoder ?: error("FlexStringListSerializer requires Json")
        output.encodeJsonElement(JsonArray(value.values.map { JsonPrimitive(it) }))
    }
}
