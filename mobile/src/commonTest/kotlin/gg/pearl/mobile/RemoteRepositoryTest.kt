package gg.pearl.mobile

import gg.pearl.mobile.data.local.DataStorePearlLocalCache
import gg.pearl.mobile.data.local.PearlLocalCache
import gg.pearl.mobile.data.local.createPearlDataStore
import gg.pearl.mobile.data.remote.PearlApiClient
import gg.pearl.mobile.data.remote.createPearlHttpClient
import gg.pearl.mobile.data.remote.createPearlJson
import gg.pearl.mobile.data.remote.dto.CreatePostRequestDto
import gg.pearl.mobile.data.repository.RemoteGameRepository
import gg.pearl.mobile.data.repository.RemoteReviewRepository
import gg.pearl.mobile.data.repository.RemoteUserRepository
import gg.pearl.mobile.domain.failure.AppFailure
import gg.pearl.mobile.domain.model.CreateReviewInput
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Game
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteRepositoryTest {

    private val json = createPearlJson()

    private fun createTempLocalCache(testName: String): PearlLocalCache {
        val dir = getLocalStorageDir().trimEnd('/', '\\')
        val dataStore = createPearlDataStore("$dir/test-$testName-${Random.nextLong()}.preferences_pb")
        return DataStorePearlLocalCache(dataStore, json)
    }

    private fun createRepositoryWithEngine(
        engine: MockEngine,
        localCache: PearlLocalCache,
    ): Triple<RemoteGameRepository, RemoteReviewRepository, RemoteUserRepository> {
        val client = createPearlHttpClient(
            baseUrl = "http://localhost:8080",
            engine = engine,
            json = json,
        )
        val api = PearlApiClient(client)
        return Triple(
            RemoteGameRepository(api, localCache),
            RemoteReviewRepository(api, localCache),
            RemoteUserRepository(api, localCache),
        )
    }

    @Test
    fun getGamesSuccessSavesCacheAndReturnsFreshData() = runTest {
        val cache = createTempLocalCache("games-success")
        val gameUuid = "11111111-1111-1111-1111-111111111111"
        val engine = MockEngine { request ->
            assertEquals("/games", request.url.encodedPath)
            respond(
                content = """
                    {
                      "items": [
                        {
                          "id": "$gameUuid",
                          "externalId": 42,
                          "cover": "https://example.com/cover.png",
                          "summary": "Sinopse teste",
                          "platform": ["PLAYSTATION", "PC"],
                          "name": "Elden Ring",
                          "developer": "FromSoftware",
                          "meanScore": 4.9
                        }
                      ],
                      "page": 1,
                      "size": 50,
                      "total": 1,
                      "totalPages": 1
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val (gameRepo, _, _) = createRepositoryWithEngine(engine, cache)

        val result = gameRepo.getGames()
        val success = assertIs<DomainResult.Success<List<Game>>>(result)
        assertFalse(success.isStale)
        assertEquals(1, success.data.size)
        assertEquals(gameUuid, success.data.first().id)
        assertEquals(listOf("Playstation", "PC"), success.data.first().platforms)

        val savedInCache = cache.loadGames()
        assertNotNull(savedInCache)
        assertEquals("Elden Ring", savedInCache.first().name)
    }

    @Test
    fun getGamesOfflineWithCacheReturnsStaleData() = runTest {
        val cache = createTempLocalCache("games-offline-cached")
        val gameUuid = "22222222-2222-2222-2222-222222222222"
        var isOffline = false
        val engine = MockEngine {
            if (isOffline) {
                throw UnresolvedAddressException()
            }
            respond(
                content = """
                    {
                      "items": [
                        {
                          "id": "$gameUuid",
                          "platform": ["XBOX"],
                          "name": "Halo Infinite",
                          "developer": "343 Industries",
                          "meanScore": 4.2
                        }
                      ],
                      "page": 1,
                      "size": 50,
                      "total": 1,
                      "totalPages": 1
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val (gameRepo, _, _) = createRepositoryWithEngine(engine, cache)

        val onlineResult = assertIs<DomainResult.Success<List<Game>>>(gameRepo.getGames())
        assertFalse(onlineResult.isStale)

        isOffline = true
        val offlineResult = assertIs<DomainResult.Success<List<Game>>>(gameRepo.getGames())
        assertTrue(offlineResult.isStale)
        assertEquals("Halo Infinite", offlineResult.data.first().name)
    }

    @Test
    fun getGamesOfflineWithoutCacheReturnsNoConnection() = runTest {
        val cache = createTempLocalCache("games-offline-empty")
        val engine = MockEngine {
            throw IOException("Network unreachable")
        }
        val (gameRepo, _, _) = createRepositoryWithEngine(engine, cache)

        val result = gameRepo.getGames()
        val failure = assertIs<DomainResult.Failure>(result)
        assertEquals(AppFailure.NoConnection, failure.failure)
    }

    @Test
    fun getGamesServer500ReturnsInvalidResponse() = runTest {
        val cache = createTempLocalCache("games-500")
        val engine = MockEngine {
            respondError(HttpStatusCode.InternalServerError, "Internal server error")
        }
        val (gameRepo, _, _) = createRepositoryWithEngine(engine, cache)

        val result = gameRepo.getGames()
        val failure = assertIs<DomainResult.Failure>(result)
        assertIs<AppFailure.InvalidResponse>(failure.failure)
    }

    @Test
    fun getGamesInvalidJsonReturnsInvalidResponse() = runTest {
        val cache = createTempLocalCache("games-bad-json")
        val engine = MockEngine {
            respond(
                content = "{ not valid json",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val (gameRepo, _, _) = createRepositoryWithEngine(engine, cache)

        val result = gameRepo.getGames()
        val failure = assertIs<DomainResult.Failure>(result)
        assertIs<AppFailure.InvalidResponse>(failure.failure)
    }

    @Test
    fun searchGamesWithExternalIgdbGameSupportsDetailLookup() = runTest {
        val cache = createTempLocalCache("search-igdb")
        val engine = MockEngine { request ->
            assertEquals("/games/search", request.url.encodedPath)
            assertEquals("zelda", request.url.parameters["q"])
            respond(
                content = """
                    {
                      "items": [
                        {
                          "id": null,
                          "externalId": 999,
                          "cover": "",
                          "summary": "Aventura em Hyrule",
                          "platform": ["NINTENDO"],
                          "name": "The Legend of Zelda: Tears of the Kingdom",
                          "developer": "Nintendo",
                          "meanScore": 4.9
                        }
                      ],
                      "page": 1,
                      "size": 50,
                      "total": 1,
                      "totalPages": 1
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val (gameRepo, _, _) = createRepositoryWithEngine(engine, cache)

        val searchResult = assertIs<DomainResult.Success<List<Game>>>(gameRepo.searchGames("zelda"))
        val game = searchResult.data.first()
        assertEquals("ext-999", game.id)
        assertEquals(999, game.externalId)

        val detailResult = assertIs<DomainResult.Success<Game>>(gameRepo.getGameById("ext-999"))
        assertEquals("The Legend of Zelda: Tears of the Kingdom", detailResult.data.name)
    }

    @Test
    fun createReviewWithExternalGameSendsGameMetadataForOnDemandPersistence() = runTest {
        val cache = createTempLocalCache("create-review-ondemand")
        val userUuid = "33333333-3333-3333-3333-333333333333"
        val createdGameUuid = "44444444-4444-4444-4444-444444444444"
        val createdPostUuid = "55555555-5555-5555-5555-555555555555"
        var capturedPostRequest: CreatePostRequestDto? = null

        val engine = MockEngine { request ->
            when {
                request.method == HttpMethod.Get && request.url.encodedPath == "/users" -> {
                    respond(
                        content = """
                            {
                              "items": [
                                {
                                  "id": "$userUuid",
                                  "name": "User sensato",
                                  "email": "sensato@pearl.gg",
                                  "password": "secret"
                                }
                              ],
                              "page": 1,
                              "size": 50,
                              "total": 1,
                              "totalPages": 1
                            }
                        """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                request.method == HttpMethod.Post && request.url.encodedPath == "/posts" -> {
                    val bodyText = (request.body as TextContent).text
                    capturedPostRequest = json.decodeFromString<CreatePostRequestDto>(bodyText)
                    respond(
                        content = """
                            {
                              "id": "$createdPostUuid",
                              "userId": "$userUuid",
                              "gameId": "$createdGameUuid",
                              "title": "Obra-prima",
                              "content": "Exploração criativa e trilha sonora marcante.",
                              "score": 5.0
                            }
                        """.trimIndent(),
                        status = HttpStatusCode.Created,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                else -> error("Unexpected request: ${request.method} ${request.url.encodedPath}")
            }
        }

        val (_, reviewRepo, _) = createRepositoryWithEngine(engine, cache)
        val externalGame = Game(
            id = "ext-999",
            externalId = 999,
            name = "Zelda TotK",
            developer = "Nintendo",
            platforms = listOf("Nintendo"),
            meanScore = 4.9,
            synopsis = "Aventura em Hyrule",
        )

        val result = reviewRepo.createReview(
            CreateReviewInput(
                gameId = "ext-999",
                game = externalGame,
                userId = "user-sensato",
                userName = "User sensato",
                email = "sensato@pearl.gg",
                title = "Obra-prima",
                content = "Exploração criativa e trilha sonora marcante.",
                stars = 5,
            )
        )

        val success = assertIs<DomainResult.Success<*>>(result)
        assertFalse(success.isStale)
        val captured = assertNotNull(capturedPostRequest)
        assertNull(captured.gameId)
        val capturedGame = assertNotNull(captured.game)
        assertEquals(999, capturedGame.externalId)
        assertEquals(listOf("NINTENDO"), capturedGame.platform)
    }

    @Test
    fun reviewsAndProfileOfflineCacheFlow() = runTest {
        val cache = createTempLocalCache("reviews-profile-offline")
        val userUuid = "66666666-6666-6666-6666-666666666666"
        val gameUuid = "77777777-7777-7777-7777-777777777777"
        val postUuid = "88888888-8888-8888-8888-888888888888"
        var isOffline = false

        val engine = MockEngine { request ->
            if (isOffline) {
                throw IOException("Offline")
            }
            when (request.url.encodedPath) {
                "/users/$userUuid" -> respond(
                    content = """
                        {
                          "id": "$userUuid",
                          "name": "Player One",
                          "email": "p1@pearl.gg",
                          "password": "secret"
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                "/posts" -> respond(
                    content = """
                        {
                          "items": [
                            {
                              "id": "$postUuid",
                              "userId": "$userUuid",
                              "gameId": "$gameUuid",
                              "title": "Excelente",
                              "content": "Vale muito a pena jogar do começo ao fim.",
                              "score": 5.0
                            }
                          ],
                          "page": 1,
                          "size": 50,
                          "total": 1,
                          "totalPages": 1
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
                else -> error("Unexpected path: ${request.url.encodedPath}")
            }
        }

        val (_, reviewRepo, userRepo) = createRepositoryWithEngine(engine, cache)

        val freshUser = assertIs<DomainResult.Success<*>>(userRepo.getUserProfile(userUuid))
        assertFalse(freshUser.isStale)
        val freshReviews = assertIs<DomainResult.Success<*>>(reviewRepo.getRecentReviews())
        assertFalse(freshReviews.isStale)

        isOffline = true
        val staleUser = assertIs<DomainResult.Success<*>>(userRepo.getUserProfile(userUuid))
        assertTrue(staleUser.isStale)
        val staleReviews = assertIs<DomainResult.Success<*>>(reviewRepo.getRecentReviews())
        assertTrue(staleReviews.isStale)

        // Sem cache para outro usuário deve retornar NoConnection
        val freshCache = createTempLocalCache("reviews-profile-nocache")
        val (_, emptyCacheReviewRepo, emptyCacheUserRepo) = createRepositoryWithEngine(engine, freshCache)
        assertEquals(
            AppFailure.NoConnection,
            assertIs<DomainResult.Failure>(emptyCacheUserRepo.getUserProfile(userUuid)).failure
        )
        assertEquals(
            AppFailure.NoConnection,
            assertIs<DomainResult.Failure>(emptyCacheReviewRepo.getRecentReviews()).failure
        )
    }
}
