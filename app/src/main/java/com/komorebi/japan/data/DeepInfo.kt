package com.komorebi.japan.data

import com.komorebi.japan.model.Destination

/**
 * Deep destination guidance (1.4). Curated overrides for well-known places;
 * category-based guidance otherwise. Ticket prices / hours / phone numbers are
 * shown ONLY where listed here from public knowledge of stable facts or from
 * live OSM tags — otherwise the UI prints "Not listed in open data" with the
 * official-source note. Prices change; every price carries "verify before you go".
 */
data class Deep(
    val story: String = "", val secret: String = "", val bring: String = "",
    val avoid: String = "", val wildlife: String = "", val camping: String = "",
    val hours: String = "", val ticketAdult: String = "", val ticketChild: String = "",
    val phone: String = "", val emergency: String = "Police 110 · Ambulance/Fire 119 · Japan Visitor Hotline 050-3816-2787 (24h, English)"
)

object DeepInfo {
    private val overrides = mapOf(
        "fushimi-inari" to Deep(
            story = "Legend says the shrine was founded in 711 after a rice cake turned into a swan and landed on the peak, where rice grew. The 10,000 vermilion gates are donations from worshippers and businesses.",
            secret = "Most visitors turn back at the first viewpoint. Continue past Yotsutsuji crossing: crowds vanish, mossy sub-shrines and bamboo groves line the upper loop.",
            bring = "Water, comfortable shoes for 2–3 hours of steps, small coins for offerings.",
            avoid = "Midday crowds at the base; the mountain has no shops on the upper trails.",
            hours = "Grounds open 24 hours (shrine office daytime)", ticketAdult = "Free", ticketChild = "Free"),
        "mt-fuji-kawaguchi" to Deep(
            story = "Fuji is a sacred mountain in Shinto belief, home of the goddess Konohana-sakuya-hime. Pilgrims have climbed it for over a thousand years.",
            secret = "Lake Kawaguchi's north shore at dawn mirrors the peak; the Chureito Pagoda view is best before 8am before tour buses.",
            bring = "Layers, windproof jacket, headlamp for night climbing, cash for hut toilets, oxygen awareness above 3,000m.",
            avoid = "Climbing outside the official season (early July–early September) without mountaineering experience; altitude sickness — ascend slowly.",
            wildlife = "Weather changes fast above the treeline; afternoon thunderstorms are common in summer.",
            camping = "No camping on the mountain itself; campsites around the Fuji Five Lakes (see Camping nearby).",
            hours = "Climbing season early Jul–early Sep; trails gated off-season",
            ticketAdult = "Climbing fee applies in season — verify current amount", ticketChild = "Verify before you go"),
        "yakushima" to Deep(
            story = "Yakushima's ancient cedars inspired the forest in Princess Mononoke. The Jomon Sugi is estimated at 2,000–7,000 years old.",
            secret = "Shiratani Unsuikyo ravine in light rain is at its most magical — and far quieter than the Jomon Sugi trail.",
            bring = "Full rain gear (it rains ~35 days a month), waterproof boots, bus timetable printed offline.",
            avoid = "Entering rivers after heavy rain; leeches on wet trails — tuck trousers into socks.",
            wildlife = "Yakushima macaques and deer are wild — never feed them. Trails close in severe weather.",
            camping = "Designated campsites near the coast; mountain huts on the Jomon Sugi route (no reservations)."),
        "shiretoko" to Deep(
            story = "Shiretoko means 'end of the earth' in Ainu. Drift ice from the Sea of Okhotsk reaches the peninsula each winter.",
            secret = "Kamuiwakka Falls is a hot-spring waterfall you can climb in summer — check seasonal access rules.",
            bring = "Bear bell, layers, binoculars for eagles and whales.",
            avoid = "Approaching brown bears for photos — this is Japan's densest bear habitat. Store food sealed.",
            wildlife = "Brown bears are active spring–autumn. Follow park guidance, make noise, never run.",
            camping = "Shiretoko National Park campsite near Utoro; backcountry rules are strict."),
        "sensoji" to Deep(
            story = "Founded in 645 after two fishermen pulled a golden Kannon statue from the Sumida River; the statue is still enshrined, never shown.",
            secret = "The five-story pagoda and Denboin garden side streets are calm while Nakamise is packed. Visit at dawn or after 8pm when the hall is lit and quiet.",
            bring = "Coins for omikuji fortune (100 yen), respect for worshippers in the main hall.",
            avoid = "Blocking the Nakamise flow for photos; eating while walking is discouraged.",
            hours = "Main hall approx. 6:00–17:00 (verify)", ticketAdult = "Free", ticketChild = "Free"),
        "itsukushima" to Deep(
            story = "The island itself was worshipped as a goddess, so commoners historically could not set foot on it — the shrine was built over the water.",
            secret = "At low tide you can walk to the great torii; at high tide it floats. Check tide times and see both if you stay overnight. Mount Misen's summit view is worth the ropeway + hike.",
            bring = "Tide timetable, comfortable shoes for Misen if hiking.",
            avoid = "Feeding the deer — they will eat paper maps and tickets.",
            wildlife = "Wild deer roam the island; keep food and paper secure.",
            hours = "Shrine approx. 6:30–18:00, seasonal (verify)",
            ticketAdult = "Admission fee applies — verify current amount", ticketChild = "Reduced — verify"),
        "himeji" to Deep(
            story = "Himeji is Japan's finest surviving feudal castle, nicknamed White Heron Castle. It survived wars and the 1995 earthquake almost untouched.",
            secret = "Koko-en garden next door is included in combined tickets and far quieter than the keep queue.",
            bring = "Socks — shoes come off inside the keep; steep narrow stairs throughout.",
            avoid = "Weekend midday queues for the main keep; go at opening.",
            hours = "Approx. 9:00–17:00, last entry earlier (verify)",
            ticketAdult = "Admission fee applies — verify current amount", ticketChild = "Reduced — verify"),
        "todaiji-nara-park" to Deep(
            story = "Todai-ji's Great Buddha Hall was once the world's largest wooden building. The deer are messengers of the gods in Shinto belief.",
            secret = "Nigatsu-do hall's balcony at sunset, and the quieter Kasuga Taisha forest paths, escape the deer-cracker crowds.",
            bring = "Small change for shika senbei crackers if you feed deer; bow and they may bow back.",
            avoid = "Teasing deer with crackers — they bite and headbutt. Keep paper and food hidden.",
            wildlife = "Deer are wild animals; rutting season (autumn) males can be aggressive.",
            hours = "Great Buddha Hall approx. 7:30–17:30 seasonal (verify)",
            ticketAdult = "Admission fee applies — verify current amount", ticketChild = "Reduced — verify"),
        "shirakawago" to Deep(
            story = "The steep thatched gassho-zukuri roofs ('praying hands') shed heavy snow and housed silk farming under the rafters.",
            secret = "Stay overnight in a gassho farmhouse — day-trippers leave by 5pm and the village becomes silent and magical.",
            bring = "Cash (many small shops), winter boots in snow season.",
            avoid = "Entering private houses/gardens; the village is people's home, not a museum set.",
            wildlife = "Bears in surrounding forest in autumn — stay on village paths at dawn/dusk.",
            camping = "No camping in the village; guesthouses and minshuku instead."),
        "kamakura" to Deep(
            story = "Kamakura was Japan's first shogunate capital (1185). The Great Buddha once sat inside a hall washed away by tsunami in 1498.",
            secret = "Hokoku-ji's bamboo grove with matcha, and the Daibutsu hiking trail between Kita-Kamakura and the Buddha, beat the crowded main streets.",
            bring = "Walking shoes for temple hills; Enoden line day pass if hopping stops.",
            avoid = "Black kites at the beach will snatch food from your hand — eat under cover.",
            wildlife = "Tobi (black kites) dive for food near the coast.",
            hours = "Great Buddha approx. 8:00–17:30 seasonal (verify)",
            ticketAdult = "Admission fee applies — verify current amount", ticketChild = "Reduced — verify")
    )

