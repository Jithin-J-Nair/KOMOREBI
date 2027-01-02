package com.komorebi.japan.data

/** Deep sub-locations inside major destinations (1.5): the shrines, caves,
 *  falls, legends and historic corners that make a place itself. Curated from
 *  public knowledge; live OSM nearby below adds every mapped business/place. */
data class SubPlace(val name: String, val jp: String, val kind: String, val story: String)

object SubPlaces {
    private val map: Map<String, List<SubPlace>> = mapOf(
        "takachiho-gorge" to listOf(
            SubPlace("Manai Falls", "真名井の滝", "Waterfall",
                "A 17-metre waterfall pouring from the columnar basalt cliffs into the Gokase River — the postcard heart of the gorge. Rent a rowing boat to pass beneath it; morning mist makes it ethereal."),
            SubPlace("Amanoiwato Shrine & Cave", "天岩戸神社", "Mythology",
                "Where the sun goddess Amaterasu hid in a cave after her brother Susanoo's rampage, plunging the world into darkness. The gods lured her out with music, dance and a mirror — the origin of kagura dance. The sacred cave is viewed across the river from the shrine."),
            SubPlace("Amanoyasugawara", "天安河原", "Sacred cave",
                "A vast riverside cave where eight million gods gathered to plan Amaterasu's rescue. Thousands of small stacked stone towers left by pilgrims fill the cavern — a wish-making tradition. Ten minutes' walk from Amanoiwato along the Iwato River."),
            SubPlace("Takachiho Shrine", "高千穂神社", "Shrine",
                "An 1,800-year-old shrine in cedar forest where Takachiho kagura is performed nightly (20:00, most evenings). Two intertwined cedars symbolise marital harmony — couples circle them three times hand in hand."),
            SubPlace("Kunimigaoka", "国見ヶ丘", "Viewpoint",
                "A hilltop above a sea of clouds at dawn in autumn and winter, looking over the Takachiho basin toward Mt. Aso. Legend says Emperor Jimmu's grandson surveyed the land from here."),
            SubPlace("The Demon of Takachiho (Kihachi legend)", "鬼八伝説", "Legend",
                "Local legend tells of Kihachi, a demon who kidnapped a princess; the hero Mikeiri-no-mikoto defeated him and buried his body parts in three places around Takachiho so he could never revive. The demon is still danced in Takachiho kagura and his shrine stands in the town."),
            SubPlace("Takachiho UNESCO Global Geopark", "阿蘇ユネスコ世界ジオパーク", "Geology",
                "The gorge's hexagonal basalt columns formed when lava from ancient Mt. Aso eruptions cooled and cracked about 120,000 years ago. The area is part of the Aso UNESCO Global Geopark — the 'UNESCO stone' story written in the cliffs themselves."),
            SubPlace("Takachiho Amaterasu Railway", "高千穂あまてらす鉄道", "Experience",
                "An open-air trolley train on the former Takachiho railway line crossing Japan's highest railway bridge (105 m) over the gorge valley — sunset runs are unforgettable."))
        ,
        "kagoshima-sakurajima" to listOf(
            SubPlace("Yunohira Observatory", "湯之平展望所", "Viewpoint",
                "The closest public viewpoint to the summit crater (373 m), with the lava fields and Kagoshima Bay spread below."),
            SubPlace("Arimura Lava Observatory", "有村溶岩展望所", "Viewpoint",
                "A trail through the 1914 Taisho eruption lava field — the eruption that joined Sakurajima to the mainland and buried villages; the buried Kurokami torii gate nearby is its haunting monument."),
            SubPlace("Sakurajima Ferry & udon", "桜島フェリー", "Experience",
                "The 15-minute ferry from Kagoshima is famous for its onboard udon eaten during the crossing, a local ritual since 1972."),
            SubPlace("Magma Onsen & foot bath", "マグマ温泉", "Onsen",
                "Volcano-heated hot spring and one of Japan's longest foot baths (100 m) at the ferry terminal, facing the bay."),
            SubPlace("Dinosaur Park", "桜島恐竜公園", "Family",
                "Life-size dinosaur models on the hillside above the port with bay views — a beloved local family spot."))
        ,
        "mt-fuji" to listOf(
            SubPlace("Yoshida Trail & 5th Station", "吉田ルート五合目", "Trailhead",
                "The most popular climbing route from Yamanashi: shops, shrine and horse rides at 2,300 m, mountain huts to the summit. Sunrise (goraiko) from the top is the pilgrimage goal."),
            SubPlace("Fujiyoshida Sengen Shrine", "北口本宮冨士浅間神社", "Shrine",
                "The historic gateway where pilgrims purified themselves before climbing; giant cedars and the trailhead torii stand in deep forest."),
            SubPlace("Chureito Pagoda", "忠霊塔", "Viewpoint",
                "Five-story pagoda framing Fuji above Fujiyoshida city — Japan's most famous Fuji composition, especially in cherry blossom season."),
            SubPlace("Oshino Hakkai", "忍野八海", "Springs",
                "Eight crystal ponds of Fuji snowmelt filtered through lava for decades, in a thatched village between the lakes."),
            SubPlace("Aokigahara Forest", "青木ヶ原樹海", "Forest",
                "A dense sea of trees growing on the 864 AD lava flow at Fuji's northwest foot, with ice and wind caves. Stay on marked paths."))
        ,
        "fushimi-inari" to listOf(
            SubPlace("Senbon Torii", "千本鳥居", "Icon",
                "The double tunnel of thousands of vermilion gates at the mountain's base — arrive before 7am for empty photos."),
            SubPlace("Yotsutsuji Crossing", "四ツ辻", "Viewpoint",
                "Halfway viewpoint over Kyoto where most visitors turn back; beyond it the upper loop is quiet, mossy and mystical."),
            SubPlace("Okusha & sub-shrines", "奥社", "Shrines",
                "Stone altars, fox statues and miniature shrines crowd the upper mountain, each dedicated by families and businesses.")),
        "kinkakuji" to listOf(
            SubPlace("Golden Pavilion", "金閣", "Icon",
                "Top two floors covered in gold leaf, mirrored in the Mirror Pond (Kyoko-chi) with pine islands."),
            SubPlace("Sekka-tei Tea House", "夕佳亭", "Tea house",
                "Rustic tea house in the garden's upper reaches, built for tea ceremony away from the pavilion crowds.")),
        "kiyomizu-dera" to listOf(
            SubPlace("Kiyomizu Stage", "清水の舞台", "Icon",
                "The great wooden stage on 13-metre pillars, built without nails in 1633, over a hillside of maples."),
            SubPlace("Otowa Falls", "音羽の滝", "Sacred spring",
                "Three streams of sacred water — drink from one for longevity, success in studies, or luck in love; drinking all three is greedy."),
            SubPlace("Sannenzaka & Ninenzaka", "産寧坂・二年坂", "Streets",
                "Preserved stone lanes of wooden machiya shops below the temple; dawn before shops open is pure old Kyoto.")),
        "arashiyama" to listOf(
            SubPlace("Bamboo Grove", "竹林の小径", "Icon",
                "Towering bamboo corridor behind Tenryu-ji; the sound of stalks swaying is a protected Japanese soundscape."),
            SubPlace("Togetsukyo Bridge", "渡月橋", "Landmark",
                "The 'Moon Crossing Bridge' over the Katsura River, gateway to Arashiyama since the Heian period."),
            SubPlace("Okochi Sanso Villa", "大河内山荘", "Garden",
                "Film actor Denjiro Okochi's garden estate — quiet paths, tea included, and the best uncrowded views in Arashiyama.")),
        "todaiji-nara-park" to listOf(
            SubPlace("Great Buddha (Daibutsu)", "大仏", "Icon",
                "15-metre bronze Buddha cast in 752, housed in one of the world's largest wooden halls."),
            SubPlace("Nigatsu-do", "二月堂", "Hall",
                "Hillside hall famous for the Omizutori fire-and-water ritual held every March for over 1,250 years; sunset balcony views."),
            SubPlace("Kasuga Taisha lanterns", "春日大社", "Shrine",
                "Thousands of stone and bronze lanterns donated over centuries line the forest approach; lit at Setsubun and Obon.")),
        "itsukushima" to listOf(
            SubPlace("Great Floating Torii", "大鳥居", "Icon",
                "16-metre camphor-wood gate standing in the sea; walk to it at low tide, watch it float at high tide."),
            SubPlace("Mount Misen", "弥山", "Hiking",
                "Sacred mountain above the shrine with a flame said to have burned for 1,200 years and panoramic Seto Inland Sea views."),
            SubPlace("Daisho-in Temple", "大聖院", "Temple",
                "Historic Shingon temple at Misen's foot with 500 Rakan statues, each with a different expression.")),
        "himeji" to listOf(
            SubPlace("Main Keep", "大天守", "Castle",
                "Six floors of original 1609 timber, steep stairs and hidden warrior rooms — Japan's finest castle interior."),
            SubPlace("Koko-en Garden", "好古園", "Garden",
                "Nine Edo-style gardens on the former samurai residence site, with a tea house over the pond.")),
        "sensoji" to listOf(
            SubPlace("Kaminarimon Gate", "雷門", "Icon",
                "The great red lantern gate with thunder and wind gods, Asakusa's symbol since 941."),
            SubPlace("Nakamise Street", "仲見世通り", "Shopping",
                "250 metres of stalls selling ningyo-yaki cakes, fans and souvenirs on the temple approach for over 300 years."),
            SubPlace("Asakusa Shrine", "浅草神社", "Shrine",
                "Quiet Shinto shrine beside the temple honouring the fishermen who found the Kannon statue; heart of the Sanja Matsuri festival.")),
        "yakushima" to listOf(
            SubPlace("Jomon Sugi", "縄文杉", "Ancient tree",
                "A cedar estimated 2,000–7,000 years old, reached by a 10-hour round-trip forest trek."),
            SubPlace("Shiratani Unsuikyo", "白谷雲水峡", "Forest",
                "Moss-covered ravine that inspired Princess Mononoke's forest; magical in light rain.")),
        "shiretoko" to listOf(
            SubPlace("Shiretoko Five Lakes", "知床五湖", "Lakes",
                "Boardwalk over lakes reflecting the Shiretoko range, in prime brown-bear country."),
            SubPlace("Kamuiwakka Falls", "カムイワッカ湯の滝", "Hot waterfall",
                "A hot-spring stream cascading over rocks to the sea — climbable in summer season with reservation rules."))
    )

    fun of(id: String): List<SubPlace> = map[id] ?: emptyList()
    val coveredIds: Set<String> get() = map.keys
}
