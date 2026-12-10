package com.code7.wordoftheworld.ui.word

import com.code7.wordoftheworld.data.pack.Category
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.EtymologyStage
import com.code7.wordoftheworld.data.pack.Example
import com.code7.wordoftheworld.data.pack.Fact
import com.code7.wordoftheworld.data.pack.Language
import com.code7.wordoftheworld.data.pack.PartOfSpeech
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.data.pack.Review
import com.code7.wordoftheworld.data.pack.ReviewStatus
import com.code7.wordoftheworld.data.pack.Source
import com.code7.wordoftheworld.data.pack.Word

internal val SampleKomorebi: Word =
    Word(
        id = "komorebi-jpn",
        word = "木漏れ日",
        transliteration = "komorebi",
        ipa = "[ko.mo.ɾe.bi]",
        partOfSpeech = PartOfSpeech.NOUN,
        meaning = "Sunlight filtering through the leaves of trees on a summer day",
        literalMeaning = "leaking sunlight",
        example =
            Example(
                text = "木漏れ日の道を歩くのが好きです。",
                translation = "I like walking along the path in the dappled sunlight.",
            ),
        language =
            Language(
                name = "Japanese",
                nativeName = "日本語",
                iso6393 = "jpn",
                familyPath = listOf("Japonic", "Altaic", "Indo-European"),
                script = "Hiragana, Kanji",
                speakersApprox = "about 125 million",
            ),
        regions =
            listOf(
                Region(
                    countryIso2 = "JP",
                    name = "Japan",
                    lat = 36.2,
                    lon = 138.3,
                ),
            ),
        continent = Continent.ASIA,
        category = Category.NATURE,
        etymology =
            listOf(
                EtymologyStage(
                    stage = 1,
                    form = "木 + 漏れ + 日",
                    language = "Japanese",
                    era = "Edo period",
                    note =
                        "A compound of tree (木), leak/leak out (漏れ), " +
                            "and sun/day (日), describing sunlight seeping through foliage.",
                ),
            ),
        culture =
            "Komorebi is one of those Japanese words that has no " +
                "direct English equivalent. It captures a very specific " +
                "quality of light that is deeply appreciated in Japanese " +
                "aesthetics, especially during the summer months when the " +
                "canopy of deciduous trees creates a shimmering pattern of " +
                "light and shadow on the ground. The word evokes a sense of " +
                "tranquility and is often associated with walking through " +
                "a forest or a traditional Japanese garden. It appears " +
                "frequently in haiku and tanka poetry, where the interplay " +
                "of light and nature is a central theme. In modern Japan, " +
                "komorebi is also used metaphorically to describe moments of " +
                "clarity or insight that filter through the noise of daily " +
                "life, much like sunlight filters through a dense canopy of " +
                "leaves.",
        facts =
            listOf(
                Fact(
                    text =
                        "Komorebi is considered one of the most beautiful " +
                            "words in the Japanese language by native speakers " +
                            "who have no direct English equivalent.",
                    sourceUrl = "https://en.wiktionary.org/wiki/木漏れ日",
                ),
                Fact(
                    text =
                        "The concept of komorebi is closely related to the " +
                            "Japanese aesthetic principle of 'yūgen', which " +
                            "refers to a profound sense of beauty that is " +
                            "suggested rather than explicitly stated.",
                    sourceUrl = "https://en.wikipedia.org/wiki/Y%C5%ABgen",
                ),
            ),
        relatedEnglish = listOf("dappled sunlight", "sunbeams", "filtering light"),
        sources =
            listOf(
                Source(
                    title = "Wiktionary — 木漏れ日",
                    url = "https://en.wiktionary.org/wiki/木漏れ日",
                    license = "CC BY-SA 4.0",
                    revid = 12345678,
                ),
                Source(
                    title = "Wikipedia — Yūgen",
                    url = "https://en.wikipedia.org/wiki/Y%C5%ABgen",
                    license = "CC BY-SA 4.0",
                    revid = 98765432,
                ),
            ),
        review =
            Review(
                status = ReviewStatus.APPROVED,
                draftedBy = "agent07",
                checkedBy = "jacob",
                approvedBy = "jacob",
                flags = emptyList(),
            ),
    )