    fun of(d: Destination): Deep {
        val o = overrides[d.id] ?: Deep()
        val nature = d.cat in listOf("Nature", "Hiking", "Coastal", "Island") ||
            d.tags.any { it in listOf("hiking", "mountains", "nature") }
        val mountain = d.cat == "Hiking" || "mountains" in d.tags
        return Deep(
            story = o.story.ifBlank { d.culture },
            secret = o.secret.ifBlank {
                if (d.hidden) "This is a lesser-known spot — arrive early, go gently, and leave it exactly as you found it."
                else "Arrive at opening or near closing for the quietest light and fewest crowds; side streets and secondary halls are usually calm."
            },
            bring = o.bring.ifBlank { when {
                mountain -> "Water, layers, rain shell, headlamp, charged phone with offline map, cash for huts/toilets."
                nature -> "Water, sun protection, insect repellent in summer, comfortable walking shoes."
                d.cat in listOf("Temple", "Shrine") -> "Small coins for offerings, socks (shoes off in halls), quiet voice."
                d.cat == "Onsen" -> "Small towel, no swimwear in baths, tie up long hair; check tattoo policy of each bath."
                else -> "Comfortable shoes, cash for small shops, IC card for transit."
            } },
            avoid = o.avoid.ifBlank { when {
                mountain -> "Starting late, ignoring weather forecasts, and leaving the marked trail. Turn back if conditions change."
                d.cat in listOf("Temple", "Shrine") -> "Photographing worshippers or restricted halls; loud conversation in sacred spaces."
                d.cat == "Onsen" -> "Washing outside the bath area, dipping towels in bath water, entering with open wounds."
                else -> "Peak-hour crowds where possible; blocking paths for photos."
            } },
            wildlife = o.wildlife.ifBlank { when {
                d.region == "Hokkaido" && nature -> "Brown bears inhabit Hokkaido forests — make noise, carry a bear bell, never approach or feed wildlife."
                mountain -> "Wildlife is active at dawn/dusk. Never feed animals; store food sealed; watch for leeches on wet summer trails and hornets in late summer."
                nature -> "Never feed wild animals; keep distance, especially deer, monkeys and boar with young."
                else -> ""
            } },
            camping = o.camping.ifBlank {
                if (nature) "See live Camping nearby below for OSM-listed campsites and huts with distances."
                else "" },
            hours = o.hours, ticketAdult = o.ticketAdult, ticketChild = o.ticketChild,
            phone = o.phone, emergency = o.emergency)
    }
}
