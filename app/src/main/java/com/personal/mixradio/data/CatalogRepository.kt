package com.personal.mixradio.data

import com.personal.mixradio.model.Track

object CatalogRepository {
    val starterArtists: List<String> = listOf(
        "Daft Punk",
        "The Weeknd",
        "Linkin Park",
        "Coldplay",
        "Atif Aslam",
        "Nusrat Fateh Ali Khan",
        "Pink Floyd",
        "Arctic Monkeys",
        "Radiohead",
        "Billie Eilish",
        "Hans Zimmer",
        "A.R. Rahman",
        "Queen",
        "Tame Impala",
        "Kavinsky",
        "Strings",
        "Noori",
        "Ed Sheeran",
        "Dua Lipa",
        "Metallica"
    )

    val starterTracks: List<Track> = listOf(
        Track("t1", "Instant Crush", "Daft Punk", "Electronic", "Dreamy", 2013, null, 0xFF00B4D8),
        Track("t2", "Get Lucky", "Daft Punk", "Electronic", "Upbeat", 2013, null, 0xFF0096C7),
        Track("t3", "Blinding Lights", "The Weeknd", "Synthwave", "Energetic", 2019, null, 0xFFE91E63),
        Track("t4", "Save Your Tears", "The Weeknd", "Synthwave", "Melancholic", 2020, null, 0xFFD81B60),
        Track("t5", "Nightcall", "Kavinsky", "Synthwave", "Nocturnal", 2010, null, 0xFF7C4DFF),
        Track("t6", "Numb", "Linkin Park", "Alt Rock", "Intense", 2003, null, 0xFF455A64),
        Track("t7", "In the End", "Linkin Park", "Alt Rock", "Intense", 2000, null, 0xFF37474F),
        Track("t8", "Clocks", "Coldplay", "Alt Rock", "Atmospheric", 2002, null, 0xFF00838F),
        Track("t9", "Viva La Vida", "Coldplay", "Alt Rock", "Anthemic", 2008, null, 0xFFF57C00),
        Track("t10", "The Less I Know The Better", "Tame Impala", "Psychedelic", "Groovy", 2015, null, 0xFFAB47BC),
        Track("t11", "Let It Happen", "Tame Impala", "Psychedelic", "Dreamy", 2015, null, 0xFF8E24AA),
        Track("t12", "Do I Wanna Know?", "Arctic Monkeys", "Indie Rock", "Nocturnal", 2013, null, 0xFF263238),
        Track("t13", "R U Mine?", "Arctic Monkeys", "Indie Rock", "Energetic", 2013, null, 0xFF1F2933),
        Track("t14", "Creep", "Radiohead", "Alt Rock", "Melancholic", 1993, null, 0xFF546E7A),
        Track("t15", "Paranoid Android", "Radiohead", "Alt Rock", "Atmospheric", 1997, null, 0xFF3949AB),
        Track("t16", "Comfortably Numb", "Pink Floyd", "Classic Rock", "Atmospheric", 1979, null, 0xFF5E35B1),
        Track("t17", "Wish You Were Here", "Pink Floyd", "Classic Rock", "Melancholic", 1975, null, 0xFF6D4C41),
        Track("t18", "Bohemian Rhapsody", "Queen", "Classic Rock", "Anthemic", 1975, null, 0xFFAD1457),
        Track("t19", "Tajdar-e-Haram", "Atif Aslam", "Sufi Pop", "Soulful", 2015, null, 0xFF00695C),
        Track("t20", "Aadat", "Atif Aslam", "Pakistani Rock", "Melancholic", 2004, null, 0xFF00796B),
        Track("t21", "Afreen Afreen", "Nusrat Fateh Ali Khan", "Qawwali", "Soulful", 1996, null, 0xFF827717),
        Track("t22", "Mustt Mustt", "Nusrat Fateh Ali Khan", "Qawwali", "Hypnotic", 1990, null, 0xFF9E9D24),
        Track("t23", "Duur", "Strings", "Pakistani Rock", "Nostalgic", 2000, null, 0xFF0277BD),
        Track("t24", "Dhaani", "Strings", "Pakistani Rock", "Atmospheric", 2003, null, 0xFF01579B),
        Track("t25", "Paar Chanaa De", "Noori", "Pakistani Rock", "Soulful", 2016, null, 0xFF00ACC1),
        Track("t26", "Manwa Re", "Noori", "Pakistani Rock", "Upbeat", 2003, null, 0xFF00897B),
        Track("t27", "Kun Faya Kun", "A.R. Rahman", "Sufi Pop", "Soulful", 2011, null, 0xFF2E7D32),
        Track("t28", "Time", "Hans Zimmer", "Soundtrack", "Atmospheric", 2010, null, 0xFF283593),
        Track("t29", "Interstellar Main Theme", "Hans Zimmer", "Soundtrack", "Dreamy", 2014, null, 0xFF1A237E),
        Track("t30", "Bad Guy", "Billie Eilish", "Alt Pop", "Nocturnal", 2019, null, 0xFF558B2F),
        Track("t31", "Ocean Eyes", "Billie Eilish", "Alt Pop", "Dreamy", 2016, null, 0xFF0097A7),
        Track("t32", "Levitating", "Dua Lipa", "Pop", "Upbeat", 2020, null, 0xFFD81B60),
        Track("t33", "Shivers", "Ed Sheeran", "Pop", "Energetic", 2021, null, 0xFFEF6C00),
        Track("t34", "Nothing Else Matters", "Metallica", "Metal", "Intense", 1991, null, 0xFF424242),
        Track("t35", "Enter Sandman", "Metallica", "Metal", "Energetic", 1991, null, 0xFF212121)
    )

