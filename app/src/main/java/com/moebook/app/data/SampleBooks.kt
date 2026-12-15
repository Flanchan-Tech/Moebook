package com.moebook.app.data

import java.io.File

/**
 * 首次启动时放入几篇公版古文，方便立即体验阅读、统计与摘记。
 * 这些都是公共领域文本，不会向用户收费，也不替代用户导入自己的书。
 */
object SampleBooks {

    private data class Sample(val id: String, val title: String, val author: String, val text: String)

    private val samples = listOf(
        Sample(
            id = "sample-taohuayuan",
            title = "桃花源记",
            author = "陶渊明",
            text = """
                晋太元中，武陵人捕鱼为业。缘溪行，忘路之远近。忽逢桃花林，夹岸数百步，中无杂树，芳草鲜美，落英缤纷。渔人甚异之，复前行，欲穷其林。

                林尽水源，便得一山，山有小口，仿佛若有光。便舍船，从口入。初极狭，才通人。复行数十步，豁然开朗。土地平旷，屋舍俨然，有良田、美池、桑竹之属。阡陌交通，鸡犬相闻。其中往来种作，男女衣着，悉如外人。黄发垂髫，并怡然自乐。

                见渔人，乃大惊，问所从来。具答之。便要还家，设酒杀鸡作食。村中闻有此人，咸来问讯。自云先世避秦时乱，率妻子邑人来此绝境，不复出焉，遂与外人间隔。问今是何世，乃不知有汉，无论魏晋。此人一一为具言所闻，皆叹惋。余人各复延至其家，皆出酒食。停数日，辞去。此中人语云：“不足为外人道也。”

                既出，得其船，便扶向路，处处志之。及郡下，诣太守，说如此。太守即遣人随其往，寻向所志，遂迷，不复得路。南阳刘子骥，高尚士也，闻之，欣然规往。未果，寻病终。后遂无问津者。
            """.trimIndent(),
        ),
        Sample(
            id = "sample-loushiming",
            title = "陋室铭",
            author = "刘禹锡",
            text = "山不在高，有仙则名。水不在深，有龙则灵。斯是陋室，惟吾德馨。苔痕上阶绿，草色入帘青。谈笑有鸿儒，往来无白丁。可以调素琴，阅金经。无丝竹之乱耳，无案牍之劳形。南阳诸葛庐，西蜀子云亭。孔子云：何陋之有？",
        ),
        Sample(
            id = "sample-ailianshuo",
            title = "爱莲说",
            author = "周敦颐",
            text = """
                水陆草木之花，可爱者甚蕃。晋陶渊明独爱菊。自李唐来，世人甚爱牡丹。予独爱莲之出淤泥而不染，濯清涟而不妖，中通外直，不蔓不枝，香远益清，亭亭净植，可远观而不可亵玩焉。

                予谓菊，花之隐逸者也；牡丹，花之富贵者也；莲，花之君子者也。噫！菊之爱，陶后鲜有闻。莲之爱，同予者何人？牡丹之爱，宜乎众矣。
            """.trimIndent(),
        ),
        Sample(
            id = "sample-chengtiansi",
            title = "记承天寺夜游",
            author = "苏轼",
            text = "元丰六年十月十二日夜，解衣欲睡，月色入户，欣然起行。念无与为乐者，遂至承天寺寻张怀民。怀民亦未寝，相与步于中庭。庭下如积水空明，水中藻、荇交横，盖竹柏影也。何夜无月？何处无竹柏？但少闲人如吾两人者耳。",
        ),
    )

    fun seed(store: Store): List<Book> {
        val now = System.currentTimeMillis()
        return samples.mapIndexed { index, sample ->
            val file = File(store.textsDir, "${sample.id}.txt")
            file.writeText(sample.text, Charsets.UTF_8)
            Book(
                id = sample.id,
                title = sample.title,
                author = sample.author,
                format = "TXT",
                filePath = file.absolutePath,
                textPath = file.absolutePath,
                coverSeed = sample.title.hashCode() and 0x7fffffff,
                importedAt = now - index * 1000L,
                lastOpenedAt = 0L,
                progress = 0f,
            )
        }
    }
}
