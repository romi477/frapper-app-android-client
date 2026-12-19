package com.example.frapperappmob.phrases.data

import com.example.frapperappmob.core.network.ApiConfig
import com.example.frapperappmob.core.network.ApiError
import com.example.frapperappmob.core.network.ApiResult
import com.example.frapperappmob.core.network.createOkHttpClient
import com.example.frapperappmob.core.network.createRetrofit
import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.Phrase
import com.example.frapperappmob.phrases.domain.PhraseQuery
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Credentials
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class PhraseRepositoryTest {
    private val server = MockWebServer()
    private var saved: ApiConfig? = null
    private lateinit var repository: PhraseRepository

    @Before
    fun setUp() {
        server.start()
        val client = createOkHttpClient { saved }
        repository = PhraseRepository(createRetrofit(client).create(PhraseApi::class.java))
    }

    @After
    fun tearDown() = server.close()

    private fun config(user: String = "reader", password: String = "pässword") =
        ApiConfig(server.url("/frapper").toString().trimEnd('/'), user, password)

    @Test
    fun statsUsesSavedConfigAndBasicAuth() = runTest {
        saved = config()
        server.enqueue(MockResponse(body = """{"pl":{"count":1240,"max_id":2000},"en":{"count":310,"max_id":400},"x":1}"""))

        val result = repository.stats()

        assertEquals(ApiResult.Success(StatsDto(LangStatsDto(1240, 2000), LangStatsDto(310, 400))), result)
        val request = server.takeRequest()
        assertEquals("/frapper/api/phrase/stats", request.url.encodedPath)
        assertEquals(Credentials.basic("reader", "pässword", Charsets.UTF_8), request.headers["Authorization"])
    }

    @Test
    fun explicitConfigOverridesSaved() = runTest {
        saved = config(user = "old")
        server.enqueue(MockResponse(body = """{"pl":{"count":0,"max_id":0},"en":{"count":0,"max_id":0}}"""))

        repository.stats(config(user = "new", password = "secret"))

        assertEquals(Credentials.basic("new", "secret"), server.takeRequest().headers["Authorization"])
    }

    @Test
    fun mapsErrors() = runTest {
        saved = config()
        server.enqueue(MockResponse(code = 401, body = """{"detail":"Invalid credentials"}"""))
        server.enqueue(MockResponse(code = 422, body = """{"detail":[{"msg":"bad mask"}]}"""))
        server.enqueue(MockResponse(code = 500, body = "oops"))
        server.enqueue(MockResponse(body = "<html>not frapper</html>"))

        assertEquals(ApiResult.Failure(ApiError.Unauthorized), repository.stats())
        assertEquals(ApiResult.Failure(ApiError.Validation("bad mask")), repository.stats())
        assertEquals(ApiResult.Failure(ApiError.Http(500)), repository.stats())
        assertEquals(ApiResult.Failure(ApiError.Network), repository.stats())
    }

    @Test
    fun networkFailureAndMissingConfig() = runTest {
        assertEquals(ApiResult.Failure(ApiError.Network), repository.stats())
        saved = config()
        server.close()
        assertEquals(ApiResult.Failure(ApiError.Network), repository.stats())
    }

    @Test
    fun fetchSendsParamsAndMapsPhrases() = runTest {
        saved = config()
        server.enqueue(
            MockResponse(
                body = """[{"id":1842,"meta_id":null,"state":"todo","active":true,"target":"Zależy mi na tym.",
                    "target_tag":" Zależy mi na ","translate":"I care about it.","translate_tag":"I care about",
                    "target_mask":"1110","translate_mask":"1110","message_id":5,
                    "message_date":"2026-03-14 10:20:00","metadata":"{}","created_at":"x"}]""",
            ),
        )

        val result = repository.fetch(Lang.EN, PhraseQuery.Tail(200, 10))

        val expected = Phrase(
            1842, Lang.EN, "Zależy mi na tym.", "I care about it.", "Zależy mi na",
            "1110", "1110", "2026-03-14",
        )
        assertEquals(ApiResult.Success(listOf(expected)), result)
        val url = server.takeRequest().url
        assertEquals("/frapper/api/phrase/fetch-tail", url.encodedPath)
        assertEquals("en", url.queryParameter("lang"))
        assertEquals("200", url.queryParameter("tail"))
        assertEquals("10", url.queryParameter("count"))
    }

    @Test
    fun nullParamsAreOmittedAndTagIsEncoded() = runTest {
        saved = config()
        server.enqueue(MockResponse(body = "[]"))
        server.enqueue(MockResponse(body = "[]"))

        assertEquals(ApiResult.Success(emptyList<Phrase>()), repository.fetch(Lang.PL, PhraseQuery.Count(null)))
        repository.fetch(Lang.PL, PhraseQuery.Tag("mam ochoty=="))

        assertEquals(setOf("lang"), server.takeRequest().url.queryParameterNames)
        assertEquals("mam ochoty==", server.takeRequest().url.queryParameter("tag"))
    }

    @Test
    fun dateFetchAndCount() = runTest {
        saved = config()
        server.enqueue(MockResponse(body = "[]"))
        server.enqueue(MockResponse(body = """{"count":9}"""))
        val day = LocalDate.of(2026, 3, 13)

        repository.fetch(Lang.PL, PhraseQuery.Date(day))
        assertEquals(ApiResult.Success(9), repository.dateCount(Lang.EN, day))

        val fetch = server.takeRequest().url
        assertEquals("/frapper/api/phrase/fetch-date", fetch.encodedPath)
        assertEquals("2026-03-13", fetch.queryParameter("date"))
        val count = server.takeRequest().url
        assertEquals("/frapper/api/phrase/date-count", count.encodedPath)
        assertEquals("en", count.queryParameter("lang"))
    }

    @Test
    fun saveSendsDraftAndAnnouncesChange() = runTest {
        saved = config()
        val dto = """{"id":7,"target":"a b","translate":"c","target_tag":"a","target_mask":"10","translate_mask":"1"}"""
        server.enqueue(MockResponse(body = dto))
        server.enqueue(MockResponse(body = dto))
        val changes = mutableListOf<PhraseChange>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { repository.changes.toList(changes) }

        val draft = PhraseDraft("a b", "c", "10", "1")
        val created = repository.save(Lang.EN, null, draft)
        repository.save(Lang.EN, 7, draft)

        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals("/frapper/api/phrase/manual", post.url.encodedPath)
        assertEquals("en", post.url.queryParameter("lang"))
        assertEquals("""{"target":"a b","translate":"c","target_mask":"10","translate_mask":"1"}""", post.body?.utf8())
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("/frapper/api/phrase/7", patch.url.encodedPath)
        val phrase = (created as ApiResult.Success).value
        assertEquals("a", phrase.targetTag)
        assertEquals(listOf(PhraseChange.Created(phrase), PhraseChange.Updated(phrase)), changes)
        job.cancel()
    }

    @Test
    fun deleteTreatsMissingAsDeleted() = runTest {
        saved = config()
        server.enqueue(MockResponse(code = 404, body = """{"detail":"Record not found"}"""))
        server.enqueue(MockResponse(code = 500))

        assertEquals(ApiResult.Success(Unit), repository.delete(Lang.PL, 3))
        assertEquals(ApiResult.Failure(ApiError.Http(500)), repository.delete(Lang.PL, 3))
        assertEquals("DELETE", server.takeRequest().method)
    }
}