    val artistNeighbors: Map<String, Set<String>> = mapOf(
        "Daft Punk" to setOf("The Weeknd", "Kavinsky", "Tame Impala", "Dua Lipa"),
        "The Weeknd" to setOf("Daft Punk", "Kavinsky", "Billie Eilish", "Dua Lipa"),
        "Kavinsky" to setOf("Daft Punk", "The Weeknd", "Tame Impala"),
        "Linkin Park" to setOf("Metallica", "Arctic Monkeys", "Radiohead", "Coldplay"),
        "Coldplay" to setOf("Radiohead", "Pink Floyd", "Ed Sheeran", "Strings"),
        "Tame Impala" to setOf("Daft Punk", "Arctic Monkeys", "Radiohead", "Pink Floyd"),
        "Arctic Monkeys" to setOf("Tame Impala", "Radiohead", "Linkin Park", "Noori"),
        "Radiohead" to setOf("Coldplay", "Pink Floyd", "Tame Impala", "Arctic Monkeys"),
        "Pink Floyd" to setOf("Radiohead", "Queen", "Hans Zimmer", "Coldplay"),
        "Queen" to setOf("Pink Floyd", "Metallica", "Coldplay"),
        "Atif Aslam" to setOf("Strings", "Noori", "Nusrat Fateh Ali Khan", "A.R. Rahman"),
        "Nusrat Fateh Ali Khan" to setOf("Atif Aslam", "A.R. Rahman", "Strings", "Noori"),
        "Strings" to setOf("Atif Aslam", "Noori", "Coldplay", "A.R. Rahman"),
        "Noori" to setOf("Strings", "Atif Aslam", "Arctic Monkeys", "Nusrat Fateh Ali Khan"),
        "A.R. Rahman" to setOf("Nusrat Fateh Ali Khan", "Atif Aslam", "Hans Zimmer", "Strings"),
        "Hans Zimmer" to setOf("Pink Floyd", "A.R. Rahman", "Radiohead"),
        "Billie Eilish" to setOf("The Weeknd", "Dua Lipa", "Tame Impala"),
        "Dua Lipa" to setOf("The Weeknd", "Daft Punk", "Ed Sheeran", "Billie Eilish"),
        "Ed Sheeran" to setOf("Coldplay", "Dua Lipa", "Atif Aslam"),
        "Metallica" to setOf("Linkin Park", "Queen", "Arctic Monkeys")
    )
}
