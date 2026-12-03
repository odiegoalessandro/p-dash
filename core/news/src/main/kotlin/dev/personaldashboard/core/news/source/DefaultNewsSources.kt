package dev.personaldashboard.core.news.source

import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsFeedFormat
import dev.personaldashboard.core.model.NewsSource

/** The verified HTTPS defaults from the Phase 4 feed research (RSS 2.0). */
object DefaultNewsSources {
    val sources: List<NewsSource> = listOf(
        NewsSource(
            id = "g1_tecnologia",
            name = "G1 Tecnologia",
            url = "https://g1.globo.com/rss/g1/tecnologia/",
            category = NewsCategory.TECHNOLOGY,
            format = NewsFeedFormat.RSS,
        ),
        NewsSource(
            id = "tecmundo",
            name = "TecMundo",
            url = "https://rss.tecmundo.com.br/feed",
            category = NewsCategory.TECHNOLOGY,
            format = NewsFeedFormat.RSS,
        ),
        NewsSource(
            id = "g1_economia",
            name = "G1 Economia",
            url = "https://g1.globo.com/rss/g1/economia/",
            category = NewsCategory.ECONOMY,
            format = NewsFeedFormat.RSS,
        ),
        NewsSource(
            id = "infomoney",
            name = "InfoMoney",
            url = "https://www.infomoney.com.br/feed/",
            category = NewsCategory.ECONOMY,
            format = NewsFeedFormat.RSS,
        ),
        NewsSource(
            id = "g1_brasil",
            name = "G1 Brasil",
            url = "https://g1.globo.com/rss/g1/brasil/",
            category = NewsCategory.BRAZIL,
            format = NewsFeedFormat.RSS,
        ),
        NewsSource(
            id = "agencia_brasil",
            name = "Agência Brasil",
            url = "https://agenciabrasil.ebc.com.br/rss/geral/feed.xml",
            category = NewsCategory.BRAZIL,
            format = NewsFeedFormat.RSS,
        ),
        NewsSource(
            id = "g1_mundo",
            name = "G1 Mundo",
            url = "https://g1.globo.com/rss/g1/mundo/",
            category = NewsCategory.WORLD,
            format = NewsFeedFormat.RSS,
        ),
        NewsSource(
            id = "bbc_brasil",
            name = "BBC Brasil",
            url = "https://feeds.bbci.co.uk/portuguese/rss.xml",
            category = NewsCategory.WORLD,
            format = NewsFeedFormat.RSS,
        ),
    )
}
