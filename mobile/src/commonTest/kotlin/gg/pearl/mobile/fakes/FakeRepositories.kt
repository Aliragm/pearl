package gg.pearl.mobile.fakes

import gg.pearl.mobile.domain.model.CreateReviewInput
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.domain.model.Review
import gg.pearl.mobile.domain.model.UserProfile
import gg.pearl.mobile.domain.repository.GameRepository
import gg.pearl.mobile.domain.repository.ReviewRepository
import gg.pearl.mobile.domain.repository.UserRepository

object SampleFixtures {
    val gameGta = Game(
        id = "11111111-1111-1111-1111-111111111111",
        name = "Grand Theft Auto VI",
        developer = "Rockstar Games",
        platforms = listOf("Playstation", "Xbox"),
        meanScore = 4.8,
        synopsis = "Explore Vice City e Leonida.",
    )

    val gameZelda = Game(
        id = "22222222-2222-2222-2222-222222222222",
        name = "Zelda Tears of the Kingdom",
        developer = "Nintendo",
        platforms = listOf("Nintendo"),
        meanScore = 4.9,
        synopsis = "Aventura em Hyrule.",
    )

    val userSensato = UserProfile(
        id = "33333333-3333-3333-3333-333333333333",
        name = "User sensato",
        email = "sensato@pearl.gg",
        description = "Entusiasta de RPGs e mundo aberto.",
    )

    val reviewOne = Review(
        id = "44444444-4444-4444-4444-444444444444",
        gameId = gameGta.id,
        gameName = gameGta.name,
        userId = userSensato.id,
        userName = userSensato.name,
        title = "Ambientação impecável",
        content = "Riqueza de detalhes impressionante no mapa.",
        stars = 5,
        date = "Hoje • 15:50",
    )
}

class FakeGameRepository(
    var gamesProvider: () -> DomainResult<List<Game>> = {
        DomainResult.Success(listOf(SampleFixtures.gameGta, SampleFixtures.gameZelda))
    },
    var searchProvider: (String) -> DomainResult<List<Game>> = { query ->
        val all = listOf(SampleFixtures.gameGta, SampleFixtures.gameZelda)
        DomainResult.Success(all.filter { it.matches(query) })
    },
    var gameByIdProvider: (String) -> DomainResult<Game> = { id ->
        val found = listOf(SampleFixtures.gameGta, SampleFixtures.gameZelda).find { it.id == id }
            ?: SampleFixtures.gameGta
        DomainResult.Success(found)
    },
    var platforms: List<String> = listOf("Playstation", "Xbox", "PC", "Nintendo"),
) : GameRepository {
    var getGamesCalls: Int = 0
        private set
    val searchQueries = mutableListOf<String>()

    override suspend fun getGames(): DomainResult<List<Game>> {
        getGamesCalls++
        return gamesProvider()
    }

    override suspend fun searchGames(query: String): DomainResult<List<Game>> {
        searchQueries += query
        return searchProvider(query)
    }

    override suspend fun getGameById(gameId: String): DomainResult<Game> =
        gameByIdProvider(gameId)

    override fun getAvailablePlatforms(): List<String> = platforms
}

class FakeReviewRepository(
    var recentProvider: () -> DomainResult<List<Review>> = {
        DomainResult.Success(listOf(SampleFixtures.reviewOne))
    },
    var byGameProvider: (String) -> DomainResult<List<Review>> = { gameId ->
        val list = if (gameId == SampleFixtures.gameGta.id) listOf(SampleFixtures.reviewOne) else emptyList()
        DomainResult.Success(list)
    },
    var byUserProvider: (String) -> DomainResult<List<Review>> = {
        DomainResult.Success(listOf(SampleFixtures.reviewOne))
    },
    var createProvider: (CreateReviewInput) -> DomainResult<Review> = { input ->
        DomainResult.Success(
            Review(
                id = "created-${input.title.hashCode()}",
                gameId = input.gameId,
                gameName = input.game?.name ?: "Jogo",
                userId = input.userId,
                userName = input.userName,
                title = input.title,
                content = input.content,
                stars = input.stars,
                date = "Agora mesmo",
                hasSpoilers = input.hasSpoilers,
            )
        )
    },
) : ReviewRepository {
    val createdInputs = mutableListOf<CreateReviewInput>()

    override suspend fun getRecentReviews(): DomainResult<List<Review>> = recentProvider()

    override suspend fun getReviewsByGame(gameId: String): DomainResult<List<Review>> =
        byGameProvider(gameId)

    override suspend fun getReviewsByUser(userId: String): DomainResult<List<Review>> =
        byUserProvider(userId)

    override suspend fun createReview(input: CreateReviewInput): DomainResult<Review> {
        createdInputs += input
        return createProvider(input)
    }
}

class FakeUserRepository(
    var profileProvider: (String) -> DomainResult<UserProfile> = {
        DomainResult.Success(SampleFixtures.userSensato)
    },
    var currentUserIdValue: String = SampleFixtures.userSensato.id,
) : UserRepository {
    override suspend fun getUserProfile(userId: String): DomainResult<UserProfile> =
        profileProvider(userId)

    override fun getCurrentUserId(): String = currentUserIdValue
}
