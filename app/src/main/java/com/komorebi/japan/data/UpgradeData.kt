package com.komorebi.japan.data

/** 1.8.0 creative layer data: long Japanese stories for top destinations,
 *  stamp-rally / weather-aware pure logic (unit-tested), official transit links.
 *  No fabricated hours, prices or timetables anywhere here. */
object UpgradeData {
    /** Long-form Japanese story per top destination id. Written from the same
     *  verified facts as the English seed text; no new claims added. */
    val jpLong: Map<String, String> = mapOf(
        "mt-fuji" to "富士山は標高3,776メートル、日本で最も高く、最も神聖とされる山です。ほぼ完璧な円錐形の火山で、夏の登山シーズンには吉田・須走・御殿場・富士宮の四つの登山ルートが開かれます。五合目から登る吉田ルートが最も人気で、山小屋に泊まり、山頂でご来光を迎える登山者が多くいます。山頂では火口を一周するお鉢巡りもできます。シーズン以外は富士五湖や箱根、東海道新幹線の車窓から眺めるのがおすすめです。富士山は木花咲耶姫を祀る信仰の山であり、千年以上にわたり巡礼者が登ってきました。2013年にはユネスコ世界文化遺産に登録されています。登る場合は天候と装備、山小屋の予約を必ず公式情報で確認してください。",
        "fushimi-inari" to "伏見稲荷大社は全国の稲荷神社の総本宮で、稲荷山に続く何千本もの朱色の鳥居がトンネルのように連なることで知られています。参道を登ると小さな祠や狐の像、京都市街を見渡す展望スポットが現れます。稲荷の神様は米や酒、商売繁盛の神様とされ、願いが叶った企業や個人が感謝を込めて鳥居を奉納してきました。早朝に訪れると、木漏れ日が鳥居の間を差し込む静かな景色に出会えます。山頂までの周回は2〜4時間ほどかかるため、水分と歩きやすい靴を用意してください。",
        "sensoji" to "浅草寺は645年に創建された東京最古の寺院です。雷門をくぐり、仲見世通りを進むと五重塔と本堂が現れ、歴史ある浅草の中心を形づくっています。仲見世では人形焼や揚げまんじゅうなどの食べ歩きも楽しめます。おみくじを引いて、凶が出たら結び所に結んで置いていくのが習わしです。早朝は人混みが少なく、雷門と五重塔を静かに撮影できます。夕方以降はライトアップされ、昼とは違う表情を見せます。",
        "kinkakuji" to "金閣寺は上層二階が金箔で覆われた禅寺で、鏡湖池に映る姿が有名です。もともとは室町幕府三代将軍・足利義満の別荘として建てられました。公家文化と禅の美意識が融合した北山文化を象徴する建築です。拝観路を進むと、池越しに金閣を望む定番の眺めから、庭園や茶室を巡る静かな散策へと続きます。冬に雪が積もると金色と白のコントラストが際立ちます。開門直後が比較的空いています。",
        "itsukushima" to "厳島神社は宮島の海上に建てられたユネスコ世界遺産の神社で、海に立つ大鳥居で知られています。島そのものが女神として信仰されていたため、島を汚さないよう海上に社殿が築かれました。回廊が潮の満ち引きする干潟の上に各社殿をつないでいます。満潮時には鳥居が海に浮かんで見え、干潮時には歩いて鳥居の近くまで行けます。宮島口駅からフェリーで渡ります。潮位の時刻を事前に確認すると、見たい景色に合わせて訪れることができます。",
        "himeji" to "姫路城は日本で最も美しく現存する封建時代の城で、ユネスコ世界遺産です。真っ白な壁から白鷺城と呼ばれています。複雑な防御の仕掛けと1600年代初めに建てられた現存天守が見どころです。日本の木造城郭建築の傑作とされています。春は桜越しに天守を望む景色が有名です。大手門からの正面の眺めだけでなく、天守内部の急な階段や武具掛けなど、当時の守りの工夫も見逃せません。城下町の通りや好古園と合わせて歩くと、城と庭園の対比も楽しめます。",
        "todaiji-nara-park" to "東大寺は世界最大級の銅造仏である盧舎那仏を祀る大寺院で、奈良公園の中にあります。公園では神の使いとされる鹿が自由に歩き、鹿せんべいを求めてお辞儀をします。東大寺はユネスコ世界遺産「古都奈良の文化財」の一部です。朝の光の中で大仏殿と鹿を撮影するのがおすすめです。鹿は野生動物なので、食べ物を持って焦らしたり、近づきすぎたりしないよう注意してください。春日大社や奈良町まで足を延ばせば、古都の一日をゆっくり味わえます。",
        "arashiyama" to "嵐山は京都西部の地区で、竹林の小径、天龍寺などの寺院、桂川に架かる渡月橋で知られています。周囲の山々は桜と紅葉の名所です。平安時代から貴族や歌人の別荘地として愛されてきました。竹林は早朝が静かで、光が竹の間を差し込む景色を撮影できます。渡月橋からは川と山並みの眺めが広がり、季節ごとに表情が変わります。天龍寺の庭園や大河内山荘庭園も近く、半日から一日かけて巡るのがおすすめです。",
        "takachiho-gorge" to "高千穂峡は五ヶ瀬川に真名井の滝が落ちる細い柱状節理の峡谷で、貸しボートや遊歩道から眺められます。両岸には柱状の岩壁がそびえています。高千穂は日本神話の中心地で、天照大神が天岩戸に隠れた場所とされています。橋の上からは滝とボートを一望できます。近くの天岩戸神社や天安河原、高千穂神社の夜神楽も合わせて訪れる人が多くいます。ボートは混雑するため、早めの到着がおすすめです。",
        "kagoshima-sakurajima" to "桜島は鹿児島湾にそびえる活火山で、対岸の鹿児島市街に灰を降らせることもあります。フェリーで渡ると溶岩原や展望所、足湯を楽しめます。桜島は鹿児島の象徴であり、日本で最も活動的な火山の一つです。城山展望台から夕日に染まる山容を眺めるのが定番です。火山活動の状況は公式情報を確認し、立入規制区域には入らないでください。市街地側の展望所と島側の溶岩原では、同じ火山でも見え方が大きく変わります。",
        "shirakawago" to "白川郷は山あいの谷に急勾配の茅葺き屋根の合掌造り集落が残るユネスコ世界遺産の村です。荻町集落の展望台からは集落全体と周囲の山々を見渡せます。合掌造りの屋根は豪雪に耐えるためであり、屋根裏では養蚕が行われていました。冬の雪景色が特に有名です。住民の生活の場でもあるため、私有地に入らず、静かに見学してください。展望台へは徒歩でも登れ、集落の屋根並みと谷の景色を一望できます。",
        "yakushima" to "屋久島は九州南方の山がちな島で、古代杉の森、苔むした渓谷、高い峰々がユネスコ世界自然遺産に登録されています。縄文杉は数千年の樹齢と推定されています。原生林は映画『もののけ姫』の舞台のモデルになったと言われています。雨が多い島なので、雨具と滑りにくい靴が必須です。登山道の状況と天候を公式情報で確認してから入山してください。白谷雲水峡やヤクスギランドなど、体力に合わせた森歩きのコースも選べます。"
    )

    fun jpLongFor(id: String): String? = jpLong[id]

    /** Stamp rally: collected ids that still exist in the catalogue. */
    fun stampProgress(collected: List<String>, catalogueIds: Set<String>): Pair<Int, Int> {
        val valid = collected.distinct().count { it in catalogueIds }
        return valid to catalogueIds.size
    }

    fun stampLevel(collected: Int): String = when {
        collected >= 47 -> "Japan Master · 日本マスター"
        collected >= 25 -> "Island Hopper · 島巡り"
        collected >= 12 -> "Season Chaser · 四季追い"
        collected >= 5 -> "Wanderer · 旅人"
        collected >= 1 -> "First Steps · はじめの一歩"
        else -> "No stamps yet · スタンプなし"
    }

    /** Weather-aware guidance from an Open-Meteo weather code. Guidance only,
     *  never a forecast claim beyond the observed code passed in. */
    fun weatherAdvice(code: Int): String = when (code) {
        0, 1, 2 -> "Clear enough for viewpoints, coastlines and mountain light."
        3 -> "Overcast soft light — gardens, shrines and street photography shine."
        45, 48 -> "Foggy — forests, onsen towns and moody temples; skip summit views."
        in 51..67, in 80..82 -> "Rain around — museums, covered arcades, ramen streets and onsen."
        in 71..77, in 85..86 -> "Snow around — snow villages and onsen; check transport status."
        in 95..99 -> "Thunderstorm — stay indoors, follow official warnings."
        else -> "Check the live weather card before deciding."
    }

    fun isWetCode(code: Int): Boolean =
        code in 51..67 || code in 71..77 || code in 80..86 || code in 95..99

    /** Official operator pages only. No timetable is reproduced in-app. */
    val transitLinks: List<Triple<String, String, String>> = listOf(
        Triple("JR East白谷雲水峡やヤクスギランドなど、体力に合わせた森歩きのコースも選べます。", "East Japan trains & Shinkansen", "https://www.jreast.co.jp/en/"),
        Triple("JR Central", "Tokaido Shinkansen", "https://global.jr-central.co.jp/en/"),
        Triple("JR West", "Kansai & Sanyo trains", "https://www.westjr.co.jp/global/en/"),
        Triple("JR Kyushu", "Kyushu trains", "https://www.jrkyushu.co.jp/english/"),
        Triple("JR Hokkaido", "Hokkaido trains", "https://www.jrhokkaido.co.jp/global/"),
        Triple("Tokyo Metro", "Tokyo subway", "https://www.tokyometro.jp/en/"),
        Triple("Toei Transport", "Toei subway & buses", "https://www.kotsu.metro.tokyo.jp/eng/"),
        Triple("Japan Bus Online", "Highway buses (official booking portal)", "https://japanbusonline.com/en")
    )
}
